package com.equipo7.oftaapp.viewmodel

import android.app.Activity
import android.app.PendingIntent
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equipo7.oftaapp.model.ModoDaltonismo
import com.equipo7.oftaapp.network.googledrive.EstadoGoogleDrive
import com.equipo7.oftaapp.repository.GoogleDriveRepository
import com.equipo7.oftaapp.repository.PreferenciasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val textoGrande: Boolean = false,
    val altoContraste: Boolean = false,
    val modoDaltonismo: ModoDaltonismo = ModoDaltonismo.NINGUNO,
    val drive: EstadoGoogleDrive? = null,
    val procesandoDrive: Boolean = false,
    val autorizacionPendiente: PendingIntent? = null,
    val mensaje: String? = null
)

class PerfilViewModel(
    private val preferenciasRepository: PreferenciasRepository,
    private val googleDriveRepository: GoogleDriveRepository
) : ViewModel() {
    private val operacion = MutableStateFlow(EstadoOperacionDrive())
    private val accesibilidad = combine(
        preferenciasRepository.textoGrande,
        preferenciasRepository.altoContraste,
        preferenciasRepository.modoDaltonismo
    ) { textoGrande, altoContraste, modoDaltonismo -> Triple(textoGrande, altoContraste, modoDaltonismo) }

    val uiState: StateFlow<PerfilUiState> = combine(accesibilidad, operacion) { acceso, drive ->
        PerfilUiState(
            textoGrande = acceso.first,
            altoContraste = acceso.second,
            modoDaltonismo = acceso.third,
            drive = drive.estado,
            procesandoDrive = drive.procesando,
            autorizacionPendiente = drive.autorizacionPendiente,
            mensaje = drive.mensaje
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerfilUiState())

    init { actualizarDrive() }

    fun cambiarTextoGrande(activo: Boolean) = preferenciasRepository.cambiarTextoGrande(activo)
    fun cambiarAltoContraste(activo: Boolean) = preferenciasRepository.cambiarAltoContraste(activo)
    fun cambiarModoDaltonismo(modo: ModoDaltonismo) = preferenciasRepository.cambiarModoDaltonismo(modo)

    fun actualizarDrive() {
        viewModelScope.launch {
            operacion.update { it.copy(procesando = true) }
            val resultado = runCatching { googleDriveRepository.estado() }
            operacion.update {
                it.copy(
                    procesando = false,
                    estado = resultado.getOrNull(),
                    mensaje = resultado.exceptionOrNull()?.message ?: it.mensaje
                )
            }
        }
    }

    fun conectarDrive(actividad: Activity) {
        viewModelScope.launch {
            operacion.update { it.copy(procesando = true, mensaje = null) }
            googleDriveRepository.conectar(actividad)
                .onSuccess { pendiente ->
                    if (pendiente == null) {
                        operacion.update { it.copy(procesando = false, mensaje = "Google Drive conectado correctamente.") }
                        actualizarDrive()
                    } else {
                        operacion.update { it.copy(procesando = false, autorizacionPendiente = pendiente) }
                    }
                }
                .onFailure { fallo ->
                    operacion.update {
                        it.copy(procesando = false, mensaje = fallo.message ?: "No se pudo conectar Google Drive.")
                    }
                }
        }
    }

    fun consumirAutorizacionPendiente() = operacion.update { it.copy(autorizacionPendiente = null) }

    fun completarConexion(datos: Intent?) {
        viewModelScope.launch {
            operacion.update { it.copy(procesando = true, autorizacionPendiente = null) }
            googleDriveRepository.completarConexion(datos)
                .onSuccess {
                    operacion.update { it.copy(procesando = false, mensaje = "Google Drive conectado correctamente.") }
                    actualizarDrive()
                }
                .onFailure { fallo ->
                    operacion.update {
                        it.copy(procesando = false, mensaje = fallo.message ?: "No se pudo completar la autorización.")
                    }
                }
        }
    }

    fun desconectarDrive() {
        viewModelScope.launch {
            operacion.update { it.copy(procesando = true) }
            googleDriveRepository.desconectar()
            operacion.update { it.copy(procesando = false, mensaje = "Google Drive desconectado de este dispositivo.") }
            actualizarDrive()
        }
    }

    fun mensajeAtendido() = operacion.update { it.copy(mensaje = null) }

    private data class EstadoOperacionDrive(
        val estado: EstadoGoogleDrive? = null,
        val procesando: Boolean = false,
        val autorizacionPendiente: PendingIntent? = null,
        val mensaje: String? = null
    )
}
