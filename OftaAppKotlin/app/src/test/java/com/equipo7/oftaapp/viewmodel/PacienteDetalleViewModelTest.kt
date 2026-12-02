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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PacienteDetalleViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val pacientes = mockk<PacienteRepository>(relaxed = true)
    private val examenes = mockk<ExamenRepository>(relaxed = true)
    private val usuario = TestDatos.usuario(Rol.OFTALMOLOGO)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { pacientes.observarPorId("pac-1") } returns flowOf(TestDatos.paciente())
        every { examenes.observarTodos(usuario) } returns flowOf(
            listOf(
                TestDatos.examen(id = "e1", estado = EstadoExamen.PENDIENTE).copy(tipoExamen = "Retina"),
                TestDatos.examen(id = "e2", estado = EstadoExamen.VALIDADO).copy(tipoExamen = "Fondo de ojo"),
                TestDatos.examen(id = "e3", estado = EstadoExamen.PENDIENTE, pacienteId = "pac-2")
                    .copy(tipoExamen = "Córnea")
            )
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = PacienteDetalleViewModel(pacientes, examenes, usuario, "pac-1")

    @Test
    fun fichaMuestraSoloExamenesDelPacienteYTiposOrdenados() = runTest(dispatcher) {
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        val estado = vm.uiState.value
        assertFalse(estado.cargando)
        assertEquals("Camila Rojas", estado.paciente?.nombreCompleto)
        assertEquals(2, estado.examenes.size)
        assertEquals(2, estado.totalExamenes)
        assertEquals(listOf("Fondo de ojo", "Retina"), estado.tiposDisponibles)
        assertNull(estado.error)
        colector.cancel()
    }

    @Test
    fun seleccionarTipoFiltraLaLista() = runTest(dispatcher) {
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        vm.setTipoExamen("Retina")
        runCurrent()

        assertEquals(1, vm.uiState.value.examenes.size)
        assertEquals("e1", vm.uiState.value.examenes.first().id)
        assertEquals(2, vm.uiState.value.totalExamenes)
        assertEquals("Retina", vm.uiState.value.tipoSeleccionado)
        colector.cancel()
    }

    @Test
    fun pacienteInexistenteMuestraError() = runTest(dispatcher) {
        every { pacientes.observarPorId("pac-1") } returns flowOf(null)
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("Paciente no encontrado.", vm.uiState.value.error)
        colector.cancel()
    }

    @Test
    fun errorDeCargaSeMuestra() = runTest(dispatcher) {
        every { pacientes.observarPorId("pac-1") } returns flow { throw IllegalStateException("sin ficha") }
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("No se pudo cargar la ficha.", vm.uiState.value.error)
        colector.cancel()
    }
}
