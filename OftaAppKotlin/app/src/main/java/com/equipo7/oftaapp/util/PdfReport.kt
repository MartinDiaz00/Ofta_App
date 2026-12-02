package com.equipo7.oftaapp.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.equipo7.oftaapp.model.DocumentoAdjunto
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.model.ResultadoClinico
import java.io.File
import java.io.FileOutputStream
import java.text.Normalizer
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Informe profesional en PDF usando exclusivamente [android.graphics.pdf.PdfDocument].
 *
 * Diseño:
 *  - Página A4 595x842 puntos, margen 40 puntos.
 *  - Tipografía sobria, alto contraste, sin color, sin imágenes.
 *  - Encabezado con centro oftalmológico configurable (sin credenciales inventadas).
 *  - Título exacto [TITULO_INFORME], número de documento corto y fecha de emisión.
 *  - Secciones en orden fijo (1..5). Los campos nunca se cortan entre páginas.
 *  - Pie idéntico en cada hoja dentro del margen inferior.
 *  - No se adjuntan imágenes clínicas ni adjuntos; [foto] se ignora intencionalmente.
 *  - No se registran datos personales en logs.
 *
 * La parte de contenido y paginación es pura y testeable en JVM:
 *  - [ContenidoInformePdf]
 *  - [contenidoDesdeExamen]
 *  - [paginarContenido]
 *  - [nombreArchivoSanitizado]
 *  - [calcularEdad]
 */
object PdfReport {

    // ---------------- Geometría de página ----------------
    const val ANCHO_PAGINA: Int = 595
    const val ALTO_PAGINA: Int = 842
    const val MARGEN: Float = 40f

    // ---------------- Textos fijos (no alterar) ----------------
    const val TITULO_INFORME: String = "Informe de examen oftalmológico"
    const val PIE_PAGINA_PREFIJO: String = "Página"
    const val PIE_DATOS_FICTICIOS: String = "Datos ficticios, solo para demostración."
    const val PIE_DOCUMENTO: String = "Documento generado por Ofta App."
    const val TEXTO_FIRMA: String = "Firma y timbre del profesional"

    // ---------------- Centro / cliente ----------------
    const val CENTRO_DEFAULT: String = "Centro Oftalmológico"
    const val APP_OFTA: String = "Ofta App"
    const val MG_INGENIERIA: String = "MG Ingeniería"
    const val CLIENTE_OFTA_MG: String = "Ofta App + MG Ingeniería"
    const val PROFESIONAL_FICTICIO: String = "Profesional responsable ficticio"
    const val SIN_DATO: String = "No registrado"

    // ---------------- Secciones (orden fijo) ----------------
    const val SECCION_IDENTIFICACION: String = "1. Identificación del paciente"
    const val SECCION_DATOS_EXAMEN: String = "2. Datos del examen"
    const val SECCION_RESULTADOS: String = "3. Resultados"
    const val SECCION_OBSERVACIONES: String = "4. Observaciones y conclusión"
    const val SECCION_FIRMA: String = "5. Firma"

    // ---------------- Etiquetas de campo ----------------
    const val ETIQUETA_NOMBRE: String = "Nombre"
    const val ETIQUETA_RUT: String = "RUT"
    const val ETIQUETA_NACIMIENTO: String = "Fecha de nacimiento"
    const val ETIQUETA_EDAD: String = "Edad"
    const val ETIQUETA_FECHA: String = "Fecha"
    const val ETIQUETA_HORA: String = "Hora"
    const val ETIQUETA_TIPO_EXAMEN: String = "Tipo de examen"
    const val ETIQUETA_PROFESIONAL_FICTICIO: String = "Profesional responsable (ficticio)"
    const val ETIQUETA_SUCURSAL: String = "Sucursal"
    const val ETIQUETA_OJO: String = "Ojo evaluado"
    const val ETIQUETA_ESTADO: String = "Estado"
    const val ETIQUETA_NUMERO_DOCUMENTO: String = "Número de documento"
    const val ETIQUETA_FECHA_EMISION: String = "Fecha de emisión"
    const val ETIQUETA_OBSERVACIONES: String = "Observaciones"
    const val ETIQUETA_CONCLUSION: String = "Conclusión"
    const val ETIQUETA_CLIENTE: String = "Cliente"

    // ---------------- Encabezados de tabla ----------------
    const val COLUMNA_PARAMETRO: String = "Parámetro"
    const val COLUMNA_VALOR: String = "Valor"
    const val COLUMNA_UNIDAD: String = "Unidad"
    const val COLUMNA_REFERENCIA: String = "Valor referencia"

    private const val FORMATO_FECHA: String = "dd/MM/yyyy"
    private val FECHA_VISIBLE_FMT: DateTimeFormatter =
        DateTimeFormatter.ofPattern(FORMATO_FECHA, Locale.forLanguageTag("es-CL"))

    /** Opciones de layout por defecto. */
    val OPCIONES_LAYOUT_DEFECTO: OpcionesLayoutPdf = OpcionesLayoutPdf()

    /**
     * Punto de entrada original (conservado).
     * [foto] se acepta por compatibilidad pero se ignora: no se embeben adjuntos clínicos.
     */
    fun generarExamen(
        context: Context,
        examen: ExamenOftalmologico,
        foto: DocumentoAdjunto? = null
    ): File = generarExamen(
        context = context,
        examen = examen,
        foto = foto,
        paciente = null,
        centro = null,
        fechaEmision = null
    )

