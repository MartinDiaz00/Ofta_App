package com.equipo7.oftaapp.network.googledrive

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.equipo7.oftaapp.BuildConfig
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** Contrato mínimo que consume el cliente HTTP y permite probarlo sin una cuenta real. */
interface ProveedorTokenGoogleDrive {
    val configurado: Boolean
    suspend fun tokenValido(): String?
    fun invalidarToken()
}

/**
 * Selecciona la cuenta con Credential Manager y autoriza Drive con AuthorizationClient.
 *
 * El ID token de Credential Manager solamente identifica la cuenta elegida; no sirve para llamar
 * a Drive. El access token lo entrega AuthorizationClient exclusivamente con el scope drive.file.
 */
class GoogleDriveAuth(context: Context) : ProveedorTokenGoogleDrive {
    private val contexto = context.applicationContext
    private val cliente = Identity.getAuthorizationClient(contexto)
    private val tokenStore = GoogleDriveTokenStore(contexto)

    override val configurado: Boolean
        get() = GoogleDriveConfiguracion.webClientId.isNotBlank() &&
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(contexto) == ConnectionResult.SUCCESS

    /** Flujo interactivo recomendado: debe invocarse con la Activity visible. */
    suspend fun seleccionarCuentaYAutorizar(actividad: Activity): Result<AuthorizationResult> =
        runCatching {
            validarConfiguracion()
            val cuenta = seleccionarCuenta(actividad)
            tokenStore.guardarCuenta(cuenta)
            cliente.authorize(solicitudAutorizacion(cuenta)).await()
        }.onFailure { fallo ->
            if (fallo is CancellationException) throw fallo
        }

    /**
     * API conservada para compilación de integraciones antiguas. La selección interactiva nueva
     * requiere [seleccionarCuentaYAutorizar], porque un Application no puede mostrar Credential Manager.
     */
    @Deprecated("Usa seleccionarCuentaYAutorizar(activity) para elegir la cuenta de Google.")
    suspend fun autorizar(): Result<AuthorizationResult> = Result.failure(
        ConfiguracionDriveException(
            "Para conectar Drive, selecciona una cuenta desde la pantalla visible de Mi perfil."
        )
    )

    fun guardarAutorizacion(resultado: AuthorizationResult): Result<Unit> = runCatching {
        val token = resultado.accessToken?.takeIf { it.isNotBlank() }
            ?: throw TokenDriveInvalidoException("Google no entregó un token de acceso para Drive.")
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

    /** Renueva sin mostrar UI; un hasResolution() obliga a reconectar desde Perfil. */
    override suspend fun tokenValido(): String? {
        if (!configurado || !tokenStore.disponible || tokenStore.desconectadoManualmente()) return null
        val actual = tokenStore.accessToken()
        if (
            !actual.isNullOrBlank() &&
            System.currentTimeMillis() < tokenStore.expiraEnMillis() - MARGEN_EXPIRACION_MILLIS
        ) {
            return actual
        }
        val cuenta = tokenStore.cuenta()?.takeIf { it.isNotBlank() } ?: return null
        val resultado = runCatching {
            cliente.authorize(solicitudAutorizacion(cuenta)).await()
        }.getOrElse { fallo ->
            if (fallo is CancellationException) throw fallo
            return null
        }
        if (resultado.hasResolution()) return null
        guardarAutorizacion(resultado).getOrElse { return null }
        return resultado.accessToken
    }

    override fun invalidarToken() {
        tokenStore.limpiarToken()
    }

    /** Elimina token y cuenta cifrados; no revoca otros permisos de la cuenta de Google. */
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

    private suspend fun seleccionarCuenta(actividad: Activity): String {
        val opcionGoogle = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setServerClientId(GoogleDriveConfiguracion.webClientId)
            .build()
        val solicitud = GetCredentialRequest.Builder()
            .addCredentialOption(opcionGoogle)
            .build()
        val respuesta = CredentialManager.create(actividad).getCredential(
            context = actividad,
            request = solicitud
        )
        val credencial = GoogleIdTokenCredential.createFrom(respuesta.credential.data)
        return credencial.id.trim().takeIf { it.isNotBlank() }
            ?: throw TokenDriveInvalidoException(
                "No se pudo identificar la cuenta de Google seleccionada."
            )
    }

    private fun validarConfiguracion() {
        if (GoogleDriveConfiguracion.webClientId.isBlank()) {
            throw ConfiguracionDriveException(
                "Google Drive no está configurado: falta BuildConfig.GOOGLE_WEB_CLIENT_ID."
            )
        }
        if (
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(contexto) != ConnectionResult.SUCCESS
        ) {
            throw ConfiguracionDriveException(
                "Google Play services no está disponible en este dispositivo."
            )
        }
        if (!tokenStore.disponible) {
            throw ConfiguracionDriveException(
                "El almacenamiento cifrado no está disponible; no se guardarán credenciales."
            )
        }
    }

    private fun solicitudAutorizacion(cuenta: String): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE_DRIVE_FILE)))
            .setAccount(Account(cuenta, TIPO_CUENTA_GOOGLE))
            .build()

    private companion object {
        const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
        const val TIPO_CUENTA_GOOGLE = "com.google"
        const val DURACION_TOKEN_MILLIS = 50 * 60 * 1000L
        const val MARGEN_EXPIRACION_MILLIS = 60 * 1000L
    }
}

/**
 * Acceso compatible mientras se incorpora el campo a Gradle. Si no existe, Drive se informa como
 * no configurado. El client ID web es un identificador público, nunca un secreto OAuth.
 */
internal object GoogleDriveConfiguracion {
    val webClientId: String
        get() = runCatching {
            BuildConfig::class.java.getField("GOOGLE_WEB_CLIENT_ID").get(null) as? String
        }.getOrNull()?.trim().orEmpty()
}
