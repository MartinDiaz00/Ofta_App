package com.equipo7.oftaapp.network

import com.equipo7.oftaapp.BuildConfig
import com.equipo7.oftaapp.network.api.ExternaApiService
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente HTTP independiente del microservicio propio: no reutiliza FhirNetworkModule
 * porque ese cliente fuerza cabeceras y base URL del servidor de OftApp.
 */
object ExternaNetworkModule {
    private val gson = GsonBuilder().setLenient().create()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor { cadena ->
                val peticion = cadena.request().newBuilder()
                    .header("Accept", "application/fhir+json")
                    .build()
                cadena.proceed(peticion)
            }
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    val api: ExternaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.EXTERNA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ExternaApiService::class.java)
    }

    fun baseUrl(): String = BuildConfig.EXTERNA_BASE_URL
}
