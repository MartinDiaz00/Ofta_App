package com.equipo7.oftaapp.viewmodel

import android.net.Uri
import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.repository.DocumentoRepository
import com.equipo7.oftaapp.repository.DocumentoSeleccionado
import com.equipo7.oftaapp.repository.EntradaExamen
import com.equipo7.oftaapp.repository.ExamenRepository
import com.equipo7.oftaapp.repository.PacienteRepository
import com.equipo7.oftaapp.repository.UsuarioRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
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
class FormularioExamenViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val examenes = mockk<ExamenRepository>(relaxed = true)
    private val pacientes = mockk<PacienteRepository>(relaxed = true)
    private val usuarios = mockk<UsuarioRepository>(relaxed = true)
    private val documentos = mockk<DocumentoRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { pacientes.observarTodos() } returns flowOf(listOf(TestDatos.paciente()))
        coEvery { usuarios.observarPorRol(Rol.OFTALMOLOGO) } returns flowOf(
            listOf(TestDatos.usuario(Rol.OFTALMOLOGO).copy(nombreCompleto = "Dra. Paz"))
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        Captura.entradas.clear()
    }

    private object Captura {
        val entradas = mutableListOf<EntradaExamen>()
    }

    private fun documento() = DocumentoAdjunto(
        id = "doc-1",
        examenId = "exa-1",
        nombreOriginal = "informe.pdf",
        rutaInterna = "documentos/informe.pdf",
        mimeType = "application/pdf",
        tamanoBytes = 10L,
        createdAt = 1L
    )

    private fun viewModel(
        rol: Rol = Rol.TENS,
        examenId: String = "",
        usuario: Usuario = TestDatos.usuario(rol)
    ) = FormularioExamenViewModel(examenes, pacientes, usuarios, documentos, usuario, examenId)

    @Test
    fun formularioNuevoCargaPacientesYProfesionales() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("pac-1", vm.uiState.value.pacienteId)
        assertEquals(listOf("Dra. Paz"), vm.uiState.value.profesionales)
        assertEquals("Dra. Paz", vm.uiState.value.profesional)
        assertEquals(listOf(EstadoExamen.PENDIENTE), vm.uiState.value.estadosDisponibles)
        assertFalse(vm.uiState.value.accesoDenegado)
    }

    @Test
    fun rolPacienteNoPuedeRegistrar() = runTest(dispatcher) {
        val vm = viewModel(rol = Rol.PACIENTE)
        runCurrent()

        assertTrue(vm.uiState.value.accesoDenegado)
        assertEquals("Tu rol no puede registrar exámenes.", vm.uiState.value.errorGeneral)
        assertFalse(vm.uiState.value.cargando)
    }

    @Test
    fun edicionCargaExamenYPermiteCorreccionTens() = runTest(dispatcher) {
        coEvery { examenes.obtenerPorId("exa-1") } returns TestDatos.examen(estado = EstadoExamen.OBSERVADO)
        coEvery { examenes.obtenerDocumentos("exa-1") } returns listOf(documento())

        val vm = viewModel(examenId = "exa-1")
        runCurrent()

        val estado = vm.uiState.value
        assertTrue(estado.modoEdicion)
        assertFalse(estado.cargando)
        assertEquals("pac-1", estado.pacienteId)
        assertEquals("10/12/2025", estado.fecha)
        assertEquals(EstadoExamen.PENDIENTE, estado.estado)
        assertEquals(EstadoExamen.OBSERVADO, estado.estadoOriginal)
        assertEquals("doc-1", estado.documentoExistente?.id)
    }

    @Test
    fun examenInexistenteORolSinPermisoBloqueaLaEdicion() = runTest(dispatcher) {
        coEvery { examenes.obtenerPorId("exa-1") } returns null
        val inexistente = viewModel(examenId = "exa-1")
        runCurrent()
        assertTrue(inexistente.uiState.value.accesoDenegado)
        assertEquals("El examen que intentas editar no existe.", inexistente.uiState.value.errorGeneral)

        coEvery { examenes.obtenerPorId("exa-1") } returns TestDatos.examen()
        val pacienteRol = viewModel(
            rol = Rol.PACIENTE,
            examenId = "exa-1",
            usuario = TestDatos.usuario(Rol.PACIENTE, "pac-1")
        )
        runCurrent()
        assertTrue(pacienteRol.uiState.value.accesoDenegado)
        assertEquals("Tu rol no puede editar este examen.", pacienteRol.uiState.value.errorGeneral)
    }

    @Test
    fun validacionesDeFormularioImpidenGuardar() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()

        vm.setFecha("fecha inválida")
        vm.setHora("25:00")
        vm.setPaciente("")
        vm.setTipoExamen(" ")
        vm.setSucursal(" ")
        vm.setProfesional(" ")
        vm.setOjoEvaluado(" ")
        vm.setObservaciones("x".repeat(501))
        vm.guardar()
        runCurrent()

        val errores = vm.uiState.value.errores
        assertEquals("Claves: ${errores.keys}", 7, errores.size)
        assertTrue(errores.containsKey("paciente"))
        assertTrue(errores.containsKey("fecha"))
        assertTrue(errores.containsKey("hora"))
        assertEquals(500, vm.uiState.value.observaciones.length)
        coVerify(exactly = 0) { examenes.guardar(any(), any(), any()) }
    }

    @Test
    fun estadoSoloSeCambiaALosPermitidosYObservacionesSeLimitan() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()

        vm.setEstado(EstadoExamen.VALIDADO)
        assertEquals(EstadoExamen.PENDIENTE, vm.uiState.value.estado)
        vm.setObservaciones("a".repeat(600))
        assertEquals(500, vm.uiState.value.observaciones.length)
    }

    @Test
    fun guardarExamenNuevoEnvíaFormatoVisibleYMarcaGuardado() = runTest(dispatcher) {
        coEvery { examenes.guardar(any(), any(), any()) } answers {
            Captura.entradas.add(arg(0))
            Result.success("exa-nuevo")
        }
        val vm = viewModel()
        runCurrent()
        vm.setHora("10:30")

        vm.guardar()
        runCurrent()

        assertFalse(vm.uiState.value.guardando)
        assertEquals("exa-nuevo", vm.uiState.value.guardadoId)
        val entrada = Captura.entradas.last()
        assertEquals("pac-1", entrada.pacienteId)
        assertEquals("10:30", entrada.hora)
        assertEquals(EstadoExamen.PENDIENTE, entrada.estado)
        assertNull(vm.uiState.value.errores["paciente"])
    }

    @Test
    fun falloAlGuardarSeMuestraYSePuedeAtender() = runTest(dispatcher) {
        coEvery { examenes.guardar(any(), any(), any()) } returns Result.failure(IllegalStateException("sin DB"))
        val vm = viewModel()
        runCurrent()

        vm.guardar()
        runCurrent()

        assertFalse(vm.uiState.value.guardando)
        assertEquals("sin DB", vm.uiState.value.errorGeneral)
        vm.errorAtendido()
        assertNull(vm.uiState.value.errorGeneral)
    }

    @Test
    fun documentoSePreparaSeQuitaYSeMuestranSusErrores() = runTest(dispatcher) {
        val uri = mockk<Uri>()
        val seleccionado = DocumentoSeleccionado(uri, "informe.pdf", "application/pdf", 10L)
        coEvery { documentos.prepararDocumento(uri) } returns Result.success(seleccionado)
        val vm = viewModel()
        runCurrent()

        vm.seleccionarDocumento(uri)
        runCurrent()
        assertFalse(vm.uiState.value.preparandoDocumento)
        assertEquals("informe.pdf", vm.uiState.value.documentoSeleccionado?.nombre)
        vm.quitarDocumentoSeleccionado()
        assertNull(vm.uiState.value.documentoSeleccionado)

        coEvery { documentos.prepararDocumento(uri) } returns Result.failure(IllegalArgumentException("archivo grande"))
        vm.seleccionarDocumento(uri)
        runCurrent()
        assertEquals("archivo grande", vm.uiState.value.errores["documento"])
    }

    @Test
    fun validarSinDocumentoMuestraErrorEspecifico() = runTest(dispatcher) {
        val vm = viewModel(
            rol = Rol.ADMINISTRADOR,
            examenId = "exa-1",
            usuario = TestDatos.usuario(Rol.ADMINISTRADOR)
        )
        coEvery { examenes.obtenerPorId("exa-1") } returns TestDatos.examen()
        coEvery { examenes.obtenerDocumentos("exa-1") } returns emptyList()
        runCurrent()

        vm.setEstado(EstadoExamen.VALIDADO)
        vm.guardar()
        runCurrent()

        assertTrue(vm.uiState.value.errores.containsKey("documento"))
        assertEquals(
            "Debes adjuntar un documento antes de marcar el examen como validado.",
            vm.uiState.value.errores["estado"]
        )
        coVerify(exactly = 0) { examenes.guardar(any(), any(), any()) }
    }
}