    /**
     * Variante con parámetros opcionales [paciente], [centro] y [fechaEmision].
     * [foto] se acepta por compatibilidad pero se ignora: no se embeben adjuntos clínicos.
     */
    fun generarExamen(
        context: Context,
        examen: ExamenOftalmologico,
        foto: DocumentoAdjunto? = null,
        paciente: Paciente? = null,
        centro: CentroInforme? = null,
        fechaEmision: LocalDate? = null
    ): File {
        val carpeta = File(context.filesDir, "reportes").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivoSanitizado(examen.nombreArchivoPdf))

        val contenido = contenidoDesdeExamen(
            examen = examen,
            paciente = paciente,
            centro = centro ?: CentroInforme(),
            fechaEmision = fechaEmision ?: LocalDate.now()
        )
        escribirPdf(contenido = contenido, archivo = archivo)
        return archivo
    }

    /** Documento demostrativo simple (mantiene la API original usada por datos de ejemplo). */
    fun generarDemo(
        context: Context,
        nombreArchivo: String,
        titulo: String,
        lineas: List<String>
    ): File {
        val carpeta = File(context.filesDir, "documentos").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivoSanitizado(nombreArchivo, "documento.pdf"))
        val contenido = ContenidoInformePdf(
            centro = CentroInforme(nombre = APP_OFTA, cliente = null),
            titulo = titulo.ifBlank { TITULO_INFORME },
            numeroDocumento = null,
            fechaEmision = LocalDate.now().format(FECHA_VISIBLE_FMT),
            pacienteNombre = null,
            pacienteRut = null,
            pacienteNacimiento = null,
            pacienteEdad = null,
            datosExamen = emptyList(),
            resultados = emptyList(),
            observaciones = lineas.filter { it.isNotBlank() }.joinToString("\n"),
            conclusion = null,
            mostrarSeccionesClinicas = false
        )
        escribirPdf(contenido = contenido, archivo = archivo)
        return archivo
    }

    // ---------------- Núcleo Android (única dependencia de PDF: PdfDocument) ----------------

    private fun escribirPdf(contenido: ContenidoInformePdf, archivo: File) {
        val medidor = MedidorTextoAndroid()
        val opciones = OPCIONES_LAYOUT_DEFECTO
        val paginas = paginarContenido(contenido, medidor, opciones)

        val documento = PdfDocument()
        try {
            paginas.forEach { pagina ->
                val info = PdfDocument.PageInfo
                    .Builder(opciones.anchoPagina.toInt(), opciones.altoPagina.toInt(), pagina.numero)
                    .create()
                val page = documento.startPage(info)
                val elementos = pagina.encabezado + pagina.elementos + pagina.pie
                dibujarElementos(page.canvas, elementos, medidor)
                documento.finishPage(page)
            }
            archivo.parentFile?.mkdirs()
            FileOutputStream(archivo).use { salida -> documento.writeTo(salida) }
        } finally {
            documento.close()
        }
    }

    private fun dibujarElementos(canvas: Canvas, elementos: List<ElementoPdf>, medidor: MedidorTexto) {
        val paint = Paint().apply {
            color = Color.BLACK
            isAntiAlias = true
        }
        elementos.forEach { elemento ->
            when (elemento) {
                is ElementoPdf.Texto -> {
                    paint.typeface = Typeface.create(
                        Typeface.DEFAULT,
                        if (elemento.negrita) Typeface.BOLD else Typeface.NORMAL
                    )
                    paint.textSize = elemento.tamano
                    val anchoTexto = medidor.ancho(elemento.texto, elemento.tamano, elemento.negrita)
                    val x = when (elemento.alineacion) {
                        Alineacion.IZQUIERDA -> elemento.x
                        Alineacion.CENTRO -> elemento.x + (elemento.anchoMaximo - anchoTexto) / 2f
                        Alineacion.DERECHA -> elemento.x + elemento.anchoMaximo - anchoTexto
                    }
                    canvas.drawText(elemento.texto, x, elemento.y, paint)
                }
                is ElementoPdf.Linea -> {
                    paint.strokeWidth = elemento.grosor
                    canvas.drawLine(elemento.x1, elemento.y1, elemento.x2, elemento.y2, paint)
                }
            }
        }
    }
}

// ===========================================================================
// LÓGICA PURA (sin Android) — contenido y paginación testeable en JVM
// ===========================================================================

/** Centro oftalmológico que encabeza el informe. No inventa credenciales. */
data class CentroInforme(
    val nombre: String = PdfReport.CENTRO_DEFAULT,
    /** Líneas adicionales verificables (dirección, teléfono...). Vacío por defecto. */
    val lineas: List<String> = emptyList(),
    /** Cliente asociado; por defecto Ofta App + MG Ingeniería. null para omitir. */
    val cliente: String? = PdfReport.CLIENTE_OFTA_MG
)

/** Campo etiqueta/valor. */
data class CampoPdf(val etiqueta: String, val valor: String)

/** Contenido puro del informe. Todos los textos verificables, sin dependencias Android. */
data class ContenidoInformePdf(
    val centro: CentroInforme = CentroInforme(),
    val titulo: String = PdfReport.TITULO_INFORME,
    val numeroDocumento: String? = null,
    val fechaEmision: String = "",
    val pacienteNombre: String? = null,
    val pacienteRut: String? = null,
    val pacienteNacimiento: String? = null,
    val pacienteEdad: String? = null,
    val datosExamen: List<CampoPdf> = emptyList(),
    val resultados: List<ResultadoClinico> = emptyList(),
    val observaciones: String? = null,
    val conclusion: String? = null,
    val textoFirma: String = PdfReport.TEXTO_FIRMA,
    val mostrarSeccionesClinicas: Boolean = true
)

/** Alineación horizontal. */
enum class Alineacion { IZQUIERDA, CENTRO, DERECHA }

