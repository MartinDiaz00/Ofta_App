package com.equipo7.oftaapp.network.googledrive

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class EstadoEventoGoogleDrive {
    PENDIENTE,
    SINCRONIZADO,
    ERROR
}

/** Evento seguro para UI: no contiene RUT, nombre, correo, token ni ruta del paciente. */
data class EventoGoogleDrive(
    val estado: EstadoEventoGoogleDrive,
    val mensaje: String
)

/** Avisos no bloqueantes de Drive; [mensajes] mantiene la API consumida por OftaNavHost. */
object GoogleDriveMonitor {
    private val _eventos = MutableSharedFlow<EventoGoogleDrive>(extraBufferCapacity = 8)
    val eventos: SharedFlow<EventoGoogleDrive> = _eventos.asSharedFlow()

    private val _mensajes = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()

    fun pendiente() {
        emitir(
            EventoGoogleDrive(
                EstadoEventoGoogleDrive.PENDIENTE,
                "Informe pendiente de sincronización con Google Drive."
            )
        )
    }

    fun exito() {
        emitir(
            EventoGoogleDrive(
                EstadoEventoGoogleDrive.SINCRONIZADO,
                "Informe sincronizado con Google Drive."
            )
        )
    }

    fun error() {
        emitir(
            EventoGoogleDrive(
                EstadoEventoGoogleDrive.ERROR,
                "No se pudo sincronizar el informe con Google Drive."
            )
        )
    }

    /** Ignora el texto heredado para no reemitir rutas, nombres o mensajes con datos personales. */
    @Deprecated("Usa exito(); el monitor solamente emite mensajes seguros predefinidos.")
    fun exito(mensaje: String) = exito()

    /** Ignora el texto heredado por la misma razón de privacidad. */
    @Deprecated("Usa error(); el monitor solamente emite mensajes seguros predefinidos.")
    fun error(mensaje: String) = error()

    private fun emitir(evento: EventoGoogleDrive) {
        _eventos.tryEmit(evento)
        _mensajes.tryEmit(evento.mensaje)
    }
}
