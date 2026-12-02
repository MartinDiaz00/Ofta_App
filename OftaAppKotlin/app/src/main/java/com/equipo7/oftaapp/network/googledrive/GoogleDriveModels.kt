package com.equipo7.oftaapp.network.googledrive

import java.io.IOException

/** Error temporal de conectividad o disponibilidad de Google Drive. */
class RedDriveException(
    mensaje: String = "No se pudo conectar con Google Drive. Se reintentará cuando vuelva la conexión.",
    causa: Throwable? = null
) : IOException(mensaje, causa)

/** La cuenta o el proyecto de Google superó una cuota que requiere intervención. */
class CuotaDriveException(
    mensaje: String = "Google Drive informó que se superó una cuota. Revisa el almacenamiento disponible."
) : IOException(mensaje)

/** La autorización de Drive expiró, fue revocada o todavía no fue concedida. */
class TokenDriveInvalidoException(
    mensaje: String = "La autorización de Google Drive expiró o fue revocada. Vuelve a conectar la cuenta."
) : IOException(mensaje)

/** Falta la configuración pública de OAuth o los servicios necesarios en el dispositivo. */
class ConfiguracionDriveException(
    mensaje: String = "Google Drive no está configurado en esta instalación."
) : IOException(mensaje)

/** Respuesta definitiva de Drive que no debe reintentarse sin corregir la operación. */
class OperacionDriveException(
    mensaje: String = "Google Drive rechazó la operación. Revisa los permisos de la aplicación."
) : IOException(mensaje)

/** Origen efectivo del informe; una copia local nunca equivale a una sincronización. */
enum class ModoGoogleDrive(val etiqueta: String) {
    GOOGLE_DRIVE("Google Drive"),
    DESCONECTADO("Google Drive sin conectar"),
    NO_CONFIGURADO("Google Drive no configurado"),

    @Deprecated("No existe fallback local que se considere sincronización.")
    LOCAL_SIMULADO("Sin sincronización con Google Drive")
}

/** Estado de la integración para mostrar en la pantalla de perfil. */
data class EstadoGoogleDrive(
    val configurado: Boolean,
    val conectado: Boolean,
    val modoActivo: ModoGoogleDrive,
    val detalle: String = ""
)

/** Resultado de una subida real a Google Drive. */
data class ResultadoGoogleDrive(
    val modo: ModoGoogleDrive,
    val carpeta: String,
    val archivo: String,
    val detalle: String,
    val webUrl: String? = null,
    val driveFileId: String? = null
)

/** Normaliza los nombres visibles sin modificar los identificadores usados en appProperties. */
object DriveNombres {
    private val caracteresProhibidos = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F-\\u009F]")

    fun sanitizar(
        valor: String,
        alternativo: String,
        largoMaximo: Int = 140
    ): String {
        require(largoMaximo > 0)
        return valor
            .replace(caracteresProhibidos, "_")
            .trim()
            .trimEnd('.', ' ')
            .take(largoMaximo)
            .trimEnd('.', ' ')
            .ifBlank { alternativo.take(largoMaximo) }
    }

    fun archivoPdf(valor: String): String {
        val limpio = sanitizar(valor, "Examen.pdf", LARGO_ARCHIVO)
        val sinExtension = limpio.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
            .trimEnd('.', ' ')
            .ifBlank { "Examen" }
        return "${sinExtension.take(LARGO_ARCHIVO - 4).trimEnd('.', ' ')}.pdf"
    }

    fun carpetaPaciente(nombre: String, rutCanonico: String): String {
        val visible = nombre.trim().ifBlank { "Paciente" }
        return sanitizar(
            valor = "$visible - $rutCanonico",
            alternativo = "Paciente - $rutCanonico",
            largoMaximo = LARGO_CARPETA
        )
    }

    private const val LARGO_CARPETA = 150
    private const val LARGO_ARCHIVO = 160
}
