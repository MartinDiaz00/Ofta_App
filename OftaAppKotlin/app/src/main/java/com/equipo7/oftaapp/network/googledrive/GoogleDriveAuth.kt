package com.equipo7.oftaapp.network.googledrive

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Autoriza Google Drive para escribir en la carpeta principal elegida por el usuario.
 * Los tokens son de corta duración; no se almacena ningún refresh token en el dispositivo.
 */
class GoogleDriveAuth(context: Context) {
    private val contexto = context.applicationContext
    private val cliente = Identity.getAuthorizationClient(contexto)
    private val tokenStore = GoogleDriveTokenStore(contexto)

    val configurado: Boolean
        get() = GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(contexto) == ConnectionResult.SUCCESS

    suspend fun autorizar(): Result<AuthorizationResult> = runCatching {
        require(configurado) {
            "Google Play services no está disponible en este dispositivo."
        }
        cliente.authorize(solicitudAutorizacion()).await()
    }.onFailure { fallo ->
        if (fallo is CancellationException) throw fallo
    }

    fun guardarAutorizacion(resultado: AuthorizationResult): Result<Unit> = runCatching {
        val token = resultado.accessToken?.takeIf { it.isNotBlank() }
            ?: error("Google no entregó un token de acceso.")
        tokenStore.guardar(
            accessToken = token,
            expiraEnMillis = System.currentTimeMillis() + DURACION_TOKEN_MILLIS
        )
    }

    fun completarAutorizacion(datos: Intent?): Result<Unit> = runCatching {
        requireNotNull(datos) { "La autorización de Google fue cancelada." }
        val resultado = cliente.getAuthorizationResultFromIntent(datos)
        guardarAutorizacion(resultado).getOrThrow()
    }

    /** Devuelve un token vigente, renovándolo sin mostrar UI cuando Google lo permite. */
    suspend fun tokenValido(): String? {
        if (tokenStore.desconectadoManualmente()) return null
        val actual = tokenStore.accessToken()
        if (
            !actual.isNullOrBlank() &&
            System.currentTimeMillis() < tokenStore.expiraEnMillis() - MARGEN_EXPIRACION_MILLIS
        ) {
            return actual
        }
        val resultado = autorizar().getOrElse { return null }
        if (resultado.hasResolution()) return null
        guardarAutorizacion(resultado).getOrElse { return null }
        return resultado.accessToken
    }

    /** Elimina el token local y la caché de Google; no revoca otros permisos de la cuenta. */
    suspend fun desconectar() {
        try {
            val token = tokenStore.accessToken()
            if (!token.isNullOrBlank()) {
                runCatching {
                    val solicitud = ClearTokenRequest.builder().setToken(token).build()
                    cliente.clearToken(solicitud).await()
                }.onFailure { fallo ->
                    if (fallo is CancellationException) throw fallo
                }
            }
        } finally {
            tokenStore.limpiar(marcarDesconectado = true)
        }
    }

    private fun solicitudAutorizacion(): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_DRIVE)))
            .build()

    private companion object {
        const val SCOPE_DRIVE = "https://www.googleapis.com/auth/drive"
        const val DURACION_TOKEN_MILLIS = 50 * 60 * 1000L
        const val MARGEN_EXPIRACION_MILLIS = 60 * 1000L
    }
}
