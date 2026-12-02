package com.equipo7.oftaapp.network.googledrive

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.equipo7.oftaapp.OftaApplication
import com.equipo7.oftaapp.data.local.aDominio
import com.equipo7.oftaapp.model.EstadoSincronizacion
import com.equipo7.oftaapp.util.Archivos
import kotlinx.coroutines.CancellationException

/** Sincroniza un solo examen; WorkManager aporta red, unicidad y backoff exponencial. */
class DriveUploadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val examenId = inputData.getString(DriveSyncScheduler.CLAVE_EXAMEN_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure()
        val app = applicationContext as OftaApplication
        val examenDao = app.database.examenDao()
        val previo = examenDao.obtenerPorId(examenId) ?: return Result.failure()
        val driveFileIdPrevio = previo.driveFileId

        return try {
            examenDao.actualizarSincronizacion(
                id = examenId,
                estado = EstadoSincronizacion.PENDIENTE.name,
                detalle = "Sincronización con Google Drive en curso.",
                driveFileId = driveFileIdPrevio
            )
            val examen = examenDao.obtenerDetallePorId(examenId)?.aDominio()
                ?: error("El examen ya no está disponible.")
            val paciente = app.database.pacienteDao().obtenerPorId(examen.pacienteId)?.aDominio()
                ?: error("El paciente asociado ya no está disponible.")
            val documentos = app.database.documentoDao().listarPorExamen(examenId)
                .map { it.aDominio() }
            val examenConDocumento = examen.copy(documento = documentos.firstOrNull())
            val ruta = app.documentoRepository
                .generarInforme(examenConDocumento, null)
                .getOrThrow()
            val pdf = Archivos.rutaAbsoluta(app, ruta)
                ?.takeIf { it.isFile && it.length() > 0L }
                ?: error("No se pudo generar el PDF del examen.")

            val resultado = app.googleDriveRepository
                .sincronizarExamen(examenConDocumento, paciente, pdf)
                .getOrThrow()
            val driveFileId = resultado.driveFileId
                ?: throw OperacionDriveException(
                    "Google Drive no confirmó el identificador del informe."
                )
            examenDao.actualizarSincronizacion(
                id = examenId,
                estado = EstadoSincronizacion.SINCRONIZADO.name,
                detalle = "Informe sincronizado en Google Drive.",
                driveFileId = driveFileId
            )
            GoogleDriveMonitor.exito()
            Result.success()
        } catch (fallo: RedDriveException) {
            if (runAttemptCount >= MAX_INTENTOS - 1) {
                examenDao.actualizarSincronizacion(
                    id = examenId,
                    estado = EstadoSincronizacion.ERROR.name,
                    detalle = "No se pudo conectar con Google Drive tras varios intentos.",
                    driveFileId = driveFileIdPrevio
                )
                GoogleDriveMonitor.error()
                Result.failure()
            } else {
                examenDao.actualizarSincronizacion(
                    id = examenId,
                    estado = EstadoSincronizacion.PENDIENTE.name,
                    detalle = "Conexión no disponible; se reintentará automáticamente.",
                    driveFileId = driveFileIdPrevio
                )
                GoogleDriveMonitor.pendiente()
                Result.retry()
            }
        } catch (fallo: TokenDriveInvalidoException) {
            marcarError(
                app = app,
                examenId = examenId,
                detalle = fallo.message
                    ?: "Vuelve a conectar la cuenta de Google Drive.",
                driveFileId = driveFileIdPrevio
            )
        } catch (fallo: CuotaDriveException) {
            marcarError(
                app = app,
                examenId = examenId,
                detalle = fallo.message ?: "Se superó una cuota de Google Drive.",
                driveFileId = driveFileIdPrevio
            )
        } catch (fallo: ConfiguracionDriveException) {
            marcarError(
                app = app,
                examenId = examenId,
                detalle = fallo.message ?: "Google Drive no está configurado.",
                driveFileId = driveFileIdPrevio
            )
        } catch (fallo: CancellationException) {
            throw fallo
        } catch (_: Exception) {
            marcarError(
                app = app,
                examenId = examenId,
                detalle = "No se pudo generar o subir el informe. Revisa Drive y vuelve a intentarlo.",
                driveFileId = driveFileIdPrevio
            )
        }
    }

    private suspend fun marcarError(
        app: OftaApplication,
        examenId: String,
        detalle: String,
        driveFileId: String?
    ): Result {
        app.database.examenDao().actualizarSincronizacion(
            id = examenId,
            estado = EstadoSincronizacion.ERROR.name,
            detalle = detalle.take(240),
            driveFileId = driveFileId
        )
        GoogleDriveMonitor.error()
        return Result.failure()
    }

    private companion object {
        const val MAX_INTENTOS = 5
    }
}