/** Operación de dibujo independiente de Android. */
sealed class ElementoPdf {
    data class Texto(
        val texto: String,
        val x: Float,
        val y: Float,
        val tamano: Float,
        val negrita: Boolean = false,
        val alineacion: Alineacion = Alineacion.IZQUIERDA,
        val anchoMaximo: Float = 0f
    ) : ElementoPdf()

    data class Linea(
        val x1: Float,
        val y1: Float,
        val x2: Float,
        val y2: Float,
        val grosor: Float = 0.5f
    ) : ElementoPdf()
}

/** Una hoja paginada. */
data class PaginaInforme(
    val numero: Int,
    val totalPaginas: Int,
    val encabezado: List<ElementoPdf>,
    val elementos: List<ElementoPdf>,
    val pie: List<ElementoPdf>
)

/** Medidor de ancho de texto; puro para tests, Android en producción. */
fun interface MedidorTexto {
    fun ancho(texto: String, tamano: Float, negrita: Boolean): Float
}

/** Medidor aproximado determinista (sin Android). */
object MedidorTextoEstimado : MedidorTexto {
    override fun ancho(texto: String, tamano: Float, negrita: Boolean): Float {
        if (texto.isEmpty()) return 0f
        val factor = if (negrita) 0.56f else 0.50f
        return texto.length * tamano * factor
    }
}

/** Medidor real sobre [android.graphics.Paint]; solo se usa en renderizado Android. */
class MedidorTextoAndroid : MedidorTexto {
    private val paint = Paint()
    override fun ancho(texto: String, tamano: Float, negrita: Boolean): Float {
        paint.typeface = Typeface.create(Typeface.DEFAULT, if (negrita) Typeface.BOLD else Typeface.NORMAL)
        paint.textSize = tamano
        return paint.measureText(texto)
    }
}

/** Geometría y tipografía del layout paginado. */
data class OpcionesLayoutPdf(
    val anchoPagina: Float = PdfReport.ANCHO_PAGINA.toFloat(),
    val altoPagina: Float = PdfReport.ALTO_PAGINA.toFloat(),
    val margen: Float = PdfReport.MARGEN,
    val alturaEncabezado: Float = 92f,
    val alturaPie: Float = 34f,
    val tamanoTitulo: Float = 16f,
    val tamanoSeccion: Float = 11.5f,
    val tamanoTexto: Float = 10.5f,
    val tamanoTabla: Float = 9.5f,
    val tamanoPie: Float = 8f,
    val interlinea: Float = 1.35f,
    val espacioSeccion: Float = 10f,
    val espacioBloque: Float = 6f,
    val rellenoCelda: Float = 4f,
    /** Anchos relativos de columnas: Parámetro / Valor / Unidad / Valor referencia. */
    val anchosTabla: List<Float> = listOf(0.44f, 0.18f, 0.15f, 0.23f)
)

// ---------------- Construcción pura del contenido ----------------

/**
 * Construye [ContenidoInformePdf] desde el modelo.
 *
 * - Paciente: [paciente] (modelo con nombreCompleto/nombres/apellidos + fechaNacimiento ISO)
 *   tiene prioridad; si es null se usan `examen.pacienteNombre`, `examen.pacienteRut`
 *   y `examen.pacienteFechaNacimiento`.
 * - Edad calculada en años cumplidos a [fechaEmision] a partir de la fecha de nacimiento ISO.
 * - Profesional responsable: `examen.profesional`; si va vacío, [PdfReport.PROFESIONAL_FICTICIO].
 */
fun contenidoDesdeExamen(
    examen: ExamenOftalmologico,
    paciente: Paciente? = null,
    centro: CentroInforme = CentroInforme(),
    fechaEmision: LocalDate = LocalDate.now()
): ContenidoInformePdf {
    val nombrePaciente = nombrePaciente(examen, paciente)
    val rut = rutPaciente(examen, paciente)
    val nacimientoIso = fechaNacimientoPaciente(examen, paciente)
    val nacimientoVisible = nacimientoIso?.let { visibleFecha(it) }?.ifBlank { null }
    val edad = calcularEdad(nacimientoIso, fechaEmision)

    val datosExamen = listOf(
        CampoPdf(PdfReport.ETIQUETA_FECHA, visibleFecha(examen.fecha).ifBlank { PdfReport.SIN_DATO }),
        CampoPdf(PdfReport.ETIQUETA_HORA, examen.hora.trim().ifBlank { PdfReport.SIN_DATO }),
        CampoPdf(PdfReport.ETIQUETA_TIPO_EXAMEN, examen.tipoExamen.trim().ifBlank { PdfReport.SIN_DATO }),
        CampoPdf(
            PdfReport.ETIQUETA_PROFESIONAL_FICTICIO,
            examen.profesional.trim().ifBlank { PdfReport.PROFESIONAL_FICTICIO }
        ),
        CampoPdf(PdfReport.ETIQUETA_SUCURSAL, examen.sucursal.trim().ifBlank { PdfReport.SIN_DATO }),
        CampoPdf(PdfReport.ETIQUETA_OJO, examen.ojoEvaluado.trim().ifBlank { PdfReport.SIN_DATO }),
        CampoPdf(PdfReport.ETIQUETA_ESTADO, examen.estado.etiqueta)
    )

    val resultados = examen.resultados.map { r ->
        ResultadoClinico(
            parametro = r.parametro.trim().ifBlank { PdfReport.SIN_DATO },
            valor = r.valor.trim().ifBlank { PdfReport.SIN_DATO },
            unidad = r.unidad.trim(),
            referencia = r.referencia.trim()
        )
    }

    return ContenidoInformePdf(
        centro = centro,
        titulo = PdfReport.TITULO_INFORME,
        numeroDocumento = examen.numeroDocumento.trim().ifBlank { null },
        fechaEmision = fechaEmision.format(FECHA_VISIBLE),
        pacienteNombre = nombrePaciente,
        pacienteRut = rut,
        pacienteNacimiento = nacimientoVisible ?: PdfReport.SIN_DATO,
        pacienteEdad = edad?.let { formatoEdad(it) } ?: PdfReport.SIN_DATO,
        datosExamen = datosExamen,
        resultados = resultados,
        observaciones = examen.observaciones.trim().ifBlank { "Sin observaciones registradas." },
        conclusion = examen.conclusion.trim().ifBlank { "Sin conclusión registrada." }
    )
}

