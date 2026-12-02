package com.equipo7.oftaapp.viewmodel

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.repository.AutenticacionRepository
import com.equipo7.oftaapp.repository.DatosDemo
import com.equipo7.oftaapp.repository.PreferenciasRepository
import com.equipo7.oftaapp.repository.ResultadoLogin
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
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
class SesionViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val autenticacion = mockk<AutenticacionRepository>()
    private val datosDemo = mockk<DatosDemo>()
    private val preferencias = mockk<PreferenciasRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkAll()
    }

    private fun viewModel() = SesionViewModel(autenticacion, datosDemo, preferencias)

    @Test
    fun falloAlPrepararDatosDemoSeMuestraYTerminaCarga() = runTest(dispatcher) {
        coEvery { datosDemo.inicializar() } throws IllegalStateException("Demo no disponible")

        val vm = viewModel()
        runCurrent()

        assertEquals("Demo no disponible", vm.uiState.value.error)
        assertFalse(vm.uiState.value.preparando)
    }

    @Test
    fun camposVaciosYOContrasenaCortaNoLlamanAlRepositorio() = runTest(dispatcher) {
        coEvery { datosDemo.inicializar() } returns Unit
        val vm = viewModel()
        runCurrent()

        vm.iniciarSesion("   ", "123")
        runCurrent()

        assertEquals("Ingresa tu usuario.", vm.uiState.value.errores["usuario"])
        assertEquals("La contraseña debe tener al menos 4 caracteres.", vm.uiState.value.errores["contrasena"])
        coVerify(exactly = 0) { autenticacion.autenticar(any(), any()) }

        vm.iniciarSesion("tens", "   ")
        assertEquals("Ingresa tu contraseña.", vm.uiState.value.errores["contrasena"])

        vm.errorAtendido()
        assertTrue(vm.uiState.value.errores.isEmpty())
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun loginValidoGuardaSesionSinTransmisionExterna() = runTest(dispatcher) {
        coEvery { datosDemo.inicializar() } returns Unit
        coEvery { autenticacion.autenticar("tens", "1234") } returns ResultadoLogin(
            usuario = TestDatos.usuario(Rol.TENS)
        )
        val vm = viewModel()
        runCurrent()

        vm.iniciarSesion("tens", "1234")
        runCurrent()

        assertEquals(Rol.TENS, vm.uiState.value.usuario?.rol)
        assertFalse(vm.uiState.value.preparando)
        assertNull(vm.uiState.value.error)
        verify { preferencias.guardarSesion("usr-1") }
        // FHIR fue eliminado: iniciar sesión no propaga rol ni datos a ningún servicio externo.
        // Única interacción saliente: autenticación local + sesión persistida; no hay transmisión externa.
        coVerify(exactly = 1) { autenticacion.autenticar("tens", "1234") }
    }

    @Test
    fun credencialesInvalidasMuestranErrorSinGuardarSesion() = runTest(dispatcher) {
        coEvery { datosDemo.inicializar() } returns Unit
        coEvery { autenticacion.autenticar("tens", "wrong") } returns ResultadoLogin(
            error = "Usuario o contraseña incorrectos."
        )
        val vm = viewModel()
        runCurrent()

        vm.iniciarSesion("tens", "wrong")
        runCurrent()

        assertEquals("Usuario o contraseña incorrectos.", vm.uiState.value.error)
        assertNull(vm.uiState.value.usuario)
        verify(exactly = 0) { preferencias.guardarSesion(any()) }
    }

    @Test
    fun cerrarSesionLimpiaUsuarioRolYAlmacenamiento() = runTest(dispatcher) {
        coEvery { datosDemo.inicializar() } returns Unit
        coEvery { autenticacion.autenticar("admin", "1234") } returns ResultadoLogin(
            usuario = TestDatos.usuario(Rol.ADMINISTRADOR)
        )
        val vm = viewModel()
        runCurrent()
        vm.iniciarSesion("admin", "1234")
        runCurrent()

        vm.cerrarSesion()
        runCurrent()

        assertNull(vm.uiState.value.usuario)
        assertFalse(vm.uiState.value.preparando)
        verify { preferencias.cerrarSesion() }
        // Rol local limpiado; no queda transmisión externa pendiente (FHIR eliminado).
        assertEquals(null, vm.uiState.value.usuario?.rol)
    }
}
