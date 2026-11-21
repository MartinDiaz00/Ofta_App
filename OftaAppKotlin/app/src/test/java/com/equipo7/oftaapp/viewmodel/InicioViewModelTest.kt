package com.equipo7.oftaapp.viewmodel

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.repository.ExamenRepository
import com.equipo7.oftaapp.repository.PacienteRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class InicioViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val examenes = mockk<ExamenRepository>(relaxed = true)
    private val pacientes = mockk<PacienteRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun examenes() = listOf(
        TestDatos.examen(id = "e1", estado = EstadoExamen.PENDIENTE),
        TestDatos.examen(id = "e2", estado = EstadoExamen.VALIDADO),
        TestDatos.examen(id = "e3", estado = EstadoExamen.OBSERVADO),
        TestDatos.examen(id = "e4", estado = EstadoExamen.ENTREGADO),
        TestDatos.examen(id = "e5", estado = EstadoExamen.PENDIENTE),
        TestDatos.examen(id = "e6", estado = EstadoExamen.PENDIENTE)
    )

    @Test
    fun resumenCuentaEstadosYLimitaLaLista() = runTest(dispatcher) {
        val usuario = TestDatos.usuario(Rol.OFTALMOLOGO)
        every { examenes.observarTodos(usuario) } returns flowOf(examenes())
        every { pacientes.observarTodos() } returns flowOf(
            listOf(TestDatos.paciente(), TestDatos.paciente("pac-2"))
        )

        val vm = InicioViewModel(examenes, pacientes, usuario)
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        val estado = vm.uiState.value
        assertFalse(estado.cargando)
        assertEquals(6, estado.totalExamenes)
        assertEquals(5, estado.examenes.size)
        assertEquals(2, estado.pacientes)
        assertEquals(3, estado.pendientes)
        assertEquals(1, estado.validados)
        assertEquals(1, estado.observados)
        assertEquals(1, estado.entregados)
        colector.cancel()
    }

    @Test
    fun rolPacienteSoloCuentaSuFicha() = runTest(dispatcher) {
        val usuario = TestDatos.usuario(Rol.PACIENTE, "pac-1")
        every { examenes.observarTodos(usuario) } returns flowOf(examenes().take(2))
        every { pacientes.observarTodos() } returns flowOf(emptyList())

        val vm = InicioViewModel(examenes, pacientes, usuario)
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        assertEquals(1, vm.uiState.value.pacientes)
        assertEquals(2, vm.uiState.value.totalExamenes)
        colector.cancel()
    }

    @Test
    fun errorDeCargaSeMuestra() = runTest(dispatcher) {
        val usuario = TestDatos.usuario(Rol.OFTALMOLOGO)
        every { examenes.observarTodos(usuario) } returns flow { throw IllegalStateException("sin red") }
        every { pacientes.observarTodos() } returns flowOf(emptyList())

        val vm = InicioViewModel(examenes, pacientes, usuario)
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("No se pudieron cargar los datos.", vm.uiState.value.error)
        colector.cancel()
    }
}
