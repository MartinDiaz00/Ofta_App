package com.equipo7.oftaapp

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.util.CentroInforme
import com.equipo7.oftaapp.util.MedidorTextoAndroid
import com.equipo7.oftaapp.util.PdfReport
import com.equipo7.oftaapp.util.contenidoDesdeExamen
import com.equipo7.oftaapp.util.paginarContenido
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/**
 * Prueba instrumentada (requiere dispositivo/emulador Android).
 * Genera un PDF real con [android.graphics.pdf.PdfDocument], verifica existencia,
 * que no está vacío y que [PdfRenderer.pageCount] == número de páginas del layout.
 *
 * No se ejecuta en pruebas unitarias JVM; las pruebas unitarias puras están en
 * app/src/test y no requieren dispositivo.
 *
 * Genera el PDF de ejemplo en:
 *   <salida>/build/outputs/ofta-pdf-example/Informe_ejemplo_ofta.pdf
 *
 * Directorio de salida (primero que aplique):
 *   - env OFTA_PDF_OUTPUT_DIR
 *   - arg instrumental -e oftaPdfOutputDir <dir>
 *   - externalFilesDir de la app
 * La ruta efectiva se imprime en la salida de la prueba. Una copia se deja en
 * filesDir/ofta-pdf-example/Informe_ejemplo_ofta.pdf. En un emulador se puede
 * extraer con: adb pull <ruta> app/build/outputs/ofta-pdf-example/
 */
@RunWith(AndroidJUnit4::class)
class PdfReportInstrumentedTest {

    private val fechaEmision: LocalDate = LocalDate.of(2024, 6, 15)

    @Test
    fun generaPdfAndroidVerificaExistenciaTamanoYPageCount() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val examen = examenEjemplo()
        val paciente = pacienteEjemplo()
        val centro = CentroInforme(nombre = "Centro Oftalmológico Demo")

        // número de páginas esperado: mismo motor puro + medidor Android + mismas opciones
        val contenido = contenidoDesdeExamen(examen, paciente, centro, fechaEmision)
        val paginasEsperadas = paginarContenido(
            contenido,
            MedidorTextoAndroid(),
            PdfReport.OPCIONES_LAYOUT_DEFECTO
        ).size

        // genera PDF real
        val generado = PdfReport.generarExamen(
            context = contexto,
            examen = examen,
            foto = null, // no se embeben adjuntos clínicos
            paciente = paciente,
            centro = centro,
            fechaEmision = fechaEmision
        )

        assertTrue("el PDF generado debe existir", generado.exists())
        assertTrue("el PDF no debe estar vacío", generado.length() > 0)

        val pageCount = contarPaginas(generado)
        assertEquals("PdfRenderer.pageCount == páginas del layout", paginasEsperadas, pageCount)
        assertTrue(pageCount >= 1)

        // pie real en cada página no se puede extraer del PDF; se verifica el layout puro.
        // aquí solo se valida que el archivo es un PDF legible por PdfRenderer.

        // ---- PDF de ejemplo bajo build/outputs/ofta-pdf-example/Informe_ejemplo_ofta.pdf ----
        val salidaDir = directorioEjemplo(contexto).apply { mkdirs() }
        val destino = File(salidaDir, "Informe_ejemplo_ofta.pdf")
        generado.inputStream().use { entrada ->
            destino.outputStream().use { salida -> entrada.copyTo(salida) }
        }

        // copia también en filesDir (siempre escribible) 
        val copiaSandbox = File(contexto.filesDir, "ofta-pdf-example").apply { mkdirs() }
        destino.inputStream().use { entrada ->
            File(copiaSandbox, "Informe_ejemplo_ofta.pdf").outputStream().use { salida -> entrada.copyTo(salida) }
        }

        // best-effort: tambien intentar dejarlo en build/outputs/ofta-pdf-example del host
        runCatching {
            val hostDir = File(System.getProperty("user.dir") ?: ".", "build/outputs/ofta-pdf-example").apply { mkdirs() }
            destino.inputStream().use { entrada ->
                File(hostDir, "Informe_ejemplo_ofta.pdf").outputStream().use { salida -> entrada.copyTo(salida) }
            }
        }

        assertTrue(destino.exists())
        assertTrue(destino.length() > 0)
        assertEquals(pageCount, contarPaginas(destino))
        println("PDF_EJEMPLO=" + destino.absolutePath)
    }

    @Test
    fun nombreArchivoPdfSanitizadoEnDispositivo() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val examen = examenEjemplo().copy(
            // el nombre base puede contener caracteres especiales; la salida debe ser segura
            id = "exa / raro ? * 1234"
        )
        val archivo = PdfReport.generarExamen(contexto, examen, null, null, null, fechaEmision)
        val nombre = archivo.name
        assertTrue(nombre.endsWith(".pdf"))
        assertTrue(nombre.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' })
        assertTrue(archivo.exists() && archivo.length() > 0)
    }

    private fun contarPaginas(archivo: File): Int =
        ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer -> renderer.pageCount }
        }

    private fun directorioEjemplo(contexto: Context): File {
        val env = System.getenv("OFTA_PDF_OUTPUT_DIR")
        val arg = InstrumentationRegistry.getArguments()?.getString("oftaPdfOutputDir")
        val raiz = when {
            !env.isNullOrBlank() -> File(env)
            !arg.isNullOrBlank() -> File(arg)
            else -> contexto.getExternalFilesDir(null) ?: contexto.filesDir
        }
        // salida literal build/outputs/ofta-pdf-example
        return if (raiz.absolutePath.endsWith("ofta-pdf-example")) raiz
        else File(raiz, "build/outputs/ofta-pdf-example")
    }

    private fun examenEjemplo() = ExamenOftalmologico(
        id = "exa-ejemplo-0001",
        pacienteId = "pac-ejemplo",
        pacienteNombre = "Ana Pérez González",
        pacienteRut = "11.111.111-1",
        tipoExamen = "Fondo de ojo",
        fecha = "2024-06-15",
        hora = "10:30",
        sucursal = "Santiago Centro",
        profesional = "Dra. Ficticia Ejemplo",
        ojoEvaluado = "Ambos",
        estado = EstadoExamen.VALIDADO,
        observaciones = "Paciente refiere visión borrosa lejana. Datos ficticios de demostración.",
        conclusion = "Sin hallazgos patológicos relevantes. Conclusión ficticia de ejemplo.",
        agudezaVisualDerecha = "1,00",
        agudezaVisualIzquierda = "0,9",
        presionIntraocularDerecha = "15",
        presionIntraocularIzquierda = "14",
        refraccionEsferica = "-0,50",
        longitudAxial = "23,5",
        pacienteFechaNacimiento = "1980-04-15"
    )

    private fun pacienteEjemplo() = Paciente(
        id = "pac-ejemplo",
        rut = "111111111",
        nombreCompleto = "Ana Pérez González",
        fechaNacimiento = "1980-04-15",
        correo = "",
        telefonoPrincipal = "",
        prevision = "",
        nombres = "Ana",
        apellidos = "Pérez González"
    )
}
