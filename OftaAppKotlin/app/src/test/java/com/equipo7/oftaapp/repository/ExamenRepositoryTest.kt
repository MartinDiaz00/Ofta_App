package com.equipo7.oftaapp.repository

import android.content.Context
import android.net.Uri
import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.dao.DocumentoDao
import com.equipo7.oftaapp.data.local.dao.ExamenDao
import com.equipo7.oftaapp.data.local.dao.ExamenListaRow
import com.equipo7.oftaapp.data.local.dao.PacienteDao
import com.equipo7.oftaapp.data.local.entity.DocumentoExamenEntity
import com.equipo7.oftaapp.data.local.entity.ExamenEntity
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.network.googledrive.DriveSyncScheduler
import com.equipo7.oftaapp.notifications.NotificationHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executor

class ExamenRepositoryTest {
    private val pacienteDao = mockk<PacienteDao>(relaxed = true)
    private val examenDao = mockk<ExamenDao>(relaxed = true)
    private val documentoDao = mockk<DocumentoDao>(relaxed = true)
    private val documentos = mockk<DocumentoRepository>(relaxed = true)
    private val contexto = mockk<Context>()
    // Sincronización externa solo vía DriveSyncScheduler (suspend fun programar(examenId: String)); no FHIR.
    private val scheduler = mockk<DriveSyncScheduler>(relaxed = true)
    private val database = mockk<AppDatabase> {
        every { transactionExecutor } returns Executor { tarea -> tarea.run() }
        every { suspendingTransactionContext } returns ThreadLocal<CoroutineContext>()
        every { beginTransaction() } answers { }
        every { setTransactionSuccessful() } answers { }
        every { endTransaction() } answers { }
        every { pacienteDao() } returns pacienteDao
        every { examenDao() } returns examenDao
        every { documentoDao() } returns documentoDao
    }
    private val repositorio = ExamenRepository(database, documentos, contexto, scheduler)

    init {
        coEvery { examenDao.obtenerDetallePorId("no-existe") } returns null
    }

