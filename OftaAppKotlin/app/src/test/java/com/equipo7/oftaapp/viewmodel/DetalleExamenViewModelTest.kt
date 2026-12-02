package com.equipo7.oftaapp.viewmodel

import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.repository.DocumentoRepository
import com.equipo7.oftaapp.repository.ExamenRepository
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
class DetalleExamenViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val repositorio = mockk<ExamenRepository>(relaxed = true)
    private val documentos = mockk<DocumentoRepository>(relaxed = true)
    private val usuario = TestDatos.usuario(Rol.OFTALMOLOGO)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { repositorio.observarPorId("exa-1", usuario) } returns flowOf(TestDatos.examen())
        coEvery { repositorio.observarDocumentos("exa-1") } returns flowOf(listOf(documento()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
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

    private fun viewModel() = DetalleExamenViewModel(repositorio, documentos, usuario, "exa-1")

    @Test
    fun cargaExamenYDocumentos() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("exa-1", vm.uiState.value.examen?.id)
        assertEquals("doc-1", vm.uiState.value.documentos.first().id)
    }

    @Test
    fun examenNoEncontradoMuestraError() = runTest(dispatcher) {
        coEvery { repositorio.observarPorId("exa-1", usuario) } returns flowOf(null)

        val vm = viewModel()
        runCurrent()

        assertFalse(vm.uiState.value.cargando)
        assertEquals("Examen no encontrado.", vm.uiState.value.error)
    }

    @Test
    fun erroresDeCargaSeMuestran() = runTest(dispatcher) {
        coEvery { repositorio.observarPorId("exa-1", usuario) } returns flow { throw IllegalStateException("sin red") }
        coEvery { repositorio.observarDocumentos("exa-1") } returns flow { throw IllegalStateException("sin archivos") }

        val vm = viewModel()
        runCurrent()

        assertEquals("No se pudieron cargar los documentos adjuntos.", vm.uiState.value.error)
    }

    @Test
    fun cambiarEstadoActualizaYMuestraMensaje() = runTest(dispatcher) {
        coEvery { repositorio.cambiarEstado("exa-1", EstadoExamen.VALIDADO, "ok", usuario) } returns Result.success(Unit)
        val vm = viewModel()
        runCurrent()

        vm.cambiarEstado(EstadoExamen.VALIDADO, "ok")
        runCurrent()

        assertFalse(vm.uiState.value.procesando)
        assertEquals("Estado actualizado a Validado.", vm.uiState.value.mensaje)
        coVerify { repositorio.cambiarEstado("exa-1", EstadoExamen.VALIDADO, "ok", usuario) }
        vm.mensajeAtendido()
        assertNull(vm.uiState.value.mensaje)
    }

    @Test
    fun cambiarEstadoConFalloMuestraError() = runTest(dispatcher) {
        coEvery { repositorio.cambiarEstado("exa-1", EstadoExamen.ENTREGADO, "", usuario) } returns Result.failure(
            IllegalStateException("Transición no permitida")
        )
        val vm = viewModel()
        runCurrent()

        vm.cambiarEstado(EstadoExamen.ENTREGADO)
        runCurrent()

        assertFalse(vm.uiState.value.procesando)
        assertEquals("Transición no permitida", vm.uiState.value.error)
        vm.errorAtendido()
        assertNull(vm.uiState.value.error)
    }

    @Test
    fun actualizarHoraValidaYPersisteEnRepositorio() = runTest(dispatcher) {
        coEvery { repositorio.guardar(any(), any(), any()) } returns Result.success("exa-1")
        val vm = viewModel()
        runCurrent()

        vm.actualizarHora("23:59")
        runCurrent()

        coVerify {
            repositorio.guardar(
                match { it.id == "exa-1" && it.hora == "23:59" },
                null,
                usuario
            )
        }
        assertEquals("Hora actualizada.", vm.uiState.value.mensaje)
    }

    @Test
    fun actualizarHoraRechazaFormatoSinGuardar() = runTest(dispatcher) {
        val vm = viewModel()
        runCurrent()

        vm.actualizarHora("24:00")
        runCurrent()

        assertEquals(
            "La hora debe tener el formato HH:mm, entre 00:00 y 23:59.",
            vm.uiState.value.error
        )
        coVerify(exactly = 0) { repositorio.guardar(any(), any(), any()) }
    }

    @Test
    fun eliminarDocumentoRespetaResultado() = runTest(dispatcher) {
        coEvery { repositorio.eliminarDocumento("doc-1", usuario) } returns Result.failure(
            IllegalStateException("No puedes eliminar")
        )
        val vm = viewModel()
        runCurrent()

        vm.eliminarDocumento(documento())
        runCurrent()
        assertEquals("No puedes eliminar", vm.uiState.value.error)

        coEvery { repositorio.eliminarDocumento("doc-1", usuario) } returns Result.success(Unit)
        vm.eliminarDocumento(documento())
        runCurrent()
        assertFalse(vm.uiState.value.procesando)
        assertEquals("Documento eliminado.", vm.uiState.value.mensaje)
        assertTrue(vm.uiState.value.error == null)
    }
}
