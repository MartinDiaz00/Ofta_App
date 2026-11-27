package com.equipo7.oftaapp.network.googledrive

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Respaldo local usado cuando Drive no está disponible. Guarda:
 * files/google_drive_local/<Nombre del paciente>/informe_<id>.pdf
 */
class GoogleDriveLocalService(private val context: Context) {
    suspend fun guardarExamen(
        pacienteId: String,
        pacienteNombre: String,
        pdf: File,
        nombreArchivo: String
    ): Result<ResultadoGoogleDrive> = withContext(Dispatchers.IO) {
        runCatching {
            val nombreVisible = sanitizar(pacienteNombre)
            val nombreInterno = "${nombreVisible}_${sanitizar(pacienteId)}"
            val carpeta = File(carpetaBase(), nombreInterno).apply { mkdirs() }
            val destino = File(carpeta, sanitizarArchivo(nombreArchivo))
            pdf.copyTo(destino, overwrite = true)
            ResultadoGoogleDrive(
                modo = ModoGoogleDrive.LOCAL_SIMULADO,
                carpeta = nombreVisible,
                archivo = destino.name,
                detalle = "Informe guardado en el almacenamiento local de respaldo",
                webUrl = null
            )
        }.onFailure { fallo ->
            if (fallo is CancellationException) throw fallo
        }
    }

    fun carpetaBase(): File = File(context.filesDir, "google_drive_local")

    private fun sanitizar(valor: String): String {
        val limpio = valor
            .replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_")
            .trim()
            .trimEnd('.', ' ')
        return limpio.ifBlank { "Paciente" }.take(120)
    }

    private fun sanitizarArchivo(valor: String): String =
        valor.replace(Regex("[\\\\/:*?\"<>|\\u0000-\\u001F]"), "_")
            .ifBlank { "informe.pdf" }
}
