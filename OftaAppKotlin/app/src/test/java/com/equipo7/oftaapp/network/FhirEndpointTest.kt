package com.equipo7.oftaapp.network

import org.junit.Assert.assertEquals
import org.junit.Test

class FhirEndpointTest {
    @Test
    fun emuladorUsaLoopbackEspecial() {
        val url = FhirEndpoint.inicial(
            esEmulador = true,
            urlEmulador = "http://10.0.2.2:8080/fhir/",
            urlLan = "http://192.168.1.37:8080/fhir/"
        )

        assertEquals("http://10.0.2.2:8080/fhir/", url)
    }

    @Test
    fun telefonoFisicoUsaIpPrivadaDelPc() {
        val url = FhirEndpoint.inicial(
            esEmulador = false,
            urlEmulador = "http://10.0.2.2:8080/fhir/",
            urlLan = "http://192.168.1.37:8080/fhir/"
        )

        assertEquals("http://192.168.1.37:8080/fhir/", url)
    }
}
