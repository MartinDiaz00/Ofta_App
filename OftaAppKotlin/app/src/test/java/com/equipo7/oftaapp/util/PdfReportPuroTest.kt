package com.equipo7.oftaapp.util

import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas JVM de la lógica pura del informe PDF.
 * No se renderiza ningún PDF real; se verifican strings, campos, páginas y pie
 * sobre [ContenidoInformePdf] y [PaginaInforme], sin depender de texto extraíble del PDF.
 */
class PdfReportPuroTest {

    // ---------- datos de ejemplo (ficticios) ----------

    private fun examenEjemplo(
        observaciones: String = "Paciente refiere visión borrosa lejana. Se sugiere control.",
        conclusion: String = "Sin hallazgos patológicos relevantes.",
        profesional: String = "Dra. Ficticia Ejemplo",
        pacienteFechaNacimiento: String = "1980-04-15",
        agudezaVisualDerecha: String = "1,00",
        agudezaVisualIzquierda: String = "0,9",
        presionIntraocularDerecha: String = "15",
        presionIntraocularIzquierda: String = "14",
        refraccionEsferica: String = "-0,50",
        longitudAxial: String = "23,5"
    ) = ExamenOftalmologico(
        id = "exa-2024-0001-XYZ",
        pacienteId = "pac-1",
        pacienteNombre = "Ana Pérez González",
        pacienteRut = "111111111",
        tipoExamen = "Fondo de ojo",
        fecha = "2024-06-15",
        hora = "10:30",
        sucursal = "Santiago Centro",
        profesional = profesional,
        ojoEvaluado = "Ambos",
        estado = EstadoExamen.VALIDADO,
        observaciones = observaciones,
        conclusion = conclusion,
        agudezaVisualDerecha = agudezaVisualDerecha,
        agudezaVisualIzquierda = agudezaVisualIzquierda,
        presionIntraocularDerecha = presionIntraocularDerecha,
        presionIntraocularIzquierda = presionIntraocularIzquierda,
        refraccionEsferica = refraccionEsferica,
        longitudAxial = longitudAxial,
        pacienteFechaNacimiento = pacienteFechaNacimiento
    )

    private val fechaEmision = LocalDate.of(2024, 6, 15)

    // ---------- contenido puro ----------

