package com.equipo7.oftaapp.repository

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.network.googledrive.ConfiguracionDriveException
import com.equipo7.oftaapp.network.googledrive.EstadoGoogleDrive
import com.equipo7.oftaapp.network.googledrive.GoogleDriveAuth
import com.equipo7.oftaapp.network.googledrive.GoogleDriveService
import com.equipo7.oftaapp.network.googledrive.ModoGoogleDrive
import com.equipo7.oftaapp.network.googledrive.ResultadoGoogleDrive
import com.equipo7.oftaapp.network.googledrive.TokenDriveInvalidoException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Orquesta autorización y subidas reales; nunca convierte un error de Drive en éxito local. */
class GoogleDriveRepository(
    private val auth: GoogleDriveAuth,
    private val drive: GoogleDriveService
) {
    suspend fun estado(): EstadoGoogleDrive = withContext(Dispatchers.IO) {
        val configurado = auth.configurado
        val conectado = configurado && auth.tokenValido() != null
        EstadoGoogleDrive(
            configurado = configurado,
            conectado = conectado,
            modoActivo = when {
                conectado -> ModoGoogleDrive.GOOGLE_DRIVE
                configurado -> ModoGoogleDrive.DESCONECTADO
                else -> ModoGoogleDrive.NO_CONFIGURADO
            },
            detalle = when {
                conectado -> "La cuenta está autorizada para los archivos creados por Ofta App."
                configurado -> "Selecciona una cuenta y autoriza Google Drive."
                else -> "Falta GOOGLE_WEB_CLIENT_ID o Google Play services no está disponible."
            }
        )
    }

    /** Selección de cuenta + autorización Drive. Requiere la Activity visible de Perfil. */
    suspend fun conectar(actividad: Activity): Result<PendingIntent?> = runCatching {
        val resultado = auth.seleccionarCuentaYAutorizar(actividad).getOrThrow()
        if (resultado.hasResolution()) {
            resultado.pendingIntent
                ?: throw TokenDriveInvalidoException("Google no entregó la pantalla de autorización.")
        } else {
            auth.guardarAutorizacion(resultado).getOrThrow()
            null
        }
    }.onFailure { fallo ->
        if (fallo is CancellationException) throw fallo
    }

    /** La UI actual debe migrar a [conectar] con Activity para usar Credential Manager. */
    @Deprecated("Usa conectar(activity) para seleccionar la cuenta con Credential Manager.")
    suspend fun conectar(): Result<PendingIntent?> = Result.failure(
        ConfiguracionDriveException(
            "Para conectar Drive, la pantalla de perfil debe entregar su Activity al repositorio."
        )
    )

    fun completarConexion(datos: Intent?): Result<Unit> = auth.completarAutorizacion(datos)

    suspend fun desconectar() {
        auth.desconectar()
    }

    suspend fun sincronizarExamen(
        examen: ExamenOftalmologico,
        paciente: Paciente,
        pdf: File
    ): Result<ResultadoGoogleDrive> {
        if (!drive.configurado) {
            return Result.failure(
                ConfiguracionDriveException(
                    "Google Drive no está configurado; revisa GOOGLE_WEB_CLIENT_ID y Google Play services."
                )
            )
        }
        val resultado = drive.guardarExamen(
            examenId = examen.id,
            rut = paciente.rut,
            pacienteNombre = paciente.nombreParaDrive,
            pdf = pdf,
            nombreArchivo = examen.nombreArchivoPdf,
            driveFileId = examen.driveFileId
        )
        if (resultado.exceptionOrNull() is TokenDriveInvalidoException) auth.invalidarToken()
        return resultado
    }

    /** Conserva compilación con el flujo antiguo, pero impide usar pacienteId como si fuera RUT. */
    @Deprecated("El Worker debe llamar sincronizarExamen(examen, paciente, pdf).")
    suspend fun guardarExamen(
        pacienteId: String,
        pacienteNombre: String,
        pdf: File,
        nombreArchivo: String
    ): Result<ResultadoGoogleDrive> = Result.failure(
        ConfiguracionDriveException(
            "El respaldo antiguo fue reemplazado por DriveUploadWorker y requiere examenId y RUT."
        )
    )
}
