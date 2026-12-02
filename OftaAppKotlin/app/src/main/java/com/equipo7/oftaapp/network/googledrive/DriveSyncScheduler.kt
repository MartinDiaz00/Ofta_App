package com.equipo7.oftaapp.network.googledrive

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.equipo7.oftaapp.OftaApplication
import com.equipo7.oftaapp.model.EstadoSincronizacion
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

/** Punto de integración para ExamenRepository tras crear o editar un examen. */
class DriveSyncScheduler(context: Context) {
    private val contexto = context.applicationContext

    suspend fun programar(examenId: String) {
        require(examenId.isNotBlank()) { "Se necesita examenId para programar la sincronización." }
        val app = contexto as OftaApplication
        val dao = app.database.examenDao()
        val examen = dao.obtenerPorId(examenId)
            ?: error("No existe el examen que se intenta sincronizar.")
        dao.actualizarSincronizacion(
            id = examenId,
            estado = EstadoSincronizacion.PENDIENTE.name,
            detalle = "Informe pendiente de sincronización con Google Drive.",
            driveFileId = examen.driveFileId
        )

        val solicitud = OneTimeWorkRequestBuilder<DriveUploadWorker>()
            .setInputData(workDataOf(CLAVE_EXAMEN_ID to examenId))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(ETIQUETA_TRABAJO)
            .build()
        try {
            WorkManager.getInstance(contexto).enqueueUniqueWork(
                nombreUnico(examenId),
                ExistingWorkPolicy.REPLACE,
                solicitud
            )
            GoogleDriveMonitor.pendiente()
        } catch (fallo: Exception) {
            if (fallo is CancellationException) throw fallo
            dao.actualizarSincronizacion(
                id = examenId,
                estado = EstadoSincronizacion.ERROR.name,
                detalle = "No se pudo programar la sincronización con Google Drive.",
                driveFileId = examen.driveFileId
            )
            throw fallo
        }
    }

    fun cancelarTodos() {
        WorkManager.getInstance(contexto).cancelAllWorkByTag(ETIQUETA_TRABAJO)
    }

    companion object {
        internal const val CLAVE_EXAMEN_ID = "examenId"
        private const val ETIQUETA_TRABAJO = "sincronizacion-google-drive"
        private const val PREFIJO_TRABAJO = "drive-examen-"

        internal fun nombreUnico(examenId: String) = "$PREFIJO_TRABAJO$examenId"
    }
}