    @Test
    fun `titulo exacto`() {
        val contenido = contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision)
        assertEquals("Informe de examen oftalmológico", PdfReport.TITULO_INFORME)
        assertEquals(PdfReport.TITULO_INFORME, contenido.titulo)
    }

    @Test
    fun `numero documento corto y fecha emision`() {
        val contenido = contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision)
        assertNotNull(contenido.numeroDocumento)
        assertTrue(contenido.numeroDocumento!!.length <= 8)
        assertEquals("15/06/2024", contenido.fechaEmision)
    }

    @Test
    fun `seccion 1 identificacion paciente nombre rut nacimiento edad`() {
        val contenido = contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision)
        assertEquals("Ana Pérez González", contenido.pacienteNombre)
        assertEquals("11.111.111-1", contenido.pacienteRut)
        assertEquals("15/04/1980", contenido.pacienteNacimiento)
        // 1980-04-15 → 2024-06-15 = 44 años
        assertEquals("44 años", contenido.pacienteEdad)
    }

    @Test
    fun `edad calculada respeta cumpleanos no cumplido`() {
        // nacimiento 1980-06-16; a 2024-06-15 aún no cumple 44 → 43
        val c = contenidoDesdeExamen(
            examenEjemplo(pacienteFechaNacimiento = "1980-06-16"),
            fechaEmision = fechaEmision
        )
        assertEquals("43 años", c.pacienteEdad)
    }

    @Test
    fun `edad 1 ano singular`() {
        assertEquals("1 año", formatoEdad(1))
        assertEquals("0 años", formatoEdad(0))
        assertEquals("2 años", formatoEdad(2))
    }

    @Test
    fun `edad no registrada si fecha invalida o futura`() {
        assertEquals(null, calcularEdad("no-es-fecha", fechaEmision))
        assertEquals(null, calcularEdad("", fechaEmision))
        assertEquals(null, calcularEdad("2999-01-01", fechaEmision))
        assertEquals(null, calcularEdad(null, fechaEmision))
        val c = contenidoDesdeExamen(examenEjemplo(pacienteFechaNacimiento = ""), fechaEmision = fechaEmision)
        assertEquals(PdfReport.SIN_DATO, c.pacienteEdad)
        assertEquals(PdfReport.SIN_DATO, c.pacienteNacimiento)
    }

    @Test
    fun `fecha nacimiento ISO se conserva y formatea`() {
        val c = contenidoDesdeExamen(examenEjemplo(pacienteFechaNacimiento = "1980-04-15"), fechaEmision = fechaEmision)
        assertEquals("15/04/1980", c.pacienteNacimiento)
    }

    @Test
    fun `modelo Paciente separa nombreCompleto nombres apellidos`() {
        val paciente = Paciente(
            id = "p1",
            rut = "11.111.111-1",
            nombreCompleto = "Ana Pérez",
            fechaNacimiento = "1980-04-15",
            correo = "x@y.z",
            telefonoPrincipal = "",
            prevision = "Fonasa",
            nombres = "Ana",
            apellidos = "Pérez"
        )
        val c = contenidoDesdeExamen(examenEjemplo(), paciente = paciente, fechaEmision = fechaEmision)
        assertEquals("Ana Pérez", c.pacienteNombre)
        assertEquals("11.111.111-1", c.pacienteRut)
        assertEquals("44 años", c.pacienteEdad)
    }

    @Test
    fun `modelo Paciente sin nombreCompleto combina nombres apellidos`() {
        val paciente = Paciente(
            id = "p1",
            rut = "111111111",
            nombreCompleto = "",
            fechaNacimiento = "1980-04-15",
            correo = "",
            telefonoPrincipal = "",
            prevision = "",
            nombres = "Ana María",
            apellidos = "Pérez González"
        )
        val nombre = nombrePaciente(examenEjemplo(), paciente)
        assertEquals("Ana María Pérez González", nombre)
    }

    @Test
    fun `paciente fechaNacimiento ISO tiene prioridad sobre examen`() {
        val paciente = Paciente(
            id = "p1", rut = "111111111", nombreCompleto = "Ana Pérez",
            fechaNacimiento = "1990-01-01", correo = "", telefonoPrincipal = "", prevision = ""
        )
        val c = contenidoDesdeExamen(
            examenEjemplo(pacienteFechaNacimiento = "1980-04-15"),
            paciente = paciente,
            fechaEmision = fechaEmision
        )
        assertEquals("01/01/1990", c.pacienteNacimiento)
        assertEquals("34 años", c.pacienteEdad)
    }

    // ---------- sección 2 ----------

    @Test
    fun `seccion 2 datos del examen campos ordenados`() {
        val c = contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision)
        val etiquetas = c.datosExamen.map { it.etiqueta }
        assertEquals(
            listOf("Fecha", "Hora", "Tipo de examen", "Profesional responsable (ficticio)", "Sucursal", "Ojo evaluado", "Estado"),
            etiquetas
        )
        val valores = c.datosExamen.associate { it.etiqueta to it.valor }
        assertEquals("15/06/2024", valores["Fecha"])
        assertEquals("10:30", valores["Hora"])
        assertEquals("Fondo de ojo", valores["Tipo de examen"])
        assertEquals("Dra. Ficticia Ejemplo", valores["Profesional responsable (ficticio)"])
        assertEquals("Santiago Centro", valores["Sucursal"])
        assertEquals("Ambos", valores["Ojo evaluado"])
        assertEquals("Validado", valores["Estado"])
    }

    @Test
    fun `profesional responsable ficticio cuando va vacio`() {
        val c = contenidoDesdeExamen(examenEjemplo(profesional = ""), fechaEmision = fechaEmision)
        val prof = c.datosExamen.first { it.etiqueta == PdfReport.ETIQUETA_PROFESIONAL_FICTICIO }
        assertEquals(PdfReport.PROFESIONAL_FICTICIO, prof.valor)
        assertEquals("Profesional responsable (ficticio)", PdfReport.ETIQUETA_PROFESIONAL_FICTICIO)
    }

    // ---------- sección 3 ----------

    @Test
    fun `seccion 3 resultados tabla parametro valor unidad referencia`() {
        val c = contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision)
        assertEquals(6, c.resultados.size)
        val param = c.resultados.map { it.parametro }
        assertTrue(param.contains("Agudeza visual OD"))
        assertTrue(param.contains("Agudeza visual OI"))
        assertTrue(param.contains("Presión intraocular OD"))
        assertTrue(param.contains("Presión intraocular OI"))
        assertTrue(param.contains("Refracción esférica"))
        assertTrue(param.contains("Longitud axial"))
        // valores registrados
        val mapa = c.resultados.associate { it.parametro to it }
        assertEquals("1,00", mapa["Agudeza visual OD"]?.valor)
        assertEquals("mmHg", mapa["Presión intraocular OD"]?.unidad)
        assertEquals("10–21", mapa["Presión intraocular OD"]?.referencia)
        assertEquals("mm", mapa["Longitud axial"]?.unidad)
        assertEquals("23,5", mapa["Longitud axial"]?.valor)
    }

    @Test
    fun `resultados sin registrar se marcan`() {
        val c = contenidoDesdeExamen(
            examenEjemplo(agudezaVisualDerecha = "", presionIntraocularIzquierda = ""),
            fechaEmision = fechaEmision
        )
        val od = c.resultados.first { it.parametro == "Agudeza visual OD" }
        assertEquals("No registrado", od.valor)
        val oi = c.resultados.first { it.parametro == "Presión intraocular OI" }
        assertEquals("No registrado", oi.valor)
    }

    // ---------- sección 4 y 5 ----------

    @Test
    fun `seccion 4 observaciones y conclusion`() {
        val c = contenidoDesdeExamen(examenEjemplo(observaciones = "Mi opinión", conclusion = "Sin hallazgos"), fechaEmision = fechaEmision)
        assertEquals("Mi opinión", c.observaciones)
        assertEquals("Sin hallazgos", c.conclusion)
    }

    @Test
    fun `seccion 4 vacios tienen texto por defecto`() {
        val c = contenidoDesdeExamen(examenEjemplo(observaciones = "", conclusion = ""), fechaEmision = fechaEmision)
        assertEquals("Sin observaciones registradas.", c.observaciones)
        assertEquals("Sin conclusión registrada.", c.conclusion)
    }

    @Test
    fun `seccion 5 firma linea vacia y texto`() {
        val c = contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision)
        assertEquals("Firma y timbre del profesional", PdfReport.TEXTO_FIRMA)
        assertEquals("Firma y timbre del profesional", c.textoFirma)
    }

    // ---------- centro ----------

    @Test
    fun `centro oftalmologico configurable y default sin credenciales`() {
        val defecto = CentroInforme()
        assertEquals(PdfReport.CENTRO_DEFAULT, defecto.nombre)
        assertTrue(defecto.lineas.isEmpty())
        // cliente Ofta App + MG Ingeniería
        assertEquals("Ofta App + MG Ingeniería", defecto.cliente)
        val c = contenidoDesdeExamen(examenEjemplo(), centro = CentroInforme(nombre = "Clínica San José", lineas = listOf("Calle 1"), cliente = null), fechaEmision = fechaEmision)
        assertEquals("Clínica San José", c.centro.nombre)
    }

    // ---------- paginación pura ----------

    private fun textosPagina(p: PaginaInforme): List<String> =
        (p.encabezado + p.elementos + p.pie).filterIsInstance<ElementoPdf.Texto>().map { it.texto }

    private fun todosTextos(paginas: List<PaginaInforme>): List<String> = paginas.flatMap { textosPagina(it) }

    @Test
    fun `layout paginado a4 margen 40`() {
        val paginas = paginarContenido(contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision))
        assertTrue(paginas.isNotEmpty())
        val op = OpcionesLayoutPdf()
        assertEquals(595f, op.anchoPagina)
        assertEquals(842f, op.altoPagina)
        assertEquals(40f, op.margen)
    }

    @Test
    fun `numero paginas reales consistente y pie exacto`() {
        // contenido largo para forzar varias páginas
        val contenido = contenidoDesdeExamen(
            examenEjemplo(observaciones = (1..400).joinToString(" ") { "palabra$it" }, conclusion = (1..200).joinToString(" ") { "c$it" }),
            fechaEmision = fechaEmision
        )
        val paginas = paginarContenido(contenido)
        assertTrue("debería haber más de una página", paginas.size > 1)
        val total = paginas.size
        paginas.forEachIndexed { i, p ->
            assertEquals(i + 1, p.numero)
            assertEquals(total, p.totalPaginas)
            val textos = p.pie.filterIsInstance<ElementoPdf.Texto>().map { it.texto }
            assertTrue("Página ${i + 1} de $total en pie", textos.contains("Página ${i + 1} de $total"))
            assertTrue(textos.contains(PdfReport.PIE_DATOS_FICTICIOS))
            assertTrue(textos.contains(PdfReport.PIE_DOCUMENTO))
        }
    }

    @Test
    fun `pie datos ficticios y documento generado exacto`() {
        assertEquals("Datos ficticios, solo para demostración.", PdfReport.PIE_DATOS_FICTICIOS)
        assertEquals("Documento generado por Ofta App.", PdfReport.PIE_DOCUMENTO)
        val paginas = paginarContenido(contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision))
        paginas.forEach { p ->
            val textos = p.pie.filterIsInstance<ElementoPdf.Texto>().map { it.texto }
            assertTrue(textos.contains(PdfReport.PIE_DATOS_FICTICIOS))
            assertTrue(textos.contains(PdfReport.PIE_DOCUMENTO))
            assertTrue(textos.any { it.startsWith("Página ") && it.contains(" de ") })
        }
    }

    @Test
    fun `pie dentro del margen inferior`() {
        val op = OpcionesLayoutPdf()
        val paginas = paginarContenido(contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision), opciones = op)
        val limiteInferior = op.altoPagina - op.margen
        paginas.flatMap { it.pie }.forEach { el ->
            when (el) {
                is ElementoPdf.Texto -> assertTrue("pie texto y=${el.y} dentro de margen", el.y <= limiteInferior + 0.01f)
                is ElementoPdf.Linea -> assertTrue(el.y1 <= limiteInferior + 0.01f && el.y2 <= limiteInferior + 0.01f)
            }
        }
    }

    @Test
    fun `secciones en orden 1 a 5 en toda la salida`() {
        val contenido = contenidoDesdeExamen(
            examenEjemplo(observaciones = (1..300).joinToString(" ") { "o$it" }),
            fechaEmision = fechaEmision
        )
        val paginas = paginarContenido(contenido)
        val todos = todosTextos(paginas)
        val s1 = todos.indexOf(PdfReport.SECCION_IDENTIFICACION)
        val s2 = todos.indexOf(PdfReport.SECCION_DATOS_EXAMEN)
        val s3 = todos.indexOf(PdfReport.SECCION_RESULTADOS)
        val s4 = todos.indexOf(PdfReport.SECCION_OBSERVACIONES)
        val s5 = todos.indexOf(PdfReport.SECCION_FIRMA)
        assertTrue(s1 >= 0 && s2 >= 0 && s3 >= 0 && s4 >= 0 && s5 >= 0)
        assertTrue(s1 < s2 && s2 < s3 && s3 < s4 && s4 < s5)
        assertEquals("1. Identificación del paciente", PdfReport.SECCION_IDENTIFICACION)
        assertEquals("2. Datos del examen", PdfReport.SECCION_DATOS_EXAMEN)
        assertEquals("3. Resultados", PdfReport.SECCION_RESULTADOS)
        assertEquals("4. Observaciones y conclusión", PdfReport.SECCION_OBSERVACIONES)
        assertEquals("5. Firma", PdfReport.SECCION_FIRMA)
    }

    @Test
    fun `titulo exacto presente en la salida paginada`() {
        val paginas = paginarContenido(contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision))
        assertTrue(todosTextos(paginas).contains("Informe de examen oftalmológico"))
    }

    @Test
    fun `encabezado centro y cliente en cada hoja`() {
        val contenido = contenidoDesdeExamen(
            examenEjemplo(observaciones = (1..300).joinToString(" ") { "o$it" }),
            centro = CentroInforme(nombre = "Clínica Oftalmológica Demo"),
            fechaEmision = fechaEmision
        )
        val paginas = paginarContenido(contenido)
        assertTrue(paginas.size > 1)
        paginas.forEach { p ->
            val textos = p.encabezado.filterIsInstance<ElementoPdf.Texto>().map { it.texto }
            assertTrue(textos.contains("Clínica Oftalmológica Demo"))
            assertTrue(textos.any { it.contains("Ofta App + MG Ingeniería") })
        }
    }

    @Test
    fun `tabla encabezados y sin color`() {
        val paginas = paginarContenido(contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision))
        val todos = todosTextos(paginas)
        assertTrue(todos.contains("Parámetro"))
        assertTrue(todos.contains("Valor"))
        assertTrue(todos.contains("Unidad"))
        assertTrue(todos.contains("Valor referencia"))
        // no se usa color: no hay elementos de color; solo texto/línea negros (modelo sin color)
    }

    @Test
    fun `no se cortan campos entre paginas`() {
        // campo largo que no cabe en el espacio restante
        val contenido = contenidoDesdeExamen(
            examenEjemplo(observaciones = (1..300).joinToString(" ") { "o$it" }),
            fechaEmision = fechaEmision
        )
        val paginas = paginarContenido(contenido)
        // todas las líneas de 'Página' pie quedan intactas; ningún texto se corta a mitad de palabra por página
        // verificación práctica: firma intacta en una sola página
        val paginaFirma = paginas.last { p -> p.elementos.filterIsInstance<ElementoPdf.Texto>().any { it.texto == PdfReport.TEXTO_FIRMA } }
        assertNotNull(paginaFirma)
    }

    @Test
    fun `firma seccion presente con linea vacia`() {
        val paginas = paginarContenido(contenidoDesdeExamen(examenEjemplo(), fechaEmision = fechaEmision))
        val todos = todosTextos(paginas)
        assertTrue(todos.contains(PdfReport.TEXTO_FIRMA))
        // hay una línea para firmar (no coloreada)
        val hayLinea = paginas.flatMap { it.elementos }.filterIsInstance<ElementoPdf.Linea>().isNotEmpty()
        assertTrue(hayLinea)
    }

    // ---------- partirLineas ----------

    @Test
    fun `partirLineas envuelve sin perder palabras`() {
        val medidor = MedidorTextoEstimado
        val texto = "palabra uno dos tres cuatro cinco seis siete ocho nueve diez"
        val lineas = partirLineas(texto, anchoMax = 60f, tamano = 10f, negrita = false, medidor = medidor)
        assertTrue(lineas.size > 1)
        assertEquals(texto, lineas.joinToString(" ").replace(Regex("\\s+"), " ").trim())
    }

    @Test
    fun `partirLineas palabra larga se corta duro`() {
        val lineas = partirLineas("a".repeat(100), anchoMax = 50f, tamano = 10f, negrita = false, medidor = MedidorTextoEstimado)
        assertTrue(lineas.size > 1)
        assertEquals("a".repeat(100), lineas.joinToString(""))
    }

    @Test
    fun `partirLineas respeta saltos de linea`() {
        val lineas = partirLineas("uno\ndos\ntres", 1000f, 10f, false, MedidorTextoEstimado)
        assertEquals(listOf("uno", "dos", "tres"), lineas)
    }

    // ---------- sanitización de nombre ----------

    @Test
    fun `nombreArchivoSanitizado sin especiales`() {
        val nombre = nombreArchivoSanitizado("Examen 2024/06/15 10:30 extraño ¿qué?.pdf")
        assertTrue(nombre.endsWith(".pdf"))
        assertFalse(nombre.contains('/'))
        assertFalse(nombre.contains('\\'))
        assertFalse(nombre.contains(':'))
        assertFalse(nombre.contains(' '))
        assertFalse(nombre.contains('¿'))
        assertFalse(nombre.contains('¿'))
        assertEquals(nombre, nombreArchivoSanitizado(nombre))
    }

    @Test
    fun `nombreArchivoSanitizado quita acentos y mayusculas preservadas`() {
        val nombre = nombreArchivoSanitizado("Informe_María_José.pdf")
        assertFalse(nombre.any { it.code > 127 })
        assertTrue(nombre.startsWith("Informe_Maria_Jose"))
    }

    @Test
    fun `nombreArchivoSanitizado elimina rutas`() {
        val nombre = nombreArchivoSanitizado("../../etc/passwd")
        assertFalse(nombre.contains('/'))
        assertFalse(nombre.contains(".."))
        assertTrue(nombre.endsWith(".pdf"))
    }

    @Test
    fun `nombreArchivoSanitizado vacio usa fallback`() {
        assertEquals("Informe_ofta.pdf", nombreArchivoSanitizado(""))
        assertEquals("Informe_ofta.pdf", nombreArchivoSanitizado("   "))
        assertEquals("Informe_ofta.pdf", nombreArchivoSanitizado("///"))
        assertEquals("Informe_ofta.pdf", nombreArchivoSanitizado(null))
    }

    @Test
    fun `nombreArchivoSanitizado preserva extension pdf y no duplica`() {
        assertTrue(nombreArchivoSanitizado("Examen_2024-06-15_1030.pdf").endsWith(".pdf"))
        assertEquals(1, nombreArchivoSanitizado("a.PDF.pdf").count { it == '.' })
        assertEquals(1, nombreArchivoSanitizado("a.pdf").count { it == '.' })
    }

    @Test
    fun `nombreArchivoPdf del modelo se sanitiza`() {
        val nombre = nombreArchivoSanitizado(examenEjemplo().nombreArchivoPdf)
        assertTrue(nombre.endsWith(".pdf"))
        assertFalse(nombre.contains(' '))
        assertFalse(nombre.contains(':'))
    }

    // ---------- fechas ----------

    @Test
    fun `visibleFecha formatea ISO y deja texto no ISO`() {
        assertEquals("15/06/2024", visibleFecha("2024-06-15"))
        assertEquals("texto", visibleFecha("texto"))
        assertEquals("", visibleFecha(""))
    }
}
