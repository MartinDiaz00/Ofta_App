package com.equipo7.oftaapp.repository

import android.content.Context
import android.content.SharedPreferences
import android.content.res.AssetManager
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import android.content.ContentResolver
import com.equipo7.oftaapp.TestDatos
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.util.Archivos
import com.equipo7.oftaapp.util.PdfReport
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.nio.file.Path

class DocumentoRepositoryTest {
    private lateinit var temporal: Path
    private val uri = mockk<Uri>()
    private val cursor = mockk<Cursor>(relaxed = true)
    private val resolver = mockk<ContentResolver>(relaxed = true)
    private val contexto = mockk<Context>()

    @Before
    fun setUp() {
        temporal = Files.createTempDirectory("ofta-documentos")
        mockkObject(Archivos)
        mockkObject(PdfReport)
        every { contexto.filesDir } returns temporal.toFile()
        every { contexto.contentResolver } returns resolver
        every { resolver.query(any(), any(), any(), any(), any()) } returns cursor
        every { cursor.moveToFirst() } returns true
        every { cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME) } returns 0
        every { cursor.getColumnIndex(OpenableColumns.SIZE) } returns 1
        every { cursor.getString(0) } returns "/tmp/informe.pdf"
        every { cursor.isNull(1) } returns false
        every { cursor.getLong(1) } returns 10L
        every { resolver.getType(uri) } returns "application/pdf"
    }

    @After
    fun tearDown() {
        unmockkAll()
        temporal.toFile().deleteRecursively()
    }

    private fun repositorio() = DocumentoRepository(contexto)

    @Test
    fun prepararDocumentoLeeNombreMimeYTamano() = runTest {
        val seleccionado = repositorio().prepararDocumento(uri).getOrThrow()

        assertEquals("informe.pdf", seleccionado.nombre)
        assertEquals("application/pdf", seleccionado.mimeType)
        assertEquals(10L, seleccionado.tamanoBytes)
        assertTrue(seleccionado.esPdf)
    }

    @Test
    fun prepararDocumentoRechazaArchivosDemasiadoGrandes() = runTest {
        every { cursor.getLong(1) } returns Archivos.LIMITE_BYTES + 1

        val resultado = repositorio().prepararDocumento(uri)

        assertTrue(resultado.isFailure)
        assertEquals("El documento supera el límite de 10 MB.", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun copiarDocumentoEscribeEnElDirectorioInterno() = runTest {
        every { resolver.openInputStream(uri) } returns ByteArrayInputStream("contenido".toByteArray())
        val seleccionado = DocumentoSeleccionado(uri, "informe.pdf", "application/pdf", 9L)

        val copiado = repositorio().copiarDocumento(seleccionado).getOrThrow()

        assertTrue(copiado.rutaInterna.startsWith("documentos/doc_"))
        assertTrue(copiado.rutaInterna.endsWith(".pdf"))
        assertTrue(temporal.resolve(copiado.rutaInterna).toFile().exists())
        assertEquals("informe.pdf", copiado.nombreOriginal)
        assertEquals(9L, copiado.tamanoBytes)
    }

    @Test
    fun copiarDocumentoRechazaEntradasVaciasONoLegibles() = runTest {
        val seleccionado = DocumentoSeleccionado(uri, "informe.pdf", "application/pdf", 10L)
        every { resolver.openInputStream(uri) } returns ByteArrayInputStream(ByteArray(0))
        val vacio = repositorio().copiarDocumento(seleccionado)
        assertTrue(vacio.isFailure)
        assertEquals("El documento seleccionado está vacío.", vacio.exceptionOrNull()?.message)

        every { resolver.openInputStream(uri) } returns null
        val ilegible = repositorio().copiarDocumento(seleccionado)
        assertTrue(ilegible.isFailure)
        assertEquals("No se pudo leer el documento seleccionado.", ilegible.exceptionOrNull()?.message)
    }

    @Test
    fun generarInformeDelegEnPdfReport() = runTest {
        val archivo = temporal.resolve("informe.pdf").toFile()
        every { PdfReport.generarExamen(contexto, any(), any()) } returns archivo

        val ruta = repositorio().generarInforme(TestDatos.examen()).getOrThrow()

        assertEquals("reportes/informe.pdf", ruta)
        verify { PdfReport.generarExamen(contexto, any(), any()) }
    }

    @Test
    fun generarInformePasaLaFotoAutomaticaAlPdf() = runTest {
        val archivo = temporal.resolve("informe.pdf").toFile()
        val foto = DocumentoAdjunto(
            id = "doc-foto",
            examenId = "exa-1",
            nombreOriginal = "fondo_ojo_18.jpg",
            rutaInterna = "documentos/foto_auto.jpg",
            mimeType = "image/jpeg",
            tamanoBytes = 49000L,
            createdAt = 100L
        )
        every { PdfReport.generarExamen(contexto, any(), foto) } returns archivo

        val ruta = repositorio().generarInforme(TestDatos.examen(), foto).getOrThrow()

        assertEquals("reportes/informe.pdf", ruta)
        verify { PdfReport.generarExamen(contexto, any(), foto) }
    }

    @Test
    fun abrirCompartirYEliminarDelegEnArchivos() {
        every { Archivos.abrir(contexto, "documentos/a.pdf", "application/pdf") } returns Result.success(Unit)
        every {
            Archivos.compartir(contexto, "documentos/a.pdf", "application/pdf", "a.pdf")
        } returns Result.success(Unit)
        every { Archivos.eliminar(contexto, "documentos/a.pdf") } returns true

        val repositorio = repositorio()
        assertTrue(repositorio.abrir("documentos/a.pdf", "application/pdf").isSuccess)
        assertTrue(repositorio.compartir("documentos/a.pdf", "application/pdf", "a.pdf").isSuccess)
        assertTrue(repositorio.eliminarArchivo("documentos/a.pdf"))
        assertFalse(repositorio.eliminarArchivo("documentos/otro.pdf"))
    }

    @Test
    fun copiarFotoExamenAutomaticaNoRepiteHastaAgotarLaCarpeta() = runTest {
        val nombres = listOf("fondo_01.jpg", "fondo_02.jpg", "fondo_03.jpg")
        val assets = mockk<AssetManager>(relaxed = true)
        val preferencias = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        val estado = mutableMapOf<String, Any?>()
        every { contexto.assets } returns assets
        every { assets.list("fotos_examenes") } returns nombres.toTypedArray()
        every { assets.open(any()) } answers { ByteArrayInputStream("jpg".toByteArray()) }
        every { contexto.getSharedPreferences("fotos_examenes_estado", Context.MODE_PRIVATE) } returns preferencias
        every { preferencias.getString("cola", "") } answers { estado["cola"] as? String ?: "" }
        every { preferencias.getInt("posicion", 0) } answers { estado["posicion"] as? Int ?: 0 }
        every { preferencias.edit() } returns editor
        every { editor.putString("cola", any()) } answers {
            estado["cola"] = secondArg()
            editor
        }
        every { editor.putInt("posicion", any()) } answers {
            estado["posicion"] = secondArg()
            editor
        }
        every { editor.commit() } returns true

        val elegidas = (1..7).map {
            repositorio().copiarFotoExamenAutomatica().getOrThrow().nombreOriginal
        }

        val primeraTanda = elegidas.take(3)
        assertEquals(3, primeraTanda.distinct().size)
        assertEquals(primeraTanda.toSet(), elegidas.drop(3).take(3).toSet())
        assertTrue(primeraTanda.contains(elegidas.last()))
    }

    @Test
    fun copiarFotoExamenAutomaticaFallaSiNoHayJpg() = runTest {
        val assets = mockk<AssetManager>(relaxed = true)
        every { contexto.assets } returns assets
        every { assets.list("fotos_examenes") } returns arrayOf("notas.txt")

        val resultado = repositorio().copiarFotoExamenAutomatica()

        assertTrue(resultado.isFailure)
        assertEquals("No hay fotos de examen disponibles.", resultado.exceptionOrNull()?.message)
    }
}