/** Nombre del paciente; el modelo separa nombreCompleto/nombres/apellidos. */
fun nombrePaciente(examen: ExamenOftalmologico, paciente: Paciente?): String {
    if (paciente != null) {
        val completo = paciente.nombreCompleto.trim()
        val nombres = paciente.nombres?.trim().orEmpty()
        val apellidos = paciente.apellidos?.trim().orEmpty()
        val combinado = listOf(nombres, apellidos).filter { it.isNotBlank() }.joinToString(" ")
        return completo.ifBlank { combinado }
            .ifBlank { examen.pacienteNombre.trim() }
            .ifBlank { PdfReport.SIN_DATO }
    }
    return examen.pacienteNombre.trim().ifBlank { PdfReport.SIN_DATO }
}

/** RUT normalizado (formato chileno) si es posible; si no, el texto original. */
fun rutPaciente(examen: ExamenOftalmologico, paciente: Paciente?): String {
    val crudo = paciente?.rut?.trim()?.takeIf { it.isNotBlank() }
        ?: examen.pacienteRut.trim().takeIf { it.isNotBlank() }
        ?: return PdfReport.SIN_DATO
    val canonico = RutChileno.canonico(crudo).trim()
    return canonico.ifBlank { crudo }
}

/** Fecha de nacimiento ISO (yyyy-MM-dd) si está disponible. */
fun fechaNacimientoPaciente(examen: ExamenOftalmologico, paciente: Paciente?): String? {
    return paciente?.fechaNacimiento?.trim()?.takeIf { it.isNotBlank() }
        ?: examen.pacienteFechaNacimiento.trim().takeIf { it.isNotBlank() }
}

/** Formato visible dd/MM/yyyy; si no es ISO válida, devuelve el texto sin tocar. */
fun visibleFecha(valorIso: String?): String {
    val v = valorIso?.trim().orEmpty()
    if (v.isBlank()) return ""
    val fecha = parseIsoSeguro(v) ?: return v
    return fecha.format(FECHA_VISIBLE)
}

