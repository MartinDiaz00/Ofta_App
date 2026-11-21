package com.equipo7.oftaapp.repository

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.dao.PacienteDao
import com.equipo7.oftaapp.network.FhirRemoteService
import com.equipo7.oftaapp.network.SincronizacionMonitor
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

class PacienteRepositoryTest {
    private val dao = mockk<PacienteDao>(relaxed = true)
    private val fhir = mockk<FhirRemoteService>()
    private val database = mockk<AppDatabase> {
        every { transactionExecutor } returns Executor { tarea -> tarea.run() }
        every { suspendingTransactionContext } returns ThreadLocal<CoroutineContext>()
        every { beginTransaction() } answers { }
        every { setTransactionSuccessful() } answers { }
        every { endTransaction() } answers { }
        every { pacienteDao() } returns dao
    }
    private val repositorio = PacienteRepository(database, fhir)

    @After
    fun tearDown() {
        SincronizacionMonitor.exito()
    }

    private fun prepararGuardado() {
        coEvery { dao.existeRut(any(), any()) } returns false
        coEvery { fhir.sincronizarPaciente(any()) } answers {
            Captura.pacientes.add(firstArg())
            Result.success("1001")
        }
    }

    private object Captura {
        val pacientes = mutableListOf<com.equipo7.oftaapp.model.Paciente>()
    }

    @Test
    fun observacionesYConsultasMapeanEntidadesADominio() = runTest {
        val entidad = TestDatos.pacienteEntity()
        every { dao.observarTodos() } returns flowOf(listOf(entidad))
        every { dao.observarPorId("pac-1") } returns flowOf(entidad)
        coEvery { dao.obtenerPorId("pac-1") } returns entidad
        coEvery { dao.contar() } returns 7

        assertEquals("Camila Rojas", repositorio.observarTodos().first().first().nombreCompleto)
        assertEquals("15.790.867-2", repositorio.observarPorId("pac-1").first()?.rut)
        assertEquals("pac-1", repositorio.obtenerPorId("pac-1")?.id)
        assertEquals(7, repositorio.contar())
    }

    @Test
    fun datosInvalidosSeRechazanAntesDeEscribir() = runTest {
        val casos = listOf(
            TestDatos.paciente().copy(rut = "abc") to "RUT",
            TestDatos.paciente().copy(nombreCompleto = "A") to "nombre",
            TestDatos.paciente().copy(fechaNacimiento = "2999-01-01") to "nacimiento",
            TestDatos.paciente().copy(correo = "correo-malo") to "correo",
            TestDatos.paciente().copy(telefonoPrincipal = "123") to "teléfono",
            TestDatos.paciente().copy(telefonoSecundario = "123") to "secundario",
            TestDatos.paciente().copy(prevision = " ") to "previsión"
        )
        casos.forEach { (paciente, texto) ->
            val resultado = repositorio.guardar(paciente)
            assertTrue("Caso $texto debería fallar", resultado.isFailure)
            assertTrue(resultado.exceptionOrNull()?.message?.contains(texto, ignoreCase = true) == true)
        }
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun rutDuplicadoSeRechaza() = runTest {
        coEvery { dao.existeRut(any(), any()) } returns true

        val resultado = repositorio.guardar(TestDatos.paciente())

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message?.contains("Ya existe") == true)
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun guardarNuevoPacienteNormalizaYSincronizaConFhir() = runTest {
        prepararGuardado()
        val paciente = TestDatos.paciente().copy(
            id = "",
            nombreCompleto = "  Camila   Rojas ",
            telefonoPrincipal = "912345678",
            telefonoSecundario = " "
        )

        val resultado = repositorio.guardar(paciente)

        assertTrue(resultado.isSuccess)
        assertTrue(resultado.getOrThrow().startsWith("pac-"))
        coVerify { dao.insertar(any()) }
        val sincronizado = Captura.pacientes.last()
        assertEquals("Camila Rojas", sincronizado.nombreCompleto)
        assertEquals("+56912345678", sincronizado.telefonoPrincipal)
        assertEquals(null, sincronizado.telefonoSecundario)
        assertEquals(SincronizacionMonitor.Estado.SINCRONIZADO, SincronizacionMonitor.estado.value)
    }

    @Test
    fun actualizarPacienteUsaDaoYMarcaFalloDeFhirComoPendiente() = runTest {
        prepararGuardado()
        coEvery { fhir.sincronizarPaciente(any()) } returns Result.failure(IllegalStateException("sin red"))
        SincronizacionMonitor.exito()

        val resultado = repositorio.guardar(TestDatos.paciente(id = "pac-1").copy(prevision = "Isapre"))

        assertTrue(resultado.isSuccess)
        assertEquals("pac-1", resultado.getOrThrow())
        coVerify { dao.actualizar(any()) }
        assertEquals(SincronizacionMonitor.Estado.PENDIENTE, SincronizacionMonitor.estado.value)
    }

    @Test
    fun sincronizarPendientesCuentaLosPacientesYOErrorDeConfiguracion() = runTest {
        every { dao.observarTodos() } returns flowOf(listOf(TestDatos.pacienteEntity(), TestDatos.pacienteEntity("pac-2")))
        coEvery { fhir.sincronizarPaciente(any()) } returns Result.success("1001")

        assertEquals(2, repositorio.sincronizarPendentes().getOrThrow())

        val sinServicio = PacienteRepository(database, null)
        assertTrue(sinServicio.sincronizarPendentes().isFailure)
    }
}
