package com.equipo7.oftaapp.network.googledrive

import com.google.gson.JsonParser
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GoogleDriveServiceTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private lateinit var servidor: MockWebServer
    private lateinit var auth: GoogleDriveAuth
    private lateinit var servicio: GoogleDriveService

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        auth = mockk()
        coEvery { auth.tokenValido() } returns "token-prueba"
        servicio = GoogleDriveService(
            auth = auth,
            apiBase = servidor.url("/drive/v3/").toString(),
            uploadBase = servidor.url("/upload/drive/v3/").toString(),
            carpetaRaizId = "carpeta-principal"
        )
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    @Test
    fun `crea carpeta del paciente y sube el pdf dentro`() = runTest {
        val pdf = pdf()
        servidor.enqueue(json("""{"files":[]}"""))
        servidor.enqueue(json("""{"id":"carpeta-1","name":"Ana O'Connor"}"""))
        servidor.enqueue(json("""{"files":[]}"""))
        servidor.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Location", servidor.url("/sesion-subida").toString())
        )
        servidor.enqueue(json("""{"id":"archivo-1","webViewLink":"https://drive.test/informe"}"""))

        val resultado = servicio.guardarExamen(
            pacienteId = "pac-1",
            pacienteNombre = "Ana O'Connor",
            pdf = pdf,
            nombreArchivo = "informe_exa-1.pdf"
        ).getOrThrow()

        assertEquals(ModoGoogleDrive.GOOGLE_DRIVE, resultado.modo)
        assertEquals("Ana O'Connor", resultado.carpeta)
        assertEquals("https://drive.test/informe", resultado.webUrl)

        val buscarCarpeta = servidor.takeRequest()
        assertEquals("GET", buscarCarpeta.method)
        assertTrue(buscarCarpeta.requestUrl?.queryParameter("q").orEmpty().contains("appProperties has"))
        assertTrue(buscarCarpeta.requestUrl?.queryParameter("q").orEmpty().contains("value='pac-1'"))
        assertTrue(
            buscarCarpeta.requestUrl?.queryParameter("q").orEmpty()
                .contains("'carpeta-principal' in parents")
        )

        val crearCarpeta = servidor.takeRequest()
        assertEquals("POST", crearCarpeta.method)
        val metadataCarpeta = crearCarpeta.body.readUtf8()
        assertEquals(
            "Ana O'Connor",
            JsonParser.parseString(metadataCarpeta).asJsonObject.get("name").asString
        )
        assertTrue(metadataCarpeta.contains("application/vnd.google-apps.folder"))
        assertTrue(metadataCarpeta.contains("carpeta-principal"))
        assertTrue(metadataCarpeta.contains("pacienteId"))

        val buscarArchivo = servidor.takeRequest()
        assertTrue(buscarArchivo.requestUrl?.queryParameter("q").orEmpty().contains("'carpeta-1' in parents"))

        val iniciarSubida = servidor.takeRequest()
        assertEquals("POST", iniciarSubida.method)
        assertEquals("resumable", iniciarSubida.requestUrl?.queryParameter("uploadType"))
        assertEquals(pdf.length().toString(), iniciarSubida.getHeader("X-Upload-Content-Length"))
        assertTrue(iniciarSubida.body.readUtf8().contains("carpeta-1"))

        val subida = servidor.takeRequest()
        assertEquals("PUT", subida.method)
        assertEquals("/sesion-subida", subida.path)
        assertArrayEquals(pdf.readBytes(), subida.body.readByteArray())
    }

    @Test
    fun `reutiliza carpeta y actualiza pdf sin crear duplicados`() = runTest {
        servidor.enqueue(json("""{"files":[{"id":"carpeta-1","name":"Camila"}]}"""))
        servidor.enqueue(json("""{"files":[{"id":"archivo-1","name":"informe_exa-1.pdf"}]}"""))
        servidor.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Location", servidor.url("/sesion-actualizacion").toString())
        )
        servidor.enqueue(json("""{"id":"archivo-1","name":"informe_exa-1.pdf"}"""))

        servicio.guardarExamen(
            pacienteId = "pac-1",
            pacienteNombre = "Camila",
            pdf = pdf(),
            nombreArchivo = "informe_exa-1.pdf"
        ).getOrThrow()

        servidor.takeRequest() // Busca la carpeta existente.
        servidor.takeRequest() // Busca el PDF existente.
        val actualizacion = servidor.takeRequest()
        assertEquals("PATCH", actualizacion.method)
        assertTrue(actualizacion.path.orEmpty().contains("/files/archivo-1"))
        assertFalse(actualizacion.body.readUtf8().contains("parents"))
        assertEquals("PUT", servidor.takeRequest().method)
        assertEquals(4, servidor.requestCount)
    }

    @Test
    fun `actualiza el nombre de una carpeta reutilizada`() = runTest {
        servidor.enqueue(json("""{"files":[{"id":"carpeta-1","name":"Nombre anterior"}]}"""))
        servidor.enqueue(json("""{"id":"carpeta-1","name":"Nombre actual"}"""))
        servidor.enqueue(json("""{"files":[{"id":"archivo-1","name":"informe_exa-1.pdf"}]}"""))
        servidor.enqueue(
            MockResponse().setResponseCode(200)
                .setHeader("Location", servidor.url("/sesion-renombrada").toString())
        )
        servidor.enqueue(json("""{"id":"archivo-1"}"""))

        servicio.guardarExamen(
            pacienteId = "pac-1",
            pacienteNombre = "Nombre actual",
            pdf = pdf(),
            nombreArchivo = "informe_exa-1.pdf"
        ).getOrThrow()

        servidor.takeRequest()
        val renombrar = servidor.takeRequest()
        assertEquals("PATCH", renombrar.method)
        assertTrue(renombrar.path.orEmpty().contains("/drive/v3/files/carpeta-1"))
        assertEquals(
            "Nombre actual",
            JsonParser.parseString(renombrar.body.readUtf8()).asJsonObject.get("name").asString
        )
    }

    @Test
    fun `un 401 identifica el token como invalido`() = runTest {
        servidor.enqueue(json("""{"error":{"message":"Unauthorized"}}""").setResponseCode(401))

        val resultado = servicio.guardarExamen(
            pacienteId = "pac-1",
            pacienteNombre = "Camila",
            pdf = pdf(),
            nombreArchivo = "informe_exa-1.pdf"
        )

        assertTrue(resultado.exceptionOrNull() is TokenDriveInvalidoException)
    }

    @Test
    fun `informa error de drive sin fingir una subida exitosa`() = runTest {
        servidor.enqueue(json("""{"error":{"message":"Permiso denegado"}}""").setResponseCode(403))

        val resultado = servicio.guardarExamen(
            pacienteId = "pac-1",
            pacienteNombre = "Camila",
            pdf = pdf(),
            nombreArchivo = "informe_exa-1.pdf"
        )

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message.orEmpty().contains("Permiso denegado"))
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun `sin token no realiza peticiones a drive`() = runTest {
        coEvery { auth.tokenValido() } returns null

        val resultado = servicio.guardarExamen(
            pacienteId = "pac-1",
            pacienteNombre = "Camila",
            pdf = pdf(),
            nombreArchivo = "informe_exa-1.pdf"
        )

        assertTrue(resultado.isFailure)
        assertTrue(resultado.exceptionOrNull()?.message.orEmpty().contains("Conecta"))
        assertEquals(0, servidor.requestCount)
    }

    private fun pdf() = temporal.newFile("informe.pdf").apply {
        writeBytes("%PDF-1.4\ncontenido de prueba\n%%EOF".toByteArray())
    }

    private fun json(cuerpo: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(cuerpo)
}
