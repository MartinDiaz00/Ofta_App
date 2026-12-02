package com.equipo7.oftaapp.network.googledrive

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Guarda token y cuenta solamente en EncryptedSharedPreferences respaldadas por Android Keystore.
 * Si el almacenamiento seguro no se puede crear, Drive queda desconectado: nunca se usa texto plano.
 */
class GoogleDriveTokenStore(context: Context) {
    private val preferencias: SharedPreferences? = runCatching {
        val llaveMaestra = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            ARCHIVO_PREFERENCIAS,
            llaveMaestra,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrNull()

    val disponible: Boolean get() = preferencias != null

    fun guardar(accessToken: String, expiraEnMillis: Long) {
        require(accessToken.isNotBlank()) { "Google no entregó un token de acceso." }
        preferenciasSeguras().edit()
            .putString(CLAVE_ACCESS, accessToken)
            .putLong(CLAVE_EXPIRA, expiraEnMillis)
            .putBoolean(CLAVE_DESCONECTADO, false)
            .apply()
    }

    fun guardarCuenta(cuenta: String) {
        require(cuenta.isNotBlank()) { "No se pudo identificar la cuenta de Google seleccionada." }
        preferenciasSeguras().edit()
            .putString(CLAVE_CUENTA, cuenta)
            .putBoolean(CLAVE_DESCONECTADO, false)
            .apply()
    }

    fun accessToken(): String? = preferencias?.getString(CLAVE_ACCESS, null)

    fun cuenta(): String? = preferencias?.getString(CLAVE_CUENTA, null)

    fun expiraEnMillis(): Long = preferencias?.getLong(CLAVE_EXPIRA, 0L) ?: 0L

    /** Conserva la cuenta cifrada para poder renovar el token sin volver a seleccionarla. */
    fun limpiarToken() {
        preferencias?.edit()
            ?.remove(CLAVE_ACCESS)
            ?.remove(CLAVE_EXPIRA)
            ?.apply()
    }

    fun limpiar(marcarDesconectado: Boolean = false) {
        preferencias?.edit()
            ?.remove(CLAVE_ACCESS)
            ?.remove(CLAVE_EXPIRA)
            ?.remove(CLAVE_CUENTA)
            ?.putBoolean(CLAVE_DESCONECTADO, marcarDesconectado)
            ?.apply()
    }

    fun desconectadoManualmente(): Boolean =
        preferencias?.getBoolean(CLAVE_DESCONECTADO, false) ?: false

    private fun preferenciasSeguras(): SharedPreferences = preferencias
        ?: throw ConfiguracionDriveException(
            "El almacenamiento cifrado no está disponible; no se guardarán credenciales en texto plano."
        )

    private companion object {
        const val ARCHIVO_PREFERENCIAS = "ofta_google_drive_seguro"
        const val CLAVE_ACCESS = "access_token"
        const val CLAVE_EXPIRA = "expira_en"
        const val CLAVE_CUENTA = "cuenta"
        const val CLAVE_DESCONECTADO = "desconectado_manualmente"
    }
}
