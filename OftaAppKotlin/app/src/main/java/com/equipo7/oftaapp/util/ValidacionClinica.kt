package com.equipo7.oftaapp.util

import java.math.BigDecimal
import java.util.Locale

enum class CampoClinico(
    val etiqueta: String,
    val minimo: BigDecimal,
    val maximo: BigDecimal,
    val unidad: String = "",
) {
    AGUDEZA_VISUAL("agudeza visual", BigDecimal("0.01"), BigDecimal("2.00")),
    PRESION_INTRAOCULAR("presión intraocular", BigDecimal("5.0"), BigDecimal("60.0"), "mmHg"),
    REFRACCION_ESFERICA("refracción esférica", BigDecimal("-30.00"), BigDecimal("30.00"), "dioptrías"),
    LONGITUD_AXIAL("longitud axial", BigDecimal("15.0"), BigDecimal("40.0"), "mm"),
}

object ValidacionClinica {
    private val formatoDecimal = Regex("^[+-]?\\d+(?:[.,]\\d+)?$")

    /** Normaliza el separador decimal sin aplicar redondeos ni cambiar la precisión escrita. */
    fun normalizarDecimal(valor: String): String = valor.trim().replace(',', '.')

    fun decimal(valor: String): BigDecimal? {
        val limpio = valor.trim()
        if (!formatoDecimal.matches(limpio)) return null
        return normalizarDecimal(limpio).toBigDecimalOrNull()
    }

    fun valido(campo: CampoClinico, valor: String): Boolean = error(campo, valor) == null

    fun error(campo: CampoClinico, valor: String): String? {
        val numero = decimal(valor)
            ?: return "Ingresa un valor decimal válido para ${campo.etiqueta}."
        if (numero < campo.minimo || numero > campo.maximo) {
            val unidad = if (campo.unidad.isBlank()) "" else " ${campo.unidad}"
            return "El valor de ${campo.etiqueta} debe estar entre " +
                "${campo.minimo.toPlainString()} y ${campo.maximo.toPlainString()}$unidad."
        }
        return null
    }
}

/** Validación pura de metadatos de documentos; no lee archivos ni recursos Android. */
object ValidacionDocumentos {
    const val TAMANO_MAXIMO_BYTES: Long = 10L * 1024L * 1024L

    private enum class TipoDocumento(
        val extensiones: Set<String>,
        val tiposMime: Set<String>,
    ) {
        PDF(setOf("pdf"), setOf("application/pdf")),
        JPEG(setOf("jpg", "jpeg"), setOf("image/jpeg")),
        PNG(setOf("png"), setOf("image/png")),
    }

    fun valido(nombreArchivo: String?, tipoMime: String?, tamanoBytes: Long): Boolean =
        error(nombreArchivo, tipoMime, tamanoBytes) == null

    fun error(nombreArchivo: String?, tipoMime: String?, tamanoBytes: Long): String? {
        if (tamanoBytes < 0L || tamanoBytes > TAMANO_MAXIMO_BYTES) {
            return "El documento no puede superar los 10 MiB."
        }

        val extension = nombreArchivo
            ?.trim()
            ?.substringAfterLast('.', "")
            ?.lowercase(Locale.ROOT)
            .orEmpty()
        val mime = tipoMime
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
            .orEmpty()

        if (extension.isEmpty() && mime.isEmpty()) return mensajeTipoInvalido()

        val tipoPorExtension = TipoDocumento.entries.singleOrNull { extension in it.extensiones }
        val tipoPorMime = TipoDocumento.entries.singleOrNull { mime in it.tiposMime }
        if (extension.isNotEmpty() && tipoPorExtension == null) return mensajeTipoInvalido()
        if (mime.isNotEmpty() && tipoPorMime == null) return mensajeTipoInvalido()
        if (tipoPorExtension != null && tipoPorMime != null && tipoPorExtension != tipoPorMime) {
            return "La extensión y el tipo MIME del documento no coinciden."
        }
        return null
    }

    private fun mensajeTipoInvalido(): String =
        "El documento debe ser PDF, JPG, JPEG o PNG y no puede ser WEBP."
}
