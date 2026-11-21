package com.equipo7.oftaapp.network.api

import com.equipo7.oftaapp.network.fhir.FhirPatientBundle
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API externa de demostración: servidor FHIR R4 público de HAPI.
 * Es distinta del microservicio propio (BuildConfig.FHIR_BASE_URL): solo se consulta,
 * nunca se escriben datos clínicos reales ni sintéticos del proyecto.
 */
interface ExternaApiService {
    @GET("Patient")
    suspend fun searchPatients(@Query("_count") count: Int = 3): Response<FhirPatientBundle>

    @GET("metadata")
    suspend fun capabilityStatement(): Response<Any>
}
