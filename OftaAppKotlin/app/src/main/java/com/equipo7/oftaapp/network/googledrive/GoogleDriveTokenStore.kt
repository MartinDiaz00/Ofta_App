package com.equipo7.oftaapp.network.googledrive

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Guarda el token de Google Drive cifrado con Android Keystore cuando está disponible. */
class GoogleDriveTokenStore(context: Context) {
    private val preferencias = runCatching {
        val llaveMaestra = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "ofta_google_drive",
            llaveMaestra,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse {
        context.getSharedPreferences("ofta_google_drive", Context.MODE_PRIVATE)
    }

    fun guardar(accessToken: String, expiraEnMillis: Long) {
        preferencias.edit()
            .putString(CLAVE_ACCESS, accessToken)
            .putLong(CLAVE_EXPIRA, expiraEnMillis)
            .putBoolean(CLAVE_DESCONECTADO, false)
            .apply()
    }

    fun accessToken(): String? = preferencias.getString(CLAVE_ACCESS, null)

    fun expiraEnMillis(): Long = preferencias.getLong(CLAVE_EXPIRA, 0L)

    fun limpiar(marcarDesconectado: Boolean = false) {
        preferencias.edit()
            .remove(CLAVE_ACCESS)
            .remove(CLAVE_EXPIRA)
            .putBoolean(CLAVE_DESCONECTADO, marcarDesconectado)
            .apply()
    }

    fun desconectadoManualmente(): Boolean =
        preferencias.getBoolean(CLAVE_DESCONECTADO, false)

    private companion object {
        const val CLAVE_ACCESS = "access_token"
        const val CLAVE_EXPIRA = "expira_en"
        const val CLAVE_DESCONECTADO = "desconectado_manualmente"
    }
}
