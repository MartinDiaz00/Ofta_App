package com.equipo7.oftaapp.network

import com.equipo7.oftaapp.BuildConfig
import com.equipo7.oftaapp.network.api.ExternaApiService
import com.equipo7.oftaapp.network.fhir.FhirHumanName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response

/** Resultado mostrado en pantalla tras consultar la API externa. */
data class ResultadoApiExterna(
    val total: Int,
    val nombres: List<String>,
    val mensaje: String
)

/**
 * Consulta el directorio FHIR público (datos sintéticos de demostración).
 * Maneja explícitamente sin red, respuestas HTTP 4xx/5xx y cuerpos vacíos.
 */
class ExternaRemoteService(
    private val api: ExternaApiService = ExternaNetworkModule.api
) {
    suspend fun consultarPacientesSinteticos(): Result<ResultadoApiExterna> =
        withContext(Dispatchers.IO) {
            runCatching {
                val respuesta: Response<com.equipo7.oftaapp.network.fhir.FhirPatientBundle> =
                    api.searchPatients(CANTIDAD)
                if (!respuesta.isSuccessful) {
                    val detalle = respuesta.errorBody()?.string().orEmpty().take(160)
                    error("HTTP ${respuesta.code()} ${detalle}".trim())
                }
                val bundle = respuesta.body() ?: error("El servidor devolvió una respuesta vacía.")
                val nombres = bundle.entry.mapNotNull { it.resource }
                    .mapNotNull { recurso -> recurso.name?.firstOrNull() }
                    .map(::nombreLegible)
                    .take(CANTIDAD)
                ResultadoApiExterna(
                    total = bundle.total ?: bundle.entry.size,
                    nombres = nombres,
                    mensaje = "API externa OK · ${nombres.size} nombres sintéticos · ${BuildConfig.EXTERNA_BASE_URL}"
                )
            }
        }

    suspend fun verificarDisponibilidad(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val respuesta = api.capabilityStatement()
            if (!respuesta.isSuccessful) error("HTTP ${respuesta.code()}")
            "FHIR público disponible (${respuesta.code()})"
        }
    }

    private fun nombreLegible(nombre: FhirHumanName): String {
        val compuesto = listOfNotNull(nombre.given?.firstOrNull(), nombre.family)
            .joinToString(" ")
            .trim()
        return nombre.text?.takeIf { it.isNotBlank() } ?: compuesto.ifBlank { "Paciente sintético" }
    }

    private companion object {
        const val CANTIDAD = 3
    }
}
