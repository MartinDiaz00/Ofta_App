package com.equipo7.oftaapp.network

import com.equipo7.oftaapp.network.api.ExternaApiService
import com.equipo7.oftaapp.network.fhir.FhirHumanName
import com.equipo7.oftaapp.network.fhir.FhirPatient
import com.equipo7.oftaapp.network.fhir.FhirPatientBundle
import com.equipo7.oftaapp.network.fhir.FhirPatientEntry
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class ExternaRemoteServiceTest {
    private val api = mockk<ExternaApiService>()
    private val servicio = ExternaRemoteService(api)

    private fun bundle(vararg pacientes: FhirPatient?) = FhirPatientBundle(
        resourceType = "Bundle",
        type = "searchset",
        total = 99,
        entry = pacientes.map { FhirPatientEntry(it) }
    )

    @Test
    fun parseaNombresSinteticosYRespetaElTotal() = runTest {
        coEvery { api.searchPatients(3) } returns Response.success(
            bundle(
                FhirPatient(id = "1", name = listOf(FhirHumanName(text = "Ana Torres"))),
                FhirPatient(id = "2", name = listOf(FhirHumanName(given = listOf("Luis"), family = "Pérez"))),
                FhirPatient(id = "3", name = listOf(FhirHumanName(text = "  "), FhirHumanName(text = "Segundo"))),
                FhirPatient(id = "4", name = listOf(FhirHumanName(text = "Cuarto"))),
                null
            )
        )

        val resultado = servicio.consultarPacientesSinteticos()

        assertTrue(resultado.isSuccess)
        val datos = resultado.getOrThrow()
        assertEquals(99, datos.total)
        assertEquals(listOf("Ana Torres", "Luis Pérez", "Paciente sintético"), datos.nombres)
        assertTrue(datos.mensaje.contains("API externa OK"))
        assertTrue(datos.mensaje.contains("3 nombres sintéticos"))
        coVerify(exactly = 1) { api.searchPatients(3) }
    }

    @Test
    fun sinNombresUsaMarcadorYSinTotalUsaTamanoDeEntradas() = runTest {
        coEvery { api.searchPatients(3) } returns Response.success(
            FhirPatientBundle(
                entry = listOf(
                    FhirPatientEntry(FhirPatient(id = "1", name = listOf(FhirHumanName(text = " ")))),
                    FhirPatientEntry(FhirPatient(id = "2")),
                    FhirPatientEntry(null)
                )
            )
        )

        val datos = servicio.consultarPacientesSinteticos().getOrThrow()

        assertEquals(3, datos.total)
        assertEquals(listOf("Paciente sintético"), datos.nombres)
    }

    @Test
    fun httpErrorIncluyeCodigoYDetalle() = runTest {
        coEvery { api.searchPatients(3) } returns Response.error(
            503,
            "servidor externo caído".toResponseBody("text/plain".toMediaType())
        )

        val resultado = servicio.consultarPacientesSinteticos()

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("HTTP 503") == true)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("servidor externo caído") == true)
    }

    @Test
    fun cuerpoVacioYOErrorDeRedSePropagan() = runTest {
        coEvery { api.searchPatients(3) } returns Response.success(null)
        val vacio = servicio.consultarPacientesSinteticos()
        assertTrue(vacio.isFailure)
        assertTrue(vacio.exceptionOrNull()?.message?.contains("vacía") == true)

        coEvery { api.searchPatients(3) } throws java.io.IOException("sin red")
        val sinRed = servicio.consultarPacientesSinteticos()
        assertTrue(sinRed.isFailure)
        assertEquals("sin red", sinRed.exceptionOrNull()?.message)
    }

    @Test
    fun verificarDisponibilidadDistingueOkDeHttpError() = runTest {
        coEvery { api.capabilityStatement() } returns Response.success(Any())
        assertTrue(servicio.verificarDisponibilidad().getOrThrow().contains("disponible (200)"))

        coEvery { api.capabilityStatement() } returns Response.error(
            500,
            "".toResponseBody("text/plain".toMediaType())
        )
        val fallo = servicio.verificarDisponibilidad()
        assertFalse(fallo.isSuccess)
        assertEquals("HTTP 500", fallo.exceptionOrNull()?.message)
    }
}
