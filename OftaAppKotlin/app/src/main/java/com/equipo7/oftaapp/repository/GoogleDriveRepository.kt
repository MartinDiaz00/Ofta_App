package com.equipo7.oftaapp.repository

import android.app.PendingIntent
import android.content.Intent
import com.equipo7.oftaapp.network.googledrive.EstadoGoogleDrive
import com.equipo7.oftaapp.network.googledrive.GoogleDriveAuth
import com.equipo7.oftaapp.network.googledrive.GoogleDriveLocalService
import com.equipo7.oftaapp.network.googledrive.GoogleDriveService
import com.equipo7.oftaapp.network.googledrive.ModoGoogleDrive
import com.equipo7.oftaapp.network.googledrive.ResultadoGoogleDrive
import com.equipo7.oftaapp.network.googledrive.TokenDriveInvalidoException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Orquesta la autorización y el respaldo de informes en Google Drive o local. */
class GoogleDriveRepository(
    private val auth: GoogleDriveAuth,
    private val drive: GoogleDriveService,
    private val local: GoogleDriveLocalService
) {
    suspend fun estado(): EstadoGoogleDrive = withContext(Dispatchers.IO) {
        val configurado = drive.configurado
        val conectado = configurado && auth.tokenValido() != null
        EstadoGoogleDrive(
            configurado = configurado,
            conectado = conectado,
            modoActivo = if (conectado) {
                ModoGoogleDrive.GOOGLE_DRIVE
            } else {
                ModoGoogleDrive.LOCAL_SIMULADO
            }
        )
    }

    /** Devuelve un intent si el usuario debe autorizar; null si ya quedó conectado. */
    suspend fun conectar(): Result<PendingIntent?> = runCatching {
        val resultado = auth.autorizar().getOrThrow()
        if (resultado.hasResolution()) {
            resultado.pendingIntent
                ?: error("Google no entregó la pantalla de autorización.")
        } else {
            auth.guardarAutorizacion(resultado).getOrThrow()
            null
        }
    }.onFailure { fallo ->
        if (fallo is CancellationException) throw fallo
    }

    fun completarConexion(datos: Intent?): Result<Unit> = auth.completarAutorizacion(datos)

    suspend fun desconectar() {
        auth.desconectar()
    }

    suspend fun guardarExamen(
        pacienteId: String,
        pacienteNombre: String,
        pdf: File,
        nombreArchivo: String
    ): Result<ResultadoGoogleDrive> {
        if (drive.configurado) {
            val real = drive.guardarExamen(pacienteId, pacienteNombre, pdf, nombreArchivo)
            if (real.isSuccess) return real
            if (real.exceptionOrNull() is TokenDriveInvalidoException) {
                auth.desconectar()
            }
            val motivo = real.exceptionOrNull()?.message ?: "sin conexión"
            return local.guardarExamen(pacienteId, pacienteNombre, pdf, nombreArchivo).map { resultado ->
                resultado.copy(
                    detalle = "${resultado.detalle} (Google Drive no disponible: $motivo)"
                )
            }
        }
        return local.guardarExamen(pacienteId, pacienteNombre, pdf, nombreArchivo)
    }
}
