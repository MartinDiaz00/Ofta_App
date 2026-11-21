package com.equipo7.oftaapp.viewmodel

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.FiltrosExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.repository.ExamenRepository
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
class ExamenesViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repositorio = mockk<ExamenRepository>(relaxed = true)
    private val usuario = TestDatos.usuario(Rol.OFTALMOLOGO)

    private val pendiente = TestDatos.examen(id = "exa-1", estado = EstadoExamen.PENDIENTE)
    private val validado = TestDatos.examen(id = "exa-2", estado = EstadoExamen.VALIDADO).copy(
        tipoExamen = "Retina",
        sucursal = "Santiago",
        fecha = "2025-12-11"
    )
    private val entregado = TestDatos.examen(id = "exa-3", estado = EstadoExamen.ENTREGADO).copy(
        pacienteNombre = "Otro Paciente",
        fecha = "2025-12-12"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { repositorio.observarTodos(usuario) } returns flowOf(listOf(pendiente, validado, entregado))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(estadoInicial: EstadoExamen? = null) =
        ExamenesViewModel(repositorio, usuario, estadoInicial)

    @Test
    fun estadoInicialFiltraPeroElTotalEsGlobal() = runTest(dispatcher) {
        val vm = viewModel(EstadoExamen.PENDIENTE)
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals(3, vm.uiState.value.total)
        assertEquals(1, vm.uiState.value.examenes.size)
        assertEquals("exa-1", vm.uiState.value.examenes.first().id)
        colector.cancel()
    }

    @Test
    fun filtrosDeTextoEstadoTipoYSucursalSeCombinan() = runTest(dispatcher) {
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()
        assertEquals(3, vm.uiState.value.examenes.size)

        vm.setTexto("Otro")
        runCurrent()
        assertEquals(1, vm.uiState.value.examenes.size)
        assertEquals("exa-3", vm.uiState.value.examenes.first().id)

        vm.limpiar()
        vm.setEstado(EstadoExamen.VALIDADO)
        runCurrent()
        assertEquals(1, vm.uiState.value.examenes.size)

        vm.setTipo("Retina")
        runCurrent()
        assertEquals("exa-2", vm.uiState.value.examenes.first().id)

        vm.limpiar()
        vm.setSucursal("Santiago")
        runCurrent()
        assertEquals("exa-2", vm.uiState.value.examenes.first().id)
        colector.cancel()
    }

    @Test
    fun filtrosDeFechaYLimpiezaRestauranLaLista() = runTest(dispatcher) {
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        vm.setDesde("2025-12-12")
        runCurrent()
        assertEquals("exa-3", vm.uiState.value.examenes.single().id)

        vm.limpiar()
        vm.setHasta("2025-12-10")
        runCurrent()
        assertEquals(1, vm.uiState.value.examenes.size)
        assertEquals("exa-1", vm.uiState.value.examenes.first().id)

        vm.limpiar()
        runCurrent()
        assertEquals(3, vm.uiState.value.examenes.size)
        assertEquals(FiltrosExamen(), vm.uiState.value.filtros)
        assertNull(vm.uiState.value.error)
        colector.cancel()
    }

    @Test
    fun errorAlObservarExamenesSeMuestra() = runTest(dispatcher) {
        every { repositorio.observarTodos(usuario) } returns flow { throw IllegalStateException("sin servicio") }
        val vm = viewModel()
        val colector = launch { vm.uiState.collect { } }
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("No se pudieron cargar los exámenes.", vm.uiState.value.error)
        colector.cancel()
    }
}
