package com.equipo7.oftaapp.network.googledrive

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Avisos no bloqueantes del respaldo en Drive o local (se muestran como snackbar). */
object GoogleDriveMonitor {
    private val _mensajes = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()

    fun exito(mensaje: String) {
        _mensajes.tryEmit(mensaje)
    }

    fun error(mensaje: String) {
        _mensajes.tryEmit(mensaje)
    }
}
