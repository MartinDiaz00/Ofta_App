package com.equipo7.oftaapp.network.googledrive

import java.io.IOException

/** Indica que Google rechazó el token y la cuenta debe autorizarse nuevamente. */
class TokenDriveInvalidoException : IOException(
    "La autorización de Google Drive expiró o fue revocada. Vuelve a conectar la cuenta."
)

/** Origen efectivo donde se almacenan las carpetas e informes. */
enum class ModoGoogleDrive(val etiqueta: String) {
    GOOGLE_DRIVE("Google Drive"),
    LOCAL_SIMULADO("Almacenamiento local de respaldo")
}

/** Estado de la integración para mostrar en la pantalla de perfil. */
data class EstadoGoogleDrive(
    val configurado: Boolean,
    val conectado: Boolean,
    val modoActivo: ModoGoogleDrive
)

/** Resultado de guardar un informe en la carpeta del paciente. */
data class ResultadoGoogleDrive(
    val modo: ModoGoogleDrive,
    val carpeta: String,
    val archivo: String,
    val detalle: String,
    val webUrl: String? = null
)
