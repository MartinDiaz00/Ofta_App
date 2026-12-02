package com.equipo7.oftaapp.network.googledrive

import com.google.gson.JsonParser
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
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
import java.io.IOException

class GoogleDriveServiceTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private lateinit var servidor: MockWebServer
    private lateinit var auth: ProveedorTokenGoogleDrive
    private lateinit var servicio: GoogleDriveService

    @Before
    fun setUp() {
        servidor = MockWebServer()
        servidor.start()
        auth = mockk()
        every { auth.configurado } returns true
        coEvery { auth.tokenValido() } returns "token-prueba"
        servicio = crearServicio()
    }

    @After
    fun tearDown() {
        servidor.shutdown()
    }

    @Test
    fun `crea jerarquia Ofta App Pacientes paciente y sube pdf`() = runTest {
        val pdf = pdf()
        servidor.enqueue(json("""{"files":[]}""")) // Ofta App
        servidor.enqueue(json("""{"id":"raiz-1","name":"Ofta App"}"""))
        servidor.enqueue(json("""{"files":[]}""")) // Pacientes
        servidor.enqueue(json("""{"id":"pacientes-1","name":"Pacientes"}"""))
        servidor.enqueue(json("""{"files":[]}""")) // Paciente por RUT
        servidor.enqueue(json("""{"id":"carpeta-1","name":"O'Connor, Ana María - 12.345.678-5"}"""))
        servidor.enqueue(json("""{"files":[]}""")) // PDF
        servidor.enqueue(inicioSubida("/sesion-subida"))
        servidor.enqueue(json("""{"id":"archivo-1","webViewLink":"https://drive.test/informe"}"""))

        val resultado = servicio.guardarExamen(
            examenId = "exa-1",
            rut = "12345678-5",
            pacienteNombre = "O'Connor, Ana María",
            pdf = pdf,
            nombreArchivo = NOMBRE_PDF
        ).getOrThrow()

        assertEquals(ModoGoogleDrive.GOOGLE_DRIVE, resultado.modo)
        assertEquals("O'Connor, Ana María - 12.345.678-5", resultado.carpeta)
        assertEquals("archivo-1", resultado.driveFileId)
        assertEquals("https://drive.test/informe", resultado.webUrl)

        val buscarRaiz = servidor.takeRequest()
        assertTrue(buscarRaiz.requestUrl?.queryParameter("q").orEmpty().contains("name = 'Ofta App'"))
        assertTrue(buscarRaiz.requestUrl?.queryParameter("q").orEmpty().contains("'root' in parents"))
        val crearRaiz = servidor.takeRequest()
        assertEquals("POST", crearRaiz.method)
        assertEquals("root", JsonParser.parseString(crearRaiz.body.readUtf8()).asJsonObject
            .getAsJsonArray("parents")[0].asString)

        val buscarPacientes = servidor.takeRequest()
        assertTrue(buscarPacientes.requestUrl?.queryParameter("q").orEmpty().contains("name = 'Pacientes'"))
        assertTrue(buscarPacientes.requestUrl?.queryParameter("q").orEmpty().contains("'raiz-1' in parents"))
        val crearPacientes = servidor.takeRequest()
        assertTrue(crearPacientes.body.readUtf8().contains("raiz-1"))

        val buscarPaciente = servidor.takeRequest()
        val consultaPaciente = buscarPaciente.requestUrl?.queryParameter("q").orEmpty()
        assertTrue(consultaPaciente.contains("appProperties has"))
        assertTrue(consultaPaciente.contains("rutNormalizado"))
        assertTrue(consultaPaciente.contains("value='12.345.678-5'"))
        assertFalse(consultaPaciente.contains("exa-1"))

        val crearPaciente = servidor.takeRequest()
        val metadataPaciente = JsonParser.parseString(crearPaciente.body.readUtf8()).asJsonObject
        assertEquals("O'Connor, Ana María - 12.345.678-5", metadataPaciente.get("name").asString)
        assertEquals(
            "12.345.678-5",
            metadataPaciente.getAsJsonObject("appProperties").get("rutNormalizado").asString
        )
        assertEquals("pacientes-1", metadataPaciente.getAsJsonArray("parents")[0].asString)

        val buscarArchivo = servidor.takeRequest()
        val consultaArchivo = buscarArchivo.requestUrl?.queryParameter("q").orEmpty()
        assertTrue(consultaArchivo.contains("examenId"))
        assertTrue(consultaArchivo.contains("value='exa-1'"))
        assertTrue(consultaArchivo.contains("name = '$NOMBRE_PDF'"))

        val iniciarSubida = servidor.takeRequest()
        assertEquals("POST", iniciarSubida.method)
        assertEquals("Bearer token-prueba", iniciarSubida.getHeader("Authorization"))
        assertEquals("resumable", iniciarSubida.requestUrl?.queryParameter("uploadType"))
        assertEquals(pdf.length().toString(), iniciarSubida.getHeader("X-Upload-Content-Length"))
        val metadataPdf = JsonParser.parseString(iniciarSubida.body.readUtf8()).asJsonObject
        assertEquals("exa-1", metadataPdf.getAsJsonObject("appProperties").get("examenId").asString)
        assertEquals("carpeta-1", metadataPdf.getAsJsonArray("parents")[0].asString)

        val subida = servidor.takeRequest()
        assertEquals("PUT", subida.method)
        assertEquals("/sesion-subida", subida.path)
        assertArrayEquals(pdf.readBytes(), subida.body.readByteArray())
    }

    @Test
    fun `reutiliza jerarquia y actualiza con patch sin duplicar`() = runTest {
        servidor.enqueue(json("""{"files":[{"id":"raiz-1","name":"Ofta App"}]}"""))
        servidor.enqueue(json("""{"files":[{"id":"pacientes-1","name":"Pacientes"}]}"""))
        servidor.enqueue(json("""{"files":[{"id":"carpeta-1","name":"O'Connor, Ana María - 12.345.678-5"}]}"""))
        servidor.enqueue(json("""{"files":[{"id":"archivo-1","name":"$NOMBRE_PDF"}]}"""))
        servidor.enqueue(inicioSubida("/sesion-actualizacion"))
        servidor.enqueue(json("""{"id":"archivo-1","name":"$NOMBRE_PDF"}"""))

        val resultado = servicio.guardarExamen(
            examenId = "exa-1",
            rut = "12.345.678-5",
            pacienteNombre = "O'Connor, Ana María",
            pdf = pdf(),
            nombreArchivo = NOMBRE_PDF,
            driveFileId = "archivo-anterior"
        ).getOrThrow()

        assertEquals("archivo-1", resultado.driveFileId)
        repeat(4) { servidor.takeRequest() }
        val actualizacion = servidor.takeRequest()
        assertEquals("PATCH", actualizacion.method)
        assertTrue(actualizacion.path.orEmpty().contains("/upload/drive/v3/files/archivo-1"))
        val metadata = actualizacion.body.readUtf8()
        assertFalse(metadata.contains("parents"))
        assertTrue(metadata.contains("examenId"))
        assertEquals("PUT", servidor.takeRequest().method)
        assertEquals(6, servidor.requestCount)
    }

    @Test
    fun `actualiza nombre de carpeta reutilizada por rut`() = runTest {
        servidor.enqueue(json("""{"files":[{"id":"raiz-1","name":"Ofta App"}]}"""))
        servidor.enqueue(json("""{"files":[{"id":"pacientes-1","name":"Pacientes"}]}"""))
        servidor.enqueue(json("""{"files":[{"id":"carpeta-1","name":"Nombre anterior"}]}"""))
        servidor.enqueue(json("""{"id":"carpeta-1","name":"Nombre actual - 12.345.678-5"}"""))
        servidor.enqueue(json("""{"files":[{"id":"archivo-1","name":"$NOMBRE_PDF"}]}"""))
        servidor.enqueue(inicioSubida("/sesion-renombrada"))
        servidor.enqueue(json("""{"id":"archivo-1"}"""))

        servicio.guardarExamen(
            examenId = "exa-1",
            rut = "12.345.678-5",
            pacienteNombre = "Nombre actual",
            pdf = pdf(),
            nombreArchivo = NOMBRE_PDF
        ).getOrThrow()

        repeat(3) { servidor.takeRequest() }
        val renombrar = servidor.takeRequest()
        assertEquals("PATCH", renombrar.method)
        assertTrue(renombrar.path.orEmpty().contains("/drive/v3/files/carpeta-1"))
        assertEquals(
            "Nombre actual - 12.345.678-5",
            JsonParser.parseString(renombrar.body.readUtf8()).asJsonObject.get("name").asString
        )
    }

    @Test
    fun `sanitiza caracteres prohibidos control y longitudes`() {
        val prohibidos = "A/B\\C:D*E?\"F<G>H|I\u0001\u001F\u007F"
        val carpeta = DriveNombres.sanitizar("  $prohibidos  ", "Paciente")
        val archivo = DriveNombres.archivoPdf("${prohibidos.repeat(20)}.pdf")
        val regexProhibidos = Regex("[\\\\/:*?\"<>|\\u0000-\\u001F\\u007F-\\u009F]")

        assertFalse(regexProhibidos.containsMatchIn(carpeta))
        assertFalse(regexProhibidos.containsMatchIn(archivo))
        assertTrue(carpeta.length <= 140)
        assertTrue(archivo.length <= 160)
        assertTrue(archivo.endsWith(".pdf"))
        assertFalse(carpeta.endsWith("."))
    }

    @Test
    fun `http 401 identifica token invalido`() = runTest {
        servidor.enqueue(json("""{"error":{"message":"Unauthorized"}}""").setResponseCode(401))

        val resultado = subidaBasica()

        assertTrue(resultado.exceptionOrNull() is TokenDriveInvalidoException)
        assertEquals(1, servidor.requestCount)
    }

    @Test
    fun `http 403 storageQuotaExceeded identifica cuota`() = runTest {
        servidor.enqueue(
            json(
                """{"error":{"errors":[{"reason":"storageQuotaExceeded"}],"message":"quota"}}"""
            ).setResponseCode(403)
        )

        val resultado = subidaBasica()

        assertTrue(resultado.exceptionOrNull() is CuotaDriveException)
        assertTrue(resultado.exceptionOrNull()?.message.orEmpty().contains("espacio"))
    }

    @Test
    fun `http 403 rateLimitExceeded es red temporal`() = runTest {
        servidor.enqueue(
            json("""{"error":{"errors":[{"reason":"rateLimitExceeded"}]}}""").setResponseCode(403)
        )

        val resultado = subidaBasica()

        assertTrue(resultado.exceptionOrNull() is RedDriveException)
    }

    @Test
    fun `http 429 y 503 son red temporal`() = runTest {
        listOf(429, 503).forEach { codigo ->
            servidor.enqueue(json("""{"error":{}}""").setResponseCode(codigo))
            val resultado = subidaBasica()
            assertTrue("HTTP $codigo", resultado.exceptionOrNull() is RedDriveException)
        }
    }

    @Test
    fun `ioexception se clasifica como red temporal sin cuenta real`() = runTest {
        val clienteFalla = OkHttpClient.Builder()
            .addInterceptor { throw IOException("Red simulada no disponible") }
            .build()
        val servicioSinRed = crearServicio(clienteFalla)

        val resultado = servicioSinRed.guardarExamen(
            examenId = "exa-1",
            rut = "12.345.678-5",
            pacienteNombre = "Paciente Prueba",
            pdf = pdf(),
            nombreArchivo = NOMBRE_PDF
        )

        assertTrue(resultado.exceptionOrNull() is RedDriveException)
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun `sin token no realiza peticiones`() = runTest {
        coEvery { auth.tokenValido() } returns null

        val resultado = subidaBasica()

        assertTrue(resultado.exceptionOrNull() is TokenDriveInvalidoException)
        assertEquals(0, servidor.requestCount)
    }

    private suspend fun subidaBasica() = servicio.guardarExamen(
        examenId = "exa-1",
        rut = "12.345.678-5",
        pacienteNombre = "Paciente Prueba",
        pdf = pdf(),
        nombreArchivo = NOMBRE_PDF
    )

    private fun crearServicio(cliente: OkHttpClient? = null): GoogleDriveService = GoogleDriveService(
        auth = auth,
        client = cliente ?: OkHttpClient(),
        apiBase = servidor.url("/drive/v3/").toString(),
        uploadBase = servidor.url("/upload/drive/v3/").toString(),
        carpetaRaizId = "root"
    )

    private fun pdf() = temporal.newFile("informe-${System.nanoTime()}.pdf").apply {
        writeBytes("%PDF-1.4\ncontenido de prueba\n%%EOF".toByteArray())
    }

    private fun inicioSubida(path: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Location", servidor.url(path).toString())

    private fun json(cuerpo: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(cuerpo)

    private companion object {
        const val NOMBRE_PDF = "Examen_2026-12-02_0930.pdf"
    }
}
