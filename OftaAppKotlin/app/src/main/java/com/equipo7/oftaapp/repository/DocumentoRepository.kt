package com.equipo7.oftaapp.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.util.Archivos
import com.equipo7.oftaapp.util.PdfReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.random.Random

data class DocumentoSeleccionado(
    val uri: Uri,
    val nombre: String,
    val mimeType: String,
    val tamanoBytes: Long
) {
    val esPdf: Boolean
        get() = mimeType == "application/pdf" || nombre.endsWith(".pdf", ignoreCase = true)
}

data class DocumentoCopiado(
    val nombreOriginal: String,
    val rutaInterna: String,
    val mimeType: String,
    val tamanoBytes: Long
)

class DocumentoRepository(private val context: Context) {
    suspend fun prepararDocumento(uri: Uri): Result<DocumentoSeleccionado> = withContext(Dispatchers.IO) {
        runCatching {
            var nombre = "documento"
            var tamano = -1L
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val indiceNombre = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val indiceTamano = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (indiceNombre >= 0) nombre = cursor.getString(indiceNombre) ?: nombre
                    if (indiceTamano >= 0 && !cursor.isNull(indiceTamano)) {
                        tamano = cursor.getLong(indiceTamano)
                    }
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            require(tamano <= Archivos.LIMITE_BYTES) {
                "El documento supera el límite de 10 MB."
            }
            DocumentoSeleccionado(
                uri = uri,
                nombre = File(nombre).name.take(120).ifBlank { "documento" },
                mimeType = mime,
                tamanoBytes = tamano
            )
        }
    }

    suspend fun copiarDocumento(seleccionado: DocumentoSeleccionado): Result<DocumentoCopiado> =
        withContext(Dispatchers.IO) {
            runCatching {
                val carpeta = File(context.filesDir, "documentos").apply { mkdirs() }
                val extension = Archivos.extensionPara(seleccionado.nombre, seleccionado.mimeType)
                val archivo = File(carpeta, "doc_${UUID.randomUUID()}.$extension")
                val entrada = context.contentResolver.openInputStream(seleccionado.uri)
                    ?: error("No se pudo leer el documento seleccionado.")
                var total = 0L
                try {
                    entrada.use { input ->
                        FileOutputStream(archivo).use { salida ->
                            val buffer = ByteArray(8 * 1024)
                            while (true) {
                                val leidos = input.read(buffer)
                                if (leidos <= 0) break
                                total += leidos
                                require(total <= Archivos.LIMITE_BYTES) {
                                    "El documento supera el límite de 10 MB."
                                }
                                salida.write(buffer, 0, leidos)
                            }
                        }
                    }
                } catch (error: Exception) {
                    archivo.delete()
                    throw error
                }
                if (total <= 0L) {
                    archivo.delete()
                    error("El documento seleccionado está vacío.")
                }
                DocumentoCopiado(
                    nombreOriginal = seleccionado.nombre,
                    rutaInterna = "documentos/${archivo.name}",
                    mimeType = seleccionado.mimeType,
                    tamanoBytes = archivo.length()
                )
            }
        }

    suspend fun generarInforme(
        examen: ExamenOftalmologico,
        foto: DocumentoAdjunto? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val archivo = PdfReport.generarExamen(context, examen, foto)
            "reportes/${archivo.name}"
        }
    }

    fun abrir(rutaInterna: String, mimeType: String): Result<Unit> =
        Archivos.abrir(context, rutaInterna, mimeType)

    fun compartir(rutaInterna: String, mimeType: String, nombre: String): Result<Unit> =
        Archivos.compartir(context, rutaInterna, mimeType, nombre)

    fun eliminarArchivo(rutaInterna: String): Boolean =
        Archivos.eliminar(context, rutaInterna)

    suspend fun copiarFotoExamenAutomatica(): Result<DocumentoCopiado> =
        withContext(Dispatchers.IO) {
            runCatching {
                val nombres = context.assets.list(CARPETA_FOTOS)
                    ?.filter {
                        it.endsWith(".jpg", ignoreCase = true) ||
                            it.endsWith(".jpeg", ignoreCase = true)
                    }
                    ?.sorted()
                    .orEmpty()
                require(nombres.isNotEmpty()) { "No hay fotos de examen disponibles." }

                val indice = synchronized(candado) {
                    val prefs = context.getSharedPreferences(PREFS_FOTOS, Context.MODE_PRIVATE)
                    var cola = prefs.getString(CLAVE_COLA, "").orEmpty()
                        .takeIf { it.isNotBlank() }
                        ?.split(',')
                        ?.mapNotNull { it.toIntOrNull() }
                        .orEmpty()
                    var posicion = prefs.getInt(CLAVE_POSICION, 0)
                    if (cola.isEmpty() || posicion >= cola.size) {
                        cola = nombres.indices.shuffled(Random)
                        posicion = 0
                    }
                    val elegido = cola[posicion]
                    prefs.edit()
                        .putString(CLAVE_COLA, cola.joinToString(","))
                        .putInt(CLAVE_POSICION, posicion + 1)
                        .commit()
                    elegido
                }

                val nombreOrigen = nombres[indice]
                val carpeta = File(context.filesDir, "documentos").apply { mkdirs() }
                val archivo = File(carpeta, "foto_${UUID.randomUUID()}.jpg")
                try {
                    context.assets.open("$CARPETA_FOTOS/$nombreOrigen").use { entrada ->
                        FileOutputStream(archivo).use { salida -> entrada.copyTo(salida) }
                    }
                } catch (error: Exception) {
                    archivo.delete()
                    throw error
                }
                if (archivo.length() <= 0L) {
                    archivo.delete()
                    error("La foto de examen está vacía.")
                }
                DocumentoCopiado(
                    nombreOriginal = "fondo_ojo_${(indice + 1).toString().padStart(2, '0')}.jpg",
                    rutaInterna = "documentos/${archivo.name}",
                    mimeType = "image/jpeg",
                    tamanoBytes = archivo.length()
                )
            }
        }

    companion object {
        private const val CARPETA_FOTOS = "fotos_examenes"
        private const val PREFS_FOTOS = "fotos_examenes_estado"
        private const val CLAVE_COLA = "cola"
        private const val CLAVE_POSICION = "posicion"
        private val candado = Any()
    }
}