fun parseIsoSeguro(valor: String?): LocalDate? = runCatching {
    LocalDate.parse(valor?.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
}.getOrNull()

/** Edad en años cumplidos a [referencia]; null si la fecha no es ISO válida o es futura. */
fun calcularEdad(fechaNacimientoIso: String?, referencia: LocalDate): Int? {
    val nacimiento = parseIsoSeguro(fechaNacimientoIso) ?: return null
    if (nacimiento.isAfter(referencia)) return null
    return Period.between(nacimiento, referencia).years
}

fun formatoEdad(anios: Int): String = if (anios == 1) "1 año" else "$anios años"

// ---------------- Sanitización de nombre de archivo ----------------

private val REGEX_COMBINANTES = Regex("\\p{M}+")
private val REGEX_NO_PERMITIDO = Regex("[^A-Za-z0-9._-]")
private val REGEX_GUION_BAJO_REPETIDO = Regex("_{2,}")

/**
 * Nombre de archivo seguro: sin acentos ni caracteres especiales, sin separadores
 * de ruta, con extensión `.pdf`, longitud acotada. [fallback] si no queda nombre.
 */
fun nombreArchivoSanitizado(entrada: String?, fallback: String = "Informe_ofta.pdf"): String {
    var base = entrada?.trim().orEmpty()
    // quitar cualquier ruta
    base = base.replace('\\', '/').substringAfterLast('/')
    // quitar extensión .pdf existente (cualquier caja), incluso repetida
    while (base.length >= 4 && base.regionMatches(base.length - 4, ".pdf", 0, 4, ignoreCase = true)) {
        base = base.dropLast(4)
    }
    base = asciiSinAcentos(base)
    base = base.replace(REGEX_NO_PERMITIDO, "_")
    base = base.replace(REGEX_GUION_BAJO_REPETIDO, "_")
    base = base.trim('_', '.', '-', ' ')
    if (base.isBlank()) base = fallbackStem(fallback)
    if (base.length > 100) base = base.take(100).trim('_', '.', '-', ' ')
    if (base.isBlank()) base = fallbackStem(fallback)
    return "$base.pdf"
}

private fun fallbackStem(fallback: String): String {
    val f = asciiSinAcentos(fallback.trim())
        .replace(REGEX_NO_PERMITIDO, "_")
        .trim('_', '.', '-', ' ')
        .removeSuffix(".pdf")
    return f.ifBlank { "Informe_ofta" }
}

private fun asciiSinAcentos(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(REGEX_COMBINANTES, "")

// ---------------- Paginación pura ----------------

/** Bloques internos de layout; los campos son atómicos (no se cortan entre páginas). */
private sealed class BloquePdf {
    data class TituloDocumento(val texto: String) : BloquePdf()
    data class MetaDocumento(val texto: String) : BloquePdf()
    data class TituloSeccion(val texto: String) : BloquePdf()
    data class Campo(val etiqueta: String, val valor: String) : BloquePdf()
    data class Parrafo(val texto: String, val tamano: Float, val prefijo: String? = null) : BloquePdf()
    data class Tabla(val encabezados: List<String>, val filas: List<List<String>>) : BloquePdf()
    data class Firma(val texto: String) : BloquePdf()
    data class Espacio(val alto: Float) : BloquePdf()
}

/** Línea renderizable de un campo (primera línea incluye etiqueta). */
private data class LineaCampo(val etiqueta: String, val valor: String, val prefijoAncho: Float)

/**
 * Layout paginado puro en dos pasadas.
 *
 * Pasada 1: maquetar cuerpo (líneas y bloques atómicos) sobre páginas A4.
 * Pasada 2: conocido el total, construir encabezado por página y pie
 * `Página X de Y` + [PdfReport.PIE_DATOS_FICTICIOS] + [PdfReport.PIE_DOCUMENTO],
 * dentro del margen inferior.
 */
fun paginarContenido(
    contenido: ContenidoInformePdf,
    medidor: MedidorTexto = MedidorTextoEstimado,
    opciones: OpcionesLayoutPdf = OpcionesLayoutPdf()
): List<PaginaInforme> {
    val bloques = construirBloques(contenido, opciones)

    val margen = opciones.margen
    val anchoCuerpo = opciones.anchoPagina - 2 * margen
    val topCuerpo = margen + opciones.alturaEncabezado
    val bottomCuerpo = opciones.altoPagina - margen - opciones.alturaPie
    val tamano = opciones.tamanoTexto
    val alturaLinea = tamano * opciones.interlinea
    val tablaTamano = opciones.tamanoTabla
    val tablaAlturaLinea = tablaTamano * opciones.interlinea

    // ---- Pasada 1 ----
    val paginas = mutableListOf<MutableList<ElementoPdf>>()
    var elementos = mutableListOf<ElementoPdf>()
    var y = topCuerpo

    fun nuevaPagina() {
        paginas.add(elementos)
        elementos = mutableListOf()
        y = topCuerpo
    }

    fun disponible(): Float = bottomCuerpo - y
    fun enPaginaVacia(): Boolean = y <= topCuerpo + 0.01f && elementos.isEmpty()

    fun pintarTexto(texto: String, x: Float, tamanoFuente: Float, negrita: Boolean, altura: Float) {
        elementos.add(ElementoPdf.Texto(texto, x, y + tamanoFuente, tamanoFuente, negrita))
        y += altura
    }

    bloques.forEach { bloque ->
        when (bloque) {
            is BloquePdf.Espacio -> {
                if (disponible() >= bloque.alto) y += bloque.alto
            }

            is BloquePdf.TituloDocumento -> {
                val lineas = partirLineas(bloque.texto, anchoCuerpo, opciones.tamanoTitulo, true, medidor)
                val alto = lineas.size * opciones.tamanoTitulo * opciones.interlinea
                if (!enPaginaVacia() && alto > disponible()) nuevaPagina()
                lineas.forEach { linea ->
                    elementos.add(ElementoPdf.Texto(linea, margen, y + opciones.tamanoTitulo, opciones.tamanoTitulo, true))
                    y += opciones.tamanoTitulo * opciones.interlinea
                }
                y += opciones.espacioBloque
            }

            is BloquePdf.MetaDocumento -> {
                val lineas = partirLineas(bloque.texto, anchoCuerpo, tamano, false, medidor)
                val alto = lineas.size * alturaLinea
                if (!enPaginaVacia() && alto > disponible()) nuevaPagina()
                lineas.forEach { pintarTexto(it, margen, tamano, false, alturaLinea) }
            }

            is BloquePdf.TituloSeccion -> {
                val lineas = partirLineas(bloque.texto, anchoCuerpo, opciones.tamanoSeccion, true, medidor)
                val altoTitulo = lineas.size * opciones.tamanoSeccion * opciones.interlinea
                val necesario = altoTitulo + 4f + alturaLinea // keep-with-next
                if (!enPaginaVacia() && necesario > disponible()) nuevaPagina()
                if (!enPaginaVacia()) y += opciones.espacioSeccion
                elementos.add(ElementoPdf.Linea(margen, y, opciones.anchoPagina - margen, y, 0.5f))
                y += 4f
                lineas.forEach { pintarTexto(it, margen, opciones.tamanoSeccion, true, opciones.tamanoSeccion * opciones.interlinea) }
                y += opciones.espacioBloque
            }

            is BloquePdf.Campo -> {
                val lineasCampo = partirCampo(
                    etiqueta = bloque.etiqueta,
                    valor = bloque.valor,
                    ancho = anchoCuerpo,
                    tamano = tamano,
                    medidor = medidor
                )
                val alto = lineasCampo.size * alturaLinea + opciones.espacioBloque / 2
                if (!enPaginaVacia() && alto > disponible()) nuevaPagina()
                lineasCampo.forEachIndexed { i, lc ->
                    val baseline = y + tamano
                    if (i == 0) {
                        elementos.add(ElementoPdf.Texto(lc.etiqueta, margen, baseline, tamano, true))
                        elementos.add(ElementoPdf.Texto(lc.valor, margen + lc.prefijoAncho, baseline, tamano, false))
                    } else {
                        elementos.add(ElementoPdf.Texto(lc.valor, margen + lc.prefijoAncho, baseline, tamano, false))
                    }
                    y += alturaLinea
                }
                y += opciones.espacioBloque / 2
            }

            is BloquePdf.Parrafo -> {
                val prefijoAncho = bloque.prefijo?.let { medidor.ancho(it, tamano, true) } ?: 0f
                val anchoTexto = (anchoCuerpo - prefijoAncho).coerceAtLeast(anchoCuerpo * 0.4f)
                val lineas = partirLineas(bloque.texto, anchoTexto, tamano, false, medidor)
                val alto = lineas.size * alturaLinea + opciones.espacioBloque / 2
                val cabeEnPagina = alto <= (bottomCuerpo - topCuerpo)
                // Preferencia: no cortar; si no cabe entero en la página actual, saltar.
                if (!enPaginaVacia() && cabeEnPagina && alto > disponible()) nuevaPagina()
                // Párrafos más largos que una página: paginar por líneas sin perder contenido.
                lineas.forEachIndexed { i, linea ->
                    if (!enPaginaVacia() && alturaLinea > disponible()) nuevaPagina()
                    val baseline = y + tamano
                    val x = if (bloque.prefijo != null) {
                        if (i == 0) elementos.add(ElementoPdf.Texto(bloque.prefijo, margen, baseline, tamano, true))
                        margen + prefijoAncho
                    } else margen
                    elementos.add(ElementoPdf.Texto(linea, x, baseline, tamano, false))
                    y += alturaLinea
                }
                y += opciones.espacioBloque / 2
            }

            is BloquePdf.Tabla -> {
                val anchos = anchosColumnas(opciones, anchoCuerpo, bloque.encabezados.size)
                val filasRender = bloque.filas.map { fila -> renderFila(fila, anchos, tablaTamano, medidor, opciones) }
                val encabezadoRender = renderFila(bloque.encabezados, anchos, tablaTamano, medidor, opciones, negrita = true)
                val altoEncabezado = encabezadoRender.alto

                // si no cabe ni el encabezado + una fila, saltar página
                if (!enPaginaVacia() && altoEncabezado + (filasRender.firstOrNull()?.alto ?: 0f) > disponible()) nuevaPagina()

                // ancho total
                val x0 = margen
                val anchoTotal = anchos.sum()

                fun pintarFila(fila: FilaRender, negrita: Boolean, yTop: Float, anchosCol: List<Float>) {
                    val yBottom = yTop + fila.alto
                    // borde exterior + interno fino
                    elementos.add(ElementoPdf.Linea(x0, yTop, x0 + anchoTotal, yTop, 0.5f))
                    elementos.add(ElementoPdf.Linea(x0, yBottom, x0 + anchoTotal, yBottom, 0.5f))
                    var x = x0
                    anchosCol.forEachIndexed { idx, ancho ->
                        elementos.add(ElementoPdf.Linea(x, yTop, x, yBottom, 0.5f))
                        // texto de celda
                        val lineas = fila.lineas.getOrElse(idx) { emptyList() }
                        var yTexto = yTop + opciones.rellenoCelda + tablaTamano
                        lineas.forEach { linea ->
                            elementos.add(ElementoPdf.Texto(linea, x + opciones.rellenoCelda, yTexto, tablaTamano, negrita))
                            yTexto += tablaAlturaLinea
                        }
                        x += ancho
                    }
                    elementos.add(ElementoPdf.Linea(x0 + anchoTotal, yTop, x0 + anchoTotal, yBottom, 0.5f))
                }

                // cabecera
                pintarFila(encabezadoRender, true, y, anchos)
                y += altoEncabezado

                // filas; cada fila atómica; repetir cabecera al continuar
                filasRender.forEach { fila ->
                    if (fila.alto > disponible()) {
                        // cerrar página actual, abrir nueva y repetir cabecera
                        nuevaPagina()
                        pintarFila(encabezadoRender, true, y, anchos)
                        y += altoEncabezado
                    }
                    pintarFila(fila, false, y, anchos)
                    y += fila.alto
                }
                y += opciones.espacioBloque
            }

            is BloquePdf.Firma -> {
                val lineas = partirLineas(bloque.texto, anchoCuerpo, tamano, true, medidor)
                val anchoLinea = minOf(anchoCuerpo, 240f)
                val alto = 24f + lineas.size * alturaLinea + 4f + opciones.espacioBloque
                if (!enPaginaVacia() && alto > disponible()) nuevaPagina()
                y += 24f
                elementos.add(ElementoPdf.Linea(margen, y, margen + anchoLinea, y, 0.5f))
                y += 4f
                lineas.forEach { pintarTexto(it, margen, tamano, true, alturaLinea) }
                y += opciones.espacioBloque
            }
        }
    }

    paginas.add(elementos)
    while (paginas.size > 1 && paginas.last().isEmpty()) paginas.removeAt(paginas.size - 1)
    if (paginas.isEmpty()) paginas.add(mutableListOf())

    // ---- Pasada 2 ----
    val total = paginas.size.coerceAtLeast(1)
    val encabezado = construirEncabezado(contenido.centro, opciones)

    return paginas.mapIndexed { i, els ->
        val numero = i + 1
        PaginaInforme(
            numero = numero,
            totalPaginas = total,
            encabezado = encabezado,
            elementos = els,
            pie = construirPie(numero, total, opciones)
        )
    }
}

// --- construcción de bloques ---

private fun construirBloques(contenido: ContenidoInformePdf, opciones: OpcionesLayoutPdf): List<BloquePdf> {
    val bloques = mutableListOf<BloquePdf>()

    bloques.add(BloquePdf.TituloDocumento(contenido.titulo.ifBlank { PdfReport.TITULO_INFORME }))
    val numero = contenido.numeroDocumento?.trim()?.ifBlank { null } ?: PdfReport.SIN_DATO
    bloques.add(BloquePdf.MetaDocumento("${PdfReport.ETIQUETA_NUMERO_DOCUMENTO}: $numero"))
    bloques.add(BloquePdf.MetaDocumento("${PdfReport.ETIQUETA_FECHA_EMISION}: ${contenido.fechaEmision.ifBlank { PdfReport.SIN_DATO }}"))
    bloques.add(BloquePdf.Espacio(opciones.espacioSeccion))

    if (contenido.mostrarSeccionesClinicas) {
        // 1. Identificación del paciente
        bloques.add(BloquePdf.TituloSeccion(PdfReport.SECCION_IDENTIFICACION))
        bloques.add(BloquePdf.Campo(PdfReport.ETIQUETA_NOMBRE, contenido.pacienteNombre?.ifBlank { PdfReport.SIN_DATO } ?: PdfReport.SIN_DATO))
        bloques.add(BloquePdf.Campo(PdfReport.ETIQUETA_RUT, contenido.pacienteRut?.ifBlank { PdfReport.SIN_DATO } ?: PdfReport.SIN_DATO))
        bloques.add(BloquePdf.Campo(PdfReport.ETIQUETA_NACIMIENTO, contenido.pacienteNacimiento?.ifBlank { PdfReport.SIN_DATO } ?: PdfReport.SIN_DATO))
        bloques.add(BloquePdf.Campo(PdfReport.ETIQUETA_EDAD, contenido.pacienteEdad?.ifBlank { PdfReport.SIN_DATO } ?: PdfReport.SIN_DATO))
        bloques.add(BloquePdf.Espacio(opciones.espacioBloque))

        // 2. Datos del examen
        bloques.add(BloquePdf.TituloSeccion(PdfReport.SECCION_DATOS_EXAMEN))
        contenido.datosExamen.forEach { campo ->
            bloques.add(BloquePdf.Campo(campo.etiqueta, campo.valor.ifBlank { PdfReport.SIN_DATO }))
        }
        bloques.add(BloquePdf.Espacio(opciones.espacioBloque))

        // 3. Resultados
        bloques.add(BloquePdf.TituloSeccion(PdfReport.SECCION_RESULTADOS))
        bloques.add(
            BloquePdf.Tabla(
                encabezados = listOf(
                    PdfReport.COLUMNA_PARAMETRO,
                    PdfReport.COLUMNA_VALOR,
                    PdfReport.COLUMNA_UNIDAD,
                    PdfReport.COLUMNA_REFERENCIA
                ),
                filas = contenido.resultados.map { listOf(it.parametro, it.valor, it.unidad, it.referencia) }
            )
        )
        bloques.add(BloquePdf.Espacio(opciones.espacioBloque))

        // 4. Observaciones y conclusión
        bloques.add(BloquePdf.TituloSeccion(PdfReport.SECCION_OBSERVACIONES))
        bloques.add(BloquePdf.Parrafo(contenido.observaciones?.ifBlank { "Sin observaciones registradas." } ?: "Sin observaciones registradas.", opciones.tamanoTexto, prefijo = PdfReport.ETIQUETA_OBSERVACIONES + ":"))
        bloques.add(BloquePdf.Parrafo(contenido.conclusion?.ifBlank { "Sin conclusión registrada." } ?: "Sin conclusión registrada.", opciones.tamanoTexto, prefijo = PdfReport.ETIQUETA_CONCLUSION + ":"))
        bloques.add(BloquePdf.Espacio(opciones.espacioBloque))

        // 5. Firma
        bloques.add(BloquePdf.TituloSeccion(PdfReport.SECCION_FIRMA))
        bloques.add(BloquePdf.Firma(contenido.textoFirma.ifBlank { PdfReport.TEXTO_FIRMA }))
    } else {
        contenido.observaciones?.let { texto ->
            bloques.add(BloquePdf.TituloSeccion(PdfReport.SECCION_OBSERVACIONES))
            texto.split("\n").forEach { linea ->
                bloques.add(BloquePdf.Parrafo(linea.ifBlank { " " }, opciones.tamanoTexto))
            }
        }
    }

    return bloques
}

// --- encabezado y pie ---

fun construirEncabezado(centro: CentroInforme, opciones: OpcionesLayoutPdf): List<ElementoPdf> {
    val elementos = mutableListOf<ElementoPdf>()
    val margen = opciones.margen
    val ancho = opciones.anchoPagina - 2 * margen

    val nombreCentro = centro.nombre.trim().ifBlank { PdfReport.CENTRO_DEFAULT }
    elementos.add(
        ElementoPdf.Texto(nombreCentro, margen, margen + 14f, 13f, true, Alineacion.CENTRO, ancho)
    )
    var y = margen + 28f
    centro.lineas.filter { it.isNotBlank() }.forEach { linea ->
        elementos.add(ElementoPdf.Texto(linea.trim(), margen, y, 8.5f, false, Alineacion.CENTRO, ancho))
        y += 11f
    }
    centro.cliente?.trim()?.takeIf { it.isNotBlank() }?.let { cliente ->
        elementos.add(
            ElementoPdf.Texto("${PdfReport.ETIQUETA_CLIENTE}: $cliente", margen, y, 8.5f, false, Alineacion.CENTRO, ancho)
        )
        y += 11f
    }
    // separador fino bajo encabezado, sin color
    val yLinea = margen + opciones.alturaEncabezado - 10f
    elementos.add(ElementoPdf.Linea(margen, yLinea, opciones.anchoPagina - margen, yLinea, 0.5f))
    return elementos
}

fun construirPie(numeroPagina: Int, totalPaginas: Int, opciones: OpcionesLayoutPdf): List<ElementoPdf> {
    val margen = opciones.margen
    val ancho = opciones.anchoPagina - 2 * margen
    val total = totalPaginas.coerceAtLeast(1)
    val numero = numeroPagina.coerceIn(1, total)
    val paginaTexto = "${PdfReport.PIE_PAGINA_PREFIJO} $numero de $total"

    val bottomMarginY = opciones.altoPagina - margen // límite inferior dentro del margen
    val topPie = bottomMarginY - opciones.alturaPie
    val elementos = mutableListOf<ElementoPdf>()
    elementos.add(ElementoPdf.Linea(margen, topPie, opciones.anchoPagina - margen, topPie, 0.5f))

    val tamano = opciones.tamanoPie
    val inter = 9f
    val base1 = topPie + inter + 1f
    // líneas dentro del margen inferior
    elementos.add(ElementoPdf.Texto(paginaTexto, margen, base1, tamano, false, Alineacion.CENTRO, ancho))
    elementos.add(ElementoPdf.Texto(PdfReport.PIE_DATOS_FICTICIOS, margen, base1 + inter, tamano, false, Alineacion.CENTRO, ancho))
    elementos.add(ElementoPdf.Texto(PdfReport.PIE_DOCUMENTO, margen, base1 + inter * 2, tamano, false, Alineacion.CENTRO, ancho))
    return elementos
}

// --- wrap de texto puro ---

/** Parte texto en líneas que caben en [anchoMax], respetando saltos de línea. */
fun partirLineas(texto: String, anchoMax: Float, tamano: Float, negrita: Boolean, medidor: MedidorTexto): List<String> {
    if (texto.isEmpty()) return listOf("")
    val resultado = mutableListOf<String>()
    texto.replace("\r\n", "\n").replace('\r', '\n').split('\n').forEach { parrafo ->
        resultado.addAll(envolverParrafo(parrafo, anchoMax, tamano, negrita, medidor))
    }
    return resultado
}

private fun envolverParrafo(parrafo: String, anchoMax: Float, tamano: Float, negrita: Boolean, medidor: MedidorTexto): List<String> {
    if (parrafo.isBlank()) return listOf("")
    val ancho = anchoMax.coerceAtLeast(1f)
    val palabras = parrafo.trim().split(Regex("\\s+"))
    val lineas = mutableListOf<String>()
    var actual = ""

    fun anchoDe(s: String) = medidor.ancho(s, tamano, negrita)

    palabras.forEach { palabraOriginal ->
        var palabra = palabraOriginal
        // palabras más largas que una línea: corte duro por caracteres
        while (anchoDe(palabra) > ancho) {
            // flush actual
            if (actual.isNotEmpty()) {
                lineas.add(actual)
                actual = ""
            }
            var corte = palabra.length
            while (corte > 1 && anchoDe(palabra.take(corte)) > ancho) corte--
            lineas.add(palabra.take(corte))
            palabra = palabra.drop(corte)
        }
        val candidato = if (actual.isEmpty()) palabra else "$actual $palabra"
        if (anchoDe(candidato) <= ancho) {
            actual = candidato
        } else {
            if (actual.isNotEmpty()) lineas.add(actual)
            actual = palabra
        }
    }
    if (actual.isNotEmpty()) lineas.add(actual)
    if (lineas.isEmpty()) lineas.add("")
    return lineas
}

/** Campo etiqueta + valor envuelto; la etiqueta va en primera línea. Bloque atómico. */
private fun partirCampo(
    etiqueta: String,
    valor: String,
    ancho: Float,
    tamano: Float,
    medidor: MedidorTexto
): List<LineaCampo> {
    val etiquetaRender = "$etiqueta: "
    val prefijoAncho = medidor.ancho(etiquetaRender, tamano, true)
    val anchoValor = (ancho - prefijoAncho).coerceAtLeast(ancho * 0.35f)
    val lineasValor = partirLineas(valor, anchoValor, tamano, false, medidor)
    val out = mutableListOf<LineaCampo>()
    lineasValor.forEachIndexed { i, linea ->
        if (i == 0) out.add(LineaCampo(etiquetaRender, linea, prefijoAncho))
        else out.add(LineaCampo("", linea, prefijoAncho))
    }
    if (out.isEmpty()) out.add(LineaCampo(etiquetaRender, "", prefijoAncho))
    return out
}

// --- tabla ---

private data class FilaRender(val lineas: List<List<String>>, val alto: Float)

private fun renderFila(
    celdas: List<String>,
    anchos: List<Float>,
    tamano: Float,
    medidor: MedidorTexto,
    opciones: OpcionesLayoutPdf,
    negrita: Boolean = false
): FilaRender {
    val lineasPorCelda = anchos.indices.map { idx ->
        val contenido = celdas.getOrElse(idx) { "" }
        val anchoCelda = (anchos[idx] - 2 * opciones.rellenoCelda).coerceAtLeast(1f)
        partirLineas(contenido, anchoCelda, tamano, negrita, medidor)
    }
    val maxLineas = lineasPorCelda.maxOfOrNull { it.size } ?: 1
    val alto = 2 * opciones.rellenoCelda + maxLineas * tamano * opciones.interlinea
    return FilaRender(lineasPorCelda, alto)
}

private fun anchosColumnas(opciones: OpcionesLayoutPdf, anchoCuerpo: Float, numColumnas: Int): List<Float> {
    val rel = if (opciones.anchosTabla.size == numColumnas) opciones.anchosTabla
    else List(numColumnas) { 1f / numColumnas }
    val suma = rel.sum().takeIf { it > 0f } ?: 1f
    return rel.map { anchoCuerpo * (it / suma) }
}


// formato visible compartido (nivel de fichero)
private val FECHA_VISIBLE: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("es-CL"))
