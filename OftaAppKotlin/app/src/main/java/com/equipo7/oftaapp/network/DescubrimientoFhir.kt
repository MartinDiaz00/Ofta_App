package com.equipo7.oftaapp.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InterfaceAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException

/**
 * Descubrimiento local del backend OftaApp.
 *
 * La app envía un broadcast UDP ("OFTA_DISCOVER") a la red Wi-Fi. El laptop
 * responde con su endpoint FHIR actual. Así la APK funciona aunque el hotspot
 * del teléfono cambie de subred o el laptop reciba otra IP por DHCP.
 *
 * Si no hay respuesta, se conserva la URL compilada como respaldo.
 */
object DescubrimientoFhir {
    private const val PUERTO = 9999
    private const val MENSAJE = "OFTA_DISCOVER"
    private const val PREFIJO = "OFTA_FHIR="
    private const val ESPERA_TOTAL_MS = 1800L

    private val mutex = Mutex()

    @Volatile
    private var urlDescubierta: String? = null

    @Volatile
    private var ultimoIntento = 0L

    /** Devuelve el endpoint FHIR actual, descubriéndolo en la red si hace falta. */
    suspend fun asegurarBaseUrl(forzar: Boolean = false): String = withContext(Dispatchers.IO) {
        if (!forzar) {
            urlDescubierta?.let { return@withContext it }
        }

        mutex.withLock {
            if (!forzar) {
                urlDescubierta?.let { return@withLock it }
                val ahora = System.currentTimeMillis()
                if (ahora - ultimoIntento < 2500) {
                    return@withLock FhirNetworkModule.baseUrl()
                }
            }
            ultimoIntento = System.currentTimeMillis()

            val encontrada = buscarEnRed()
            if (encontrada != null) {
                val normalizada = if (encontrada.endsWith("/")) encontrada else "$encontrada/"
                if (FhirNetworkModule.configurarBaseUrl(normalizada)) {
                    urlDescubierta = normalizada
                    normalizada
                } else {
                    FhirNetworkModule.baseUrl()
                }
            } else {
                FhirNetworkModule.baseUrl()
            }
        }
    }

    /** Olvida el endpoint descubierto para volver a buscar en la próxima consulta. */
    fun olvidar() {
        urlDescubierta = null
    }

    private fun buscarEnRed(): String? {
        val destinos = destinosBroadcast()
        if (destinos.isEmpty()) return null

        val socket = try {
            DatagramSocket(null).apply {
                bind(java.net.InetSocketAddress(InetAddress.getByName("0.0.0.0"), 0))
                broadcast = true
                soTimeout = 250
            }
        } catch (_: Exception) {
            return null
        }

        return try {
            val mensaje = MENSAJE.toByteArray(Charsets.UTF_8)
            val inicio = System.currentTimeMillis()
            var intento = 0
            while (System.currentTimeMillis() - inicio < ESPERA_TOTAL_MS) {
                intento++
                destinos.forEach { destino ->
                    runCatching {
                        socket.send(DatagramPacket(mensaje, mensaje.size, destino, PUERTO))
                    }
                }

                val finVentana = System.currentTimeMillis() + 550
                while (System.currentTimeMillis() < finVentana) {
                    val restante = (finVentana - System.currentTimeMillis()).toInt().coerceAtLeast(1)
                    socket.soTimeout = restante
                    val buffer = ByteArray(512)
                    val paquete = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(paquete)
                    } catch (_: SocketTimeoutException) {
                        break
                    } catch (_: Exception) {
                        break
                    }
                    val texto = String(buffer, 0, paquete.length, Charsets.UTF_8).trim()
                    if (texto.startsWith(PREFIJO)) {
                        val url = texto.removePrefix(PREFIJO).trim()
                        if (url.startsWith("http://") || url.startsWith("https://")) {
                            return url
                        }
                    }
                }
                if (intento >= 3) break
            }
            null
        } catch (_: Exception) {
            null
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun destinosBroadcast(): Set<InetAddress> {
        val destinos = linkedSetOf<InetAddress>()
        runCatching {
            destinos.add(InetAddress.getByName("255.255.255.255"))
        }
        runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty().forEach { red ->
                if (!red.isUp || red.isLoopback) return@forEach
                red.interfaceAddresses.orEmpty().forEach { direccion ->
                    if (direccion.address is Inet4Address) {
                        direccion.broadcast?.let { destinos.add(it) }
                    }
                }
            }
        }
        return destinos
    }
}
