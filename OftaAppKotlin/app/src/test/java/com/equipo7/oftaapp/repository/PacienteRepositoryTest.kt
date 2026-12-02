package com.equipo7.oftaapp.repository

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.dao.PacienteDao
import com.equipo7.oftaapp.data.local.entity.PacienteEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executor

class PacienteRepositoryTest {
    private val dao = mockk<PacienteDao>(relaxed = true)
    private val database = mockk<AppDatabase> {
        every { transactionExecutor } returns Executor { tarea -> tarea.run() }
        every { suspendingTransactionContext } returns ThreadLocal<CoroutineContext>()
        every { beginTransaction() } answers { }
        every { setTransactionSuccessful() } answers { }
        every { endTransaction() } answers { }
        every { pacienteDao() } returns dao
    }
    // PacienteRepository solo persiste localmente; no recibe ningún servicio remoto.
    private val repositorio = PacienteRepository(database)

    private val insertados = mutableListOf<PacienteEntity>()
    private val actualizados = mutableListOf<PacienteEntity>()

    private fun prepararGuardado() {
        coEvery { dao.existeRut(any(), any()) } returns false
        coEvery { dao.insertar(any()) } answers { insertados.add(firstArg()) }
        coEvery { dao.actualizar(any()) } answers { actualizados.add(firstArg()) }
    }

    @Test
    fun observacionesYConsultasMapeanEntidadesADominio() = runTest {
        val entidad = TestDatos.pacienteEntity()
        every { dao.observarTodos() } returns flowOf(listOf(entidad))
        every { dao.observarPorId("pac-1") } returns flowOf(entidad)
        coEvery { dao.obtenerPorId("pac-1") } returns entidad
        coEvery { dao.contar() } returns 7

        assertEquals("Camila Rojas", repositorio.observarTodos().first().first().nombreCompleto)
        assertEquals("12.345.678-5", repositorio.observarPorId("pac-1").first()?.rut)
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
    fun guardarNuevoPacienteNormalizaYNoTransmiteDatosExternos() = runTest {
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
        // No existe servicio remoto inyectado: solo se persiste localmente (nada de transmisión externa).
        val persistido = insertados.last()
        assertEquals("Camila Rojas", persistido.nombreCompleto)
        assertEquals("+56912345678", persistido.telefonoPrincipal)
        assertEquals(null, persistido.telefonoSecundario)
        coVerify(exactly = 0) { dao.actualizar(any()) }
    }

    @Test
    fun actualizarPacienteUsaDaoSinTransmisionExterna() = runTest {
        prepararGuardado()

        val resultado = repositorio.guardar(TestDatos.paciente(id = "pac-1").copy(prevision = "Isapre"))

        assertTrue(resultado.isSuccess)
        assertEquals("pac-1", resultado.getOrThrow())
        coVerify { dao.actualizar(any()) }
        // Sin servicio remoto: la actualización solo toca el DAO local.
        assertEquals("Isapre", actualizados.last().prevision)
        coVerify(exactly = 0) { dao.insertar(any()) }
    }

    @Test
    fun sincronizarPendentesNoTransmiteNadaYDevuelveCero() = runTest {
        every { dao.observarTodos() } returns flowOf(listOf(TestDatos.pacienteEntity(), TestDatos.pacienteEntity("pac-2")))

        // FHIR y sincronización remota fueron eliminados; no hay transmisión externa que realizar.
        assertEquals(0, repositorio.sincronizarPendentes().getOrThrow())

        val otraInstancia = PacienteRepository(database)
        assertTrue(otraInstancia.sincronizarPendentes().isSuccess)
        coVerify(exactly = 0) { dao.insertar(any()) }
        coVerify(exactly = 0) { dao.actualizar(any()) }
    }
}
