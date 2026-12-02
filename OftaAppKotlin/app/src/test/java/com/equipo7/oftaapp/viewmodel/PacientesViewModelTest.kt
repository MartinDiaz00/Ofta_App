package com.equipo7.oftaapp.viewmodel

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.repository.PacienteRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PacientesViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repositorio = mockk<PacienteRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { repositorio.observarTodos() } returns flowOf(listOf(TestDatos.paciente()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(rol: Rol = Rol.TENS) = PacientesViewModel(repositorio, TestDatos.usuario(rol))

    private fun editorValido() = EditorPaciente(
        rut = "12.345.678-5",
        nombres = "Camila",
        apellidos = "Rojas",
        fechaNacimiento = "12/03/1995",
        correo = "camila@example.com",
        telefonoPrincipal = "912345678",
        telefonoSecundario = "",
        prevision = "Fonasa"
    )

    @Test
    fun cargaInicialMuestraPacientesYTerminaCargando() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("Camila Rojas", vm.uiState.value.pacientes.first().nombreCompleto)
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun errorAlObservarPacientesSeMuestra() = runTest(dispatcher) {
        coEvery { repositorio.observarTodos() } returns flow { throw IllegalStateException("sin db") }

        val vm = viewModel()
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("No se pudieron cargar los pacientes.", vm.uiState.value.error)
    }

    @Test
    fun edicionRespetaElRolYLasBusquedas() = runTest(dispatcher) {
        val pacienteRol = viewModel(Rol.PACIENTE)
        pacienteRol.abrirNuevo()
        pacienteRol.abrirEditar(TestDatos.paciente())
        assertNull(pacienteRol.uiState.value.editor)

        val vm = viewModel()
        vm.setBusqueda("Camila")
        assertEquals("Camila", vm.uiState.value.busqueda)

        vm.abrirNuevo()
        assertTrue(vm.uiState.value.editor != null)
        vm.actualizarEditor { it.copy(rut = "invalido") }
        assertEquals("invalido", vm.uiState.value.editor?.rut)

        vm.abrirEditar(TestDatos.paciente())
        assertEquals("12/03/1995", vm.uiState.value.editor?.fechaNacimiento)
        vm.cerrarEditor()
        assertNull(vm.uiState.value.editor)
    }

    @Test
    fun guardarConErroresNoLlamaAlRepositorio() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()
        vm.abrirNuevo()
        vm.actualizarEditor {
            it.copy(
                rut = "x",
                nombres = "1",
                apellidos = "Rojas",
                fechaNacimiento = "40/40/3000",
                correo = "correo malo",
                telefonoPrincipal = "123",
                telefonoSecundario = "abc",
                prevision = " "
            )
        }

        vm.guardar()
        runCurrent()

        val errores = vm.uiState.value.editor?.errores.orEmpty()
        assertEquals(7, errores.size)
        assertTrue(errores.containsKey("rut"))
        assertTrue(errores.containsKey("fechaNacimiento"))
        assertTrue(errores.containsKey("telefonoPrincipal"))
        assertTrue(errores.containsKey("prevision"))
        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }

    @Test
    fun guardarValidoNormalizaYLimpiaElEditor() = runTest(dispatcher) {
        coEvery { repositorio.guardar(any()) } returns Result.success("pac-1")
        val vm = viewModel()
        runCurrent()
        vm.abrirNuevo()
        vm.actualizarEditor { editorValido().copy(nombres = "Camila", apellidos = "Rojas", telefonoPrincipal = "912345678") }

        vm.guardar()
        runCurrent()

        assertFalse(vm.uiState.value.guardando)
        assertNull(vm.uiState.value.editor)
        assertEquals("Paciente guardado correctamente.", vm.uiState.value.mensaje)
        coVerify { repositorio.guardar(any()) }
        vm.mensajeAtendido()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun falloDelRepositorioSeMuestraEnElEditor() = runTest(dispatcher) {
        coEvery { repositorio.guardar(any()) } returns Result.failure(IllegalStateException("RUT duplicado"))
        val vm = viewModel()
        runCurrent()
        vm.abrirNuevo()
        vm.actualizarEditor { editorValido() }

        vm.guardar()
        runCurrent()

        assertFalse(vm.uiState.value.guardando)
        assertEquals("RUT duplicado", vm.uiState.value.editor?.errorGeneral)
    }

    @Test
    fun pacienteNoPuedeGuardarYGuardarSinEditorNoHaceNada() = runTest(dispatcher) {
        val pacienteRol = viewModel(Rol.PACIENTE)
        pacienteRol.guardar()
        coVerify(exactly = 0) { repositorio.guardar(any()) }

        val vm = viewModel()
        vm.guardar()
        coVerify(exactly = 0) { repositorio.guardar(any()) }
        assertTrue(vm.uiState.value.editor == null)
    }
}
