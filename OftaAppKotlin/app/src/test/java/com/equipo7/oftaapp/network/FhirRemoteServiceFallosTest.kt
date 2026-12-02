package com.equipo7.oftaapp.network

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.network.api.FhirApiService
import com.equipo7.oftaapp.network.fhir.FhirDiagnosticReport
import com.equipo7.oftaapp.network.fhir.FhirDiagnosticReportBundle
import com.equipo7.oftaapp.network.fhir.FhirDiagnosticReportEntry
import com.equipo7.oftaapp.network.fhir.FhirPatient
import com.equipo7.oftaapp.network.fhir.FhirPatientBundle
import com.equipo7.oftaapp.network.fhir.FhirPatientEntry
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class FhirRemoteServiceFallosTest {
    private class ApiFalso : FhirApiService {
        var metadata: Response<Any> = Response.success(Any())
        var pacientes: Response<FhirPatientBundle> = Response.success(FhirPatientBundle())
        var reportes: Response<FhirDiagnosticReportBundle> = Response.success(FhirDiagnosticReportBundle())
        var creacionPaciente: Response<FhirPatient> = Response.success(FhirPatient(id = "1001"))
        var actualizacionPaciente: Response<FhirPatient> = Response.success(FhirPatient(id = "1001"))
        var creacionReporte: Response<FhirDiagnosticReport> = Response.success(FhirDiagnosticReport(id = "2001"))
        var falloBusquedaPacientes = false
        var falloBusquedaReportes = false
        val eventos = mutableListOf<String>()
        var ultimoPacienteCreado: FhirPatient? = null
        var ultimoReporteCreado: FhirDiagnosticReport? = null

        override suspend fun searchPatients(name: String?, identifier: String?): Response<FhirPatientBundle> {
            eventos += "searchPatients:$identifier"
            if (identifier == null && falloBusquedaPacientes) throw java.io.IOException("sin red")
            return pacientes
        }

        override suspend fun getPatient(id: String): Response<FhirPatient> = Response.success(FhirPatient(id))

        override suspend fun createPatient(patient: FhirPatient): Response<FhirPatient> {
            eventos += "createPatient"
            ultimoPacienteCreado = patient
            return creacionPaciente
        }

        override suspend fun updatePatient(id: String, patient: FhirPatient): Response<FhirPatient> {
            eventos += "updatePatient:$id"
            return actualizacionPaciente
        }

        override suspend fun searchDiagnosticReports(
            subject: String?,
            status: String?,
            identifier: String?
        ): Response<FhirDiagnosticReportBundle> {
            eventos += "searchReports:$identifier"
            if (identifier == null && falloBusquedaReportes) throw java.io.IOException("sin red")
            return reportes
        }

        override suspend fun getDiagnosticReport(id: String): Response<FhirDiagnosticReport> =
            Response.success(FhirDiagnosticReport(id = id))

        override suspend fun createDiagnosticReport(report: FhirDiagnosticReport): Response<FhirDiagnosticReport> {
            eventos += "createReport"
            ultimoReporteCreado = report
            return creacionReporte
        }

        override suspend fun updateDiagnosticReport(
            id: String,
            report: FhirDiagnosticReport
        ): Response<FhirDiagnosticReport> {
            eventos += "updateReport:$id"
            return Response.success(FhirDiagnosticReport(id = id))
        }

        override suspend fun capabilityStatement(): Response<Any> = metadata
    }

    private fun <T> error(code: Int, texto: String): Response<T> =
        Response.error(code, texto.toResponseBody("text/plain".toMediaType()))

    @Test
    fun verificarConexionResumeMetadataYConteos() = runTest {
        val api = ApiFalso().apply {
            pacientes = Response.success(FhirPatientBundle(total = 5))
            reportes = Response.success(FhirDiagnosticReportBundle(total = 2))
        }

        val estado = FhirRemoteService(api).verificarConexion().getOrThrow()

        assertTrue(estado.ok)
        assertTrue(estado.mensaje.contains(FhirNetworkModule.baseUrl()))
        assertTrue(estado.detalle!!.contains("Patients en servidor FHIR: 5"))
        assertTrue(estado.detalle.contains("DiagnosticReports en servidor FHIR: 2"))
    }

    @Test
    fun verificarConexionFallaSiMetadataNoEsOk() = runTest {
        val api = ApiFalso().apply { metadata = error(503, "FHIR caído") }

        val resultado = FhirRemoteService(api).verificarConexion()

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("metadata") == true)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("503") == true)
    }

    @Test
    fun verificarConexionMarcaConteosNoDisponiblesSiBusquedasFallan() = runTest {
        val api = ApiFalso().apply {
            falloBusquedaPacientes = true
            falloBusquedaReportes = true
        }

        val estado = FhirRemoteService(api).verificarConexion().getOrThrow()

        assertTrue(estado.ok)
        assertTrue(estado.detalle!!.contains("Patients en servidor FHIR: no disponible (sin respuesta)"))
        assertTrue(estado.detalle.contains("DiagnosticReports en servidor FHIR: no disponible (sin respuesta)"))
    }

    @Test
    fun busquedaFallidaNoImpideCrearPaciente() = runTest {
        val api = ApiFalso().apply {
            pacientes = error(404, "sin soporte")
        }

        val id = FhirRemoteService(api).sincronizarPaciente(TestDatos.paciente()).getOrThrow()

        assertEquals("1001", id)
        assertTrue(api.eventos.contains("createPatient"))
        assertNull(api.ultimoPacienteCreado?.id)
    }

    @Test
    fun pacienteEncontradoSeActualizaYErrorDeActualizacionSePropaga() = runTest {
        val api = ApiFalso().apply {
            pacientes = Response.success(FhirPatientBundle(entry = listOf(FhirPatientEntry(FhirPatient(id = "55")))))
            actualizacionPaciente = Response.success(FhirPatient(id = "55"))
        }
        val servicio = FhirRemoteService(api)

        assertEquals("55", servicio.sincronizarPaciente(TestDatos.paciente()).getOrThrow())
        assertTrue(api.eventos.contains("updatePatient:55"))

        api.actualizacionPaciente = error(409, "conflicto")
        val fallo = servicio.sincronizarPaciente(TestDatos.paciente())
        assertTrue(fallo.isFailure)
        assertTrue(fallo.exceptionOrNull()?.message?.contains("paciente HTTP 409") == true)
    }

    @Test
    fun listarPacientesRemotosMapeaRecursosYOErrores() = runTest {
        val api = ApiFalso().apply {
            pacientes = Response.success(
                FhirPatientBundle(
                    entry = listOf(
                        FhirPatientEntry(FhirPatient(id = "1", name = listOf(com.equipo7.oftaapp.network.fhir.FhirHumanName(text = "Ana")))),
                        FhirPatientEntry(null)
                    )
                )
            )
        }
        val servicio = FhirRemoteService(api)

        val pacientes = servicio.listarPacientesRemotos().getOrThrow()
        assertEquals(1, pacientes.size)
        assertEquals("Ana", pacientes.first().nombreCompleto)

        api.pacientes = error(500, "falló")
        assertTrue(servicio.listarPacientesRemotos().isFailure)
    }

    @Test
    fun examenSinRutCreaPatientSinteticoYReferenciaElReporte() = runTest {
        val api = ApiFalso()
        val examen = TestDatos.examen().copy(pacienteRut = "")

        val id = FhirRemoteService(api).sincronizarExamen(examen).getOrThrow()

        assertEquals("2001", id)
        assertTrue(api.ultimoPacienteCreado?.identifier?.first()?.value!!.contains("SIN-RUT-pac-1"))
        assertEquals("Patient/1001", api.ultimoReporteCreado?.subject?.reference)
    }

    @Test
    fun examenFallaSiNoSePudoCrearElPatientReferenciado() = runTest {
        val api = ApiFalso().apply {
            creacionPaciente = Response.success(FhirPatient(id = null))
        }

        val resultado = FhirRemoteService(api).sincronizarExamen(TestDatos.examen())

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("no devolvió el id") == true)
    }

    @Test
    fun errorAlCrearReporteSePropaga() = runTest {
        val api = ApiFalso().apply {
            creacionReporte = error(422, "subject obligatorio")
        }

        val resultado = FhirRemoteService(api).sincronizarExamen(TestDatos.examen())

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("examen HTTP 422") == true)
    }
}
