package com.equipo7.oftaapp.model

import com.equipo7.oftaapp.util.Fechas

enum class EstadoExamen(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    VALIDADO("Validado"),
    OBSERVADO("Observado"),
    ENTREGADO("Entregado");

    companion object {
        fun desde(valor: String?): EstadoExamen = entries.firstOrNull {
            it.name.equals(valor?.trim(), ignoreCase = true) ||
                it.etiqueta.equals(valor?.trim(), ignoreCase = true)
        } ?: PENDIENTE
    }
}

data class DocumentoAdjunto(
    val id: String,
    val examenId: String,
    val nombreOriginal: String,
    val rutaInterna: String,
    val mimeType: String,
    val tamanoBytes: Long,
    val createdAt: Long
) {
    val esPdf: Boolean
        get() = mimeType == "application/pdf" || nombreOriginal.endsWith(".pdf", ignoreCase = true)
}

enum class EstadoSincronizacion(val etiqueta: String) {
    PENDIENTE("Pendiente"),
    SINCRONIZADO("Sincronizado"),
    ERROR("Error");

    companion object {
        fun desde(valor: String?): EstadoSincronizacion = entries.firstOrNull {
            it.name.equals(valor?.trim(), ignoreCase = true)
        } ?: PENDIENTE
    }
}

data class ResultadoClinico(
    val parametro: String,
    val valor: String,
    val unidad: String,
    val referencia: String
)

data class ExamenOftalmologico(
    val id: String,
    val pacienteId: String,
    val pacienteNombre: String,
    val pacienteRut: String,
    val tipoExamen: String,
    val fecha: String,
    val hora: String,
    val sucursal: String,
    val profesional: String,
    val ojoEvaluado: String,
    val estado: EstadoExamen,
    val observaciones: String,
    val documento: DocumentoAdjunto? = null,
    val creadoPorId: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val conclusion: String = "",
    val agudezaVisualDerecha: String = "",
    val agudezaVisualIzquierda: String = "",
    val presionIntraocularDerecha: String = "",
    val presionIntraocularIzquierda: String = "",
    val refraccionEsferica: String = "",
    val longitudAxial: String = "",
    val sincronizacion: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE,
    val detalleSincronizacion: String = "",
    val driveFileId: String? = null,
    val pacienteFechaNacimiento: String = ""
) {
    val fechaVisible: String
        get() = Fechas.aVisible(fecha)

    val fechaHoraVisible: String
        get() = "$fechaVisible $hora"

    val tieneDocumento: Boolean
        get() = documento != null

    val numeroDocumento: String
        get() = id.filter { it.isLetterOrDigit() }.takeLast(8).uppercase().ifBlank { "SIN-ID" }

    val nombreArchivoPdf: String
        get() = "Examen_${fecha}_${hora.replace(":", "")}.pdf"

    val resultados: List<ResultadoClinico>
        get() = listOf(
            ResultadoClinico("Agudeza visual OD", agudezaVisualDerecha.valorONoRegistrado(), "decimal", "≥ 1,00"),
            ResultadoClinico("Agudeza visual OI", agudezaVisualIzquierda.valorONoRegistrado(), "decimal", "≥ 1,00"),
            ResultadoClinico("Presión intraocular OD", presionIntraocularDerecha.valorONoRegistrado(), "mmHg", "10–21"),
            ResultadoClinico("Presión intraocular OI", presionIntraocularIzquierda.valorONoRegistrado(), "mmHg", "10–21"),
            ResultadoClinico("Refracción esférica", refraccionEsferica.valorONoRegistrado(), "dioptrías", "Según evaluación"),
            ResultadoClinico("Longitud axial", longitudAxial.valorONoRegistrado(), "mm", "22,0–24,5")
        )
}

private fun String.valorONoRegistrado(): String = ifBlank { "No registrado" }

data class FiltrosExamen(
    val texto: String = "",
    val estado: EstadoExamen? = null,
    val tipoExamen: String? = null,
    val sucursal: String? = null,
    val desde: String? = null,
    val hasta: String? = null
) {
    val activos: Int
        get() = listOf(
            texto.isNotBlank(),
            estado != null,
            tipoExamen != null,
            sucursal != null,
            desde != null,
            hasta != null
        ).count { it }

    val hayFiltros: Boolean
        get() = activos > 0
}

data class RespuestaExamen(
    val id: String? = null,
    val error: String? = null
)
