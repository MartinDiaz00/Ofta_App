package com.equipo7.oftaapp.network

import com.equipo7.oftaapp.BuildConfig
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Sincronización FHIR R4 complementaria; nunca reemplaza el guardado local ni Drive. */
class FhirRemoteService(
    private val cliente: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()
) {
    private val gson = Gson()
    private val json = "application/fhir+json".toMediaType()

    suspend fun verificarConexion(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = bases().firstOrNull() ?: error("FHIR no configurado.")
            val request = Request.Builder().url(url + "metadata").header("Accept", json.toString()).get().build()
            cliente.newCall(request).execute().use { response ->
                require(response.isSuccessful) { "FHIR HTTP ${response.code}." }
                "FHIR R4 disponible"
            }
        }
    }

    suspend fun sincronizarPaciente(paciente: Paciente): Result<Unit> = withContext(Dispatchers.IO) {
        enviar("Patient", paciente.id, mapOf(
            "resourceType" to "Patient",
            "id" to paciente.id,
            "identifier" to listOf(mapOf("system" to RUT_SYSTEM, "value" to paciente.rut)),
            "name" to listOf(mapOf("text" to paciente.nombreCompleto, "family" to paciente.apellidosEfectivos, "given" to paciente.nombresEfectivos.split(" "))),
            "birthDate" to paciente.fechaNacimiento,
            "active" to paciente.activo,
            "telecom" to listOfNotNull(
                paciente.correo.takeIf { it.isNotBlank() }?.let { mapOf("system" to "email", "value" to it) },
                paciente.telefonoPrincipal.takeIf { it.isNotBlank() }?.let { mapOf("system" to "phone", "value" to it) }
            )
        ))
    }

    suspend fun sincronizarExamen(examen: ExamenOftalmologico): Result<Unit> = withContext(Dispatchers.IO) {
        val horaLocal = "${examen.fecha}T${examen.hora}:00"
        enviar("DiagnosticReport", examen.id, mapOf(
            "resourceType" to "DiagnosticReport",
            "id" to examen.id,
            "identifier" to listOf(mapOf("system" to EXAM_SYSTEM, "value" to examen.id)),
            "status" to when (examen.estado.name) {
                "VALIDADO" -> "final"
                "OBSERVADO" -> "corrected"
                "ENTREGADO" -> "amended"
                else -> "registered"
            },
            "code" to mapOf("text" to examen.tipoExamen),
            "subject" to mapOf("reference" to "Patient/${examen.pacienteId}", "display" to examen.pacienteNombre),
            "effectiveDateTime" to horaLocal,
            "conclusion" to listOf(examen.observaciones, examen.conclusion).filter { it.isNotBlank() }.joinToString("\n"),
            "performer" to listOf(mapOf("display" to examen.profesional))
        ))
    }

    private suspend fun enviar(recurso: String, id: String, body: Map<String, Any?>): Result<Unit> {
        val bases = bases()
        if (bases.isEmpty()) return Result.failure(IOException("FHIR no configurado."))
        var last: Throwable = IOException("FHIR no disponible.")
        for (base in bases) {
            val result = runCatching {
                val request = Request.Builder()
                    .url(base + recurso + "/" + id)
                    .header("Accept", json.toString())
                    .header("Content-Type", json.toString())
                    .put(gson.toJson(body).toRequestBody(json))
                    .build()
                cliente.newCall(request).execute().use { response ->
                    require(response.isSuccessful) { "FHIR HTTP ${response.code}." }
                }
            }
            if (result.isSuccess) return Result.success(Unit)
            last = result.exceptionOrNull() ?: last
        }
        return Result.failure(last)
    }

    private fun bases(): List<String> = listOf(BuildConfig.FHIR_BASE_URL, BuildConfig.FHIR_LAN_BASE_URL)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map { if (it.endsWith('/')) it else "$it/" }
        .distinct()

    private companion object {
        const val RUT_SYSTEM = "https://oftaapp.demo/identifier/rut"
        const val EXAM_SYSTEM = "https://oftaapp.demo/identifier/examen"
    }
}
