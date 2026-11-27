package com.equipo7.oftaapp.network

import com.equipo7.oftaapp.BuildConfig
import com.equipo7.oftaapp.network.api.FhirApiService
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object FhirNetworkModule {
    private var rolActual: String? = null

    fun usarRol(rol: String?) {
        rolActual = rol?.trim()?.takeIf { it.isNotBlank() }
    }

    private val gson: Gson = GsonBuilder()
        .serializeNulls()
        .setLenient()
        .create()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .addInterceptor(logging)
            .addInterceptor { chain ->
                val peticion = chain.request().newBuilder()
                    .header("Accept", "application/fhir+json")
                rolActual?.let { peticion.header("X-User-Role", it) }
                chain.proceed(peticion.build())
            }
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val bloqueo = Any()

    @Volatile
    private var baseUrlActual: String = conBarraFinal(
        FhirEndpoint.inicial(
            esEmulador = FhirEndpoint.esEmulador(),
            urlEmulador = BuildConfig.FHIR_BASE_URL,
            urlLan = BuildConfig.FHIR_LAN_BASE_URL
        )
    )

    @Volatile
    private var apiActual: FhirApiService? = null

    /**
     * Cambia el endpoint FHIR en caliente. Se usa con el autodescubrimiento local
     * para que la APK encuentre al laptop aunque el hotspot cambie de subred.
     * Devuelve true si la URL es valida.
     */
    fun configurarBaseUrl(url: String): Boolean {
        val normalizada = conBarraFinal(url.trim())
        if (normalizada.toHttpUrlOrNull() == null) return false
        synchronized(bloqueo) {
            if (normalizada != baseUrlActual) {
                baseUrlActual = normalizada
                apiActual = null
            }
        }
        return true
    }

    fun baseUrl(): String = baseUrlActual

    val api: FhirApiService
        get() {
            apiActual?.let { return it }
            return synchronized(bloqueo) {
                apiActual ?: Retrofit.Builder()
                    .baseUrl(baseUrlActual)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build()
                    .create(FhirApiService::class.java)
                    .also { apiActual = it }
            }
        }

    private fun conBarraFinal(valor: String): String =
        if (valor.endsWith("/")) valor else "$valor/"
}