    @Before
    fun setUp() {
        mockkObject(NotificationHelper)
        every {
            NotificationHelper.notificarExamenAgendado(contexto, any(), any(), any(), any(), any(), any())
        } returns false
        every { NotificationHelper.mostrar(contexto, any(), any()) } returns false
        coEvery { scheduler.programar(any()) } returns Unit
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    private fun fila(id: String = "exa-1", pacienteId: String = "pac-1") = ExamenListaRow(
        id = id,
        pacienteId = pacienteId,
        pacienteRut = "12.345.678-5",
        pacienteNombre = "Camila Rojas",
        pacienteFechaNacimiento = "1995-03-12",
        tipoExamen = "Fondo de ojo",
        fecha = "2025-12-10",
        hora = "10:30",
        sucursal = "Puerto Montt",
        profesional = "Dra. Paz",
        ojoEvaluado = "Ambos",
        estado = "PENDIENTE",
        observaciones = "Sin hallazgos.",
        creadoPorId = "usr-1",
        createdAt = 100L,
        updatedAt = 200L,
        conclusion = "",
        agudezaVisualDerecha = "",
        agudezaVisualIzquierda = "",
        presionIntraocularDerecha = "",
        presionIntraocularIzquierda = "",
        refraccionEsferica = "",
        longitudAxial = "",
        sincronizacion = "PENDIENTE",
        detalleSincronizacion = "",
        driveFileId = null,
        documentoId = null,
        documentoNombre = null,
        documentoRuta = null,
        documentoMime = null,
        documentoTamano = null
    )

    private fun prepararGuardado(estadoAnterior: EstadoExamen = EstadoExamen.PENDIENTE) {
        coEvery { pacienteDao.obtenerPorId("pac-1") } returns TestDatos.pacienteEntity()
        coEvery { examenDao.obtenerPorId(any()) } returns TestDatos.examenEntity(estado = estadoAnterior)
        coEvery { documentoDao.contarPorExamen(any()) } returns 0
        coEvery { scheduler.programar(any()) } returns Unit
    }

    @Test
    fun observarTodosRespetaElRolDelUsuario() = runTest {
        every { examenDao.observarTodos() } returns flowOf(listOf(fila()))
        every { examenDao.observarPorPaciente("pac-1") } returns flowOf(listOf(fila()))
        val medico = TestDatos.usuario(Rol.OFTALMOLOGO)

        assertEquals(1, repositorio.observarTodos(medico).first().size)
        coVerify(exactly = 0) { examenDao.observarPorPaciente(any()) }

        val paciente = TestDatos.usuario(Rol.PACIENTE, "pac-1")
        assertEquals("exa-1", repositorio.observarTodos(paciente).first().first().id)

        val sinVinculacion = TestDatos.usuario(Rol.PACIENTE)
        assertTrue(repositorio.observarTodos(sinVinculacion).first().isEmpty())
    }

    @Test
    fun observarPorIdNoMuestraExamenesDeOtroPaciente() = runTest {
        every { examenDao.observarPorId("exa-1") } returns flowOf(fila(pacienteId = "pac-otro"))

        assertNull(repositorio.observarPorId("exa-1", TestDatos.usuario(Rol.PACIENTE, "pac-1")).first())
        assertEquals(
            "exa-1",
            repositorio.observarPorId("exa-1", TestDatos.usuario(Rol.OFTALMOLOGO)).first()?.id
        )
    }

    @Test
    fun consultasDeDocumentosYDetalleMapeanADominio() = runTest {
        val doc = DocumentoExamenEntity(
            id = "doc-1",
            examenId = "exa-1",
            nombreOriginal = "informe.pdf",
            rutaInterna = "documentos/informe.pdf",
            mimeType = "application/pdf",
            tamanoBytes = 10L
        )
        every { documentoDao.observarPorExamen("exa-1") } returns flowOf(listOf(doc))
        coEvery { documentoDao.listarPorExamen("exa-1") } returns listOf(doc)
        coEvery { documentoDao.contarPorExamen("exa-1") } returns 1
        coEvery { examenDao.obtenerDetallePorId("exa-1") } returns fila()
        coEvery { examenDao.obtenerDetallePorId("no-existe") } returns null

        assertEquals("doc-1", repositorio.observarDocumentos("exa-1").first().first().id)
        assertEquals(1, repositorio.obtenerDocumentos("exa-1").size)
        assertEquals(1, repositorio.contarDocumentos("exa-1"))
        assertEquals("exa-1", repositorio.obtenerPorId("exa-1")?.id)
    }

    @Test
    fun guardarRechazaDatosInvalidosAntesDeInsertar() = runTest {
        coEvery { pacienteDao.obtenerPorId("pac-1") } returns TestDatos.pacienteEntity()
        coEvery { pacienteDao.obtenerPorId("pac-inexistente") } returns null
        val casos = listOf(
            TestDatos.entrada(pacienteId = "pac-inexistente") to "paciente válido",
            TestDatos.entrada(fecha = "fecha mala") to "fecha",
            TestDatos.entrada().copy(hora = "25:00") to "HH:mm",
            TestDatos.entrada().copy(tipoExamen = " ") to "tipo de examen",
            TestDatos.entrada().copy(sucursal = " ") to "sucursal",
            TestDatos.entrada().copy(profesional = " ") to "profesional",
            TestDatos.entrada().copy(ojoEvaluado = " ") to "ojo evaluado",
            TestDatos.entrada(observaciones = "x".repeat(501)) to "500 caracteres"
        )
        casos.forEach { (entrada, texto) ->
            val resultado = repositorio.guardar(entrada, null, TestDatos.usuario(Rol.TENS))
            val mensaje = resultado.exceptionOrNull()?.message.orEmpty()
            assertTrue("Caso $texto debería fallar: $mensaje", resultado.isFailure)
            assertTrue("Caso $texto -> $mensaje", mensaje.contains(texto, ignoreCase = true))
        }
        coVerify(exactly = 0) { examenDao.insertar(any()) }
    }

    @Test
    fun guardarPermiteFechaFuturaYRechazaAnteriorAlNacimiento() = runTest {
        coEvery { pacienteDao.obtenerPorId("pac-1") } returns TestDatos.pacienteEntity()
        coEvery { documentoDao.contarPorExamen(any()) } returns 0

        // Agendar días futuros está permitido (no solo hoy/ayer).
        val futura = repositorio.guardar(TestDatos.entrada(fecha = "01/12/2999"), null, TestDatos.usuario(Rol.TENS))
        assertTrue(futura.isSuccess)

        // No puede ser anterior al nacimiento.
        val antesDeNacer = repositorio.guardar(TestDatos.entrada(fecha = "01/01/1900"), null, TestDatos.usuario(Rol.TENS))
        assertTrue(antesDeNacer.isFailure)
        assertTrue(antesDeNacer.exceptionOrNull()?.message.orEmpty().contains("nacimiento", ignoreCase = true))

        coVerify(exactly = 0) { examenDao.insertar(match { it.fecha == "1900-01-01" }) }
    }

    @Test
    fun guardarRechazaResultadosClinicosFueraDeRango() = runTest {
        coEvery { pacienteDao.obtenerPorId("pac-1") } returns TestDatos.pacienteEntity()
        coEvery { documentoDao.contarPorExamen(any()) } returns 0
        val invalidos = listOf(
            TestDatos.entrada().copy(agudezaVisualDerecha = "2,01"),
            TestDatos.entrada().copy(agudezaVisualIzquierda = "abc"),
            TestDatos.entrada().copy(presionIntraocularDerecha = "4,9"),
            TestDatos.entrada().copy(presionIntraocularIzquierda = "60,1"),
            TestDatos.entrada().copy(refraccionEsferica = "-30,01"),
            TestDatos.entrada().copy(longitudAxial = "40,1")
        )

        invalidos.forEach { entrada ->
            assertTrue(repositorio.guardar(entrada, null, TestDatos.usuario(Rol.TENS)).isFailure)
        }
        coVerify(exactly = 0) { examenDao.insertar(any()) }
    }

    @Test
    fun guardarNormalizaResultadosClinicosConComa() = runTest {
        prepararGuardado()
        var insertado: ExamenEntity? = null
        coEvery { examenDao.insertar(any()) } answers {
            insertado = firstArg()
            Unit
        }

        val resultado = repositorio.guardar(
            TestDatos.entrada().copy(
                agudezaVisualDerecha = "1,00",
                agudezaVisualIzquierda = "0,90",
                presionIntraocularDerecha = "15,5",
                presionIntraocularIzquierda = "14,0",
                refraccionEsferica = "-0,50",
                longitudAxial = "23,50"
            ),
            null,
            TestDatos.usuario(Rol.TENS)
        )

        assertTrue(resultado.isSuccess)
        assertEquals("1.00", insertado?.agudezaVisualDerecha)
        assertEquals("0.90", insertado?.agudezaVisualIzquierda)
        assertEquals("15.5", insertado?.presionIntraocularDerecha)
        assertEquals("14.0", insertado?.presionIntraocularIzquierda)
        assertEquals("-0.50", insertado?.refraccionEsferica)
        assertEquals("23.50", insertado?.longitudAxial)
    }

    @Test
    fun guardarValidaPermisosPorRolYTransiciones() = runTest {
        prepararGuardado()
        coEvery { pacienteDao.obtenerPorId("inexistente") } returns null

        val oftalmologoNuevo = repositorio.guardar(TestDatos.entrada(), null, TestDatos.usuario(Rol.OFTALMOLOGO))
        assertTrue(oftalmologoNuevo.isFailure)
        assertTrue(oftalmologoNuevo.exceptionOrNull()?.message?.contains("registrar") == true)

        val sinPaciente = repositorio.guardar(TestDatos.entrada(pacienteId = "inexistente"), null, TestDatos.usuario(Rol.TENS))
        assertTrue(sinPaciente.isFailure)

        val editado = TestDatos.entrada(id = "exa-1")
        prepararGuardado(EstadoExamen.VALIDADO)
        val tensNoEdita = repositorio.guardar(editado, null, TestDatos.usuario(Rol.TENS))
        assertTrue(tensNoEdita.isFailure)
        assertTrue(tensNoEdita.exceptionOrNull()?.message?.contains("editar") == true)

        prepararGuardado(EstadoExamen.ENTREGADO)
        val transicionInvalida = repositorio.guardar(
            editado.copy(estado = EstadoExamen.VALIDADO),
            null,
            TestDatos.usuario(Rol.ADMINISTRADOR)
        )
        assertTrue(transicionInvalida.isFailure)
        assertTrue(transicionInvalida.exceptionOrNull()?.message?.contains("entregado") == true)
    }

    @Test
    fun guardarExigeDocumentoParaValidarYPropagaFalloDeCopia() = runTest {
        prepararGuardado()
        val ofta = TestDatos.usuario(Rol.OFTALMOLOGO)

        val sinDocumento = repositorio.guardar(
            TestDatos.entrada(id = "exa-1", estado = EstadoExamen.VALIDADO),
            null,
            ofta
        )
        val mensajeSinDocumento = sinDocumento.exceptionOrNull()?.message.orEmpty()
        assertTrue("Sin documento -> $mensajeSinDocumento", sinDocumento.isFailure)
        assertTrue("Sin documento -> $mensajeSinDocumento", mensajeSinDocumento.contains("adjuntar un documento"))

        val seleccionado = DocumentoSeleccionado(
            uri = mockk<Uri>(),
            nombre = "informe.pdf",
            mimeType = "application/pdf",
            tamanoBytes = 10L
        )
        coEvery { documentos.copiarDocumento(seleccionado) } returns Result.failure(IllegalArgumentException("archivo ilegible"))

        val falloCopia = repositorio.guardar(
            TestDatos.entrada(id = "exa-1", estado = EstadoExamen.VALIDADO),
            seleccionado,
            ofta
        )
        assertTrue(falloCopia.isFailure)
        assertTrue(falloCopia.exceptionOrNull()?.message?.contains("archivo ilegible") == true)
        coVerify(exactly = 0) { examenDao.insertar(any()) }
    }

    @Test
    fun guardarExamenNuevoInsertaLocalmenteYProgramaSincronizacionDrive() = runTest {
        prepararGuardado()
        coEvery { examenDao.obtenerPorId(any()) } returns null
        val insertados = mutableListOf<ExamenEntity>()
        coEvery { examenDao.insertar(any()) } answers { insertados.add(firstArg()) }

        val id = repositorio.guardar(TestDatos.entrada(), null, TestDatos.usuario(Rol.TENS)).getOrThrow()

        assertTrue(id.startsWith("exa-"))
        val guardado = insertados.last()
        assertEquals("2025-12-10", guardado.fecha)
        assertEquals("10:30", guardado.hora)
        assertEquals("PENDIENTE", guardado.estado)
        assertEquals("pac-1", guardado.pacienteId)
        // Sin FHIR ni transmisión externa: solo se programa sincronización con Google Drive.
        coVerify { scheduler.programar(id) }
        verify { NotificationHelper.notificarExamenAgendado(contexto, any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun falloDeSincronizacionDriveNoRevierteGuardadoLocal() = runTest {
        prepararGuardado()
        coEvery { examenDao.obtenerPorId(any()) } returns null
        coEvery { scheduler.programar(any()) } throws IllegalStateException("sin red")

        val id = repositorio.guardar(TestDatos.entrada(), null, TestDatos.usuario(Rol.TENS)).getOrThrow()

        assertEquals(true, id.startsWith("exa-"))
        coVerify { examenDao.insertar(any()) }
        // Un fallo del scheduler no deshace el guardado local ni propaga transmisión externa.
        coVerify { scheduler.programar(id) }
    }

    @Test
    fun actualizarExamenConservaAuditoriaYGestionaDocumento() = runTest {
        prepararGuardado()
        val copia = DocumentoCopiado("informe.pdf", "documentos/informe.pdf", "application/pdf", 10L)
        val seleccionado = DocumentoSeleccionado(mockk<Uri>(), "informe.pdf", "application/pdf", 10L)
        coEvery { documentos.copiarDocumento(seleccionado) } returns Result.success(copia)
        coEvery { documentoDao.contarPorExamen(any()) } returns 0
        val actualizados = mutableListOf<ExamenEntity>()
        coEvery { examenDao.actualizar(any()) } answers { actualizados.add(firstArg()) }

        val id = repositorio.guardar(
            TestDatos.entrada(id = "exa-1"),
            seleccionado,
            TestDatos.usuario(Rol.TENS)
        ).getOrThrow()

        assertEquals("exa-1", id)
        val actualizado = actualizados.last()
        assertEquals("usr-1", actualizado.creadoPorId)
        assertEquals(100L, actualizado.createdAt)
        coVerify { documentoDao.insertar(any()) }
    }

    @Test
    fun cambiarEstadoValidaRolDocumentoYTransicion() = runTest {
        coEvery { examenDao.obtenerPorId("exa-1") } returns TestDatos.examenEntity()
        coEvery { documentoDao.contarPorExamen("exa-1") } returns 1

        val tens = repositorio.cambiarEstado("exa-1", EstadoExamen.VALIDADO, "ok", TestDatos.usuario(Rol.TENS))
        assertTrue(tens.isFailure)

        val ofta = TestDatos.usuario(Rol.OFTALMOLOGO)
        val invalida = repositorio.cambiarEstado("exa-1", EstadoExamen.ENTREGADO, "", ofta)
        assertTrue(invalida.isFailure)

        val sinDocumento = TestDatos.examenEntity().copy(estado = EstadoExamen.VALIDADO.name)
        coEvery { examenDao.obtenerPorId("exa-1") } returns sinDocumento
        coEvery { documentoDao.contarPorExamen("exa-1") } returns 0
        val reqDocumento = repositorio.cambiarEstado("exa-1", EstadoExamen.ENTREGADO, "", ofta)
        assertTrue(reqDocumento.isFailure)

        coEvery { examenDao.obtenerPorId("exa-1") } returns TestDatos.examenEntity()
        coEvery { documentoDao.contarPorExamen("exa-1") } returns 1
        val ok = repositorio.cambiarEstado("exa-1", EstadoExamen.VALIDADO, "  revisado  ", ofta)
        assertTrue(ok.isSuccess)
        coVerify {
            examenDao.actualizarEstado(
                id = "exa-1",
                estado = "VALIDADO",
                observaciones = "revisado",
                updatedAt = any()
            )
        }
        // Tras cambiar estado se reprograma la sincronización con Drive (no FHIR).
        coVerify { scheduler.programar("exa-1") }
    }

    @Test
    fun sincronizarPendientesYObtenerExamenInexistente() = runTest {
        every { examenDao.observarTodos() } returns flowOf(listOf(fila()))

        assertEquals(1, repositorio.sincronizarPendentes().getOrThrow())
        coVerify { scheduler.programar("exa-1") }

        // Sin scheduler Drive no hay transmisión externa; el pendiente local sigue contándose.
        val sinScheduler = ExamenRepository(database, documentos, contexto, null)
        assertEquals(1, sinScheduler.sincronizarPendentes().getOrThrow())
        assertNull(repositorio.obtenerPorId("no-existe"))
    }

    @Test
    fun eliminarDocumentoExigePermisoYRechazaExamenEntregado() = runTest {
        val entidad = DocumentoExamenEntity(
            id = "doc-1",
            examenId = "exa-1",
            nombreOriginal = "informe.pdf",
            rutaInterna = "documentos/informe.pdf",
            mimeType = "application/pdf",
            tamanoBytes = 10L
        )
        coEvery { documentoDao.obtenerPorId("doc-1") } returns entidad
        coEvery { documentoDao.obtenerPorId("inexistente") } returns null
        coEvery { examenDao.obtenerPorId("exa-1") } returns TestDatos.examenEntity()

        val sinPermiso = repositorio.eliminarDocumento("doc-1", TestDatos.usuario(Rol.OFTALMOLOGO))
        assertTrue(sinPermiso.isFailure)
        assertTrue(sinPermiso.exceptionOrNull()?.message?.contains("TENS o administrador") == true)

        val noExiste = repositorio.eliminarDocumento("inexistente", TestDatos.usuario(Rol.TENS))
        assertTrue(noExiste.isFailure)

        coEvery { examenDao.obtenerPorId("exa-1") } returns TestDatos.examenEntity(estado = EstadoExamen.ENTREGADO)
        val entregado = repositorio.eliminarDocumento("doc-1", TestDatos.usuario(Rol.TENS))
        assertTrue(entregado.isFailure)
        assertTrue(entregado.exceptionOrNull()?.message?.contains("entregado") == true)

        coEvery { examenDao.obtenerPorId("exa-1") } returns TestDatos.examenEntity()
        val ok = repositorio.eliminarDocumento("doc-1", TestDatos.usuario(Rol.TENS))
        assertTrue(ok.isSuccess)
        coVerify { documentoDao.eliminar("doc-1") }
        coVerify { documentos.eliminarArchivo("documentos/informe.pdf") }
    }
}
