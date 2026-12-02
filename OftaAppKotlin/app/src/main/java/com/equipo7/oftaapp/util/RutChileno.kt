package com.equipo7.oftaapp.util

import java.util.Locale

/** Validación y normalización de RUT chilenos con cuerpo de 7 u 8 dígitos. */
object RutChileno {
    const val MENSAJE_RUT_INVALIDO =
        "El RUT ingresado no es válido. Revisa el dígito verificador."

    /** Elimina separadores y unifica el dígito verificador K en mayúscula. */
    fun limpio(valor: String): String = valor
        .trim()
        .uppercase(Locale.ROOT)
        .filterNot { it == '.' || it == '-' || it.isWhitespace() }

    /** Devuelve el RUT con puntos y guion cuando su estructura permite formatearlo. */
    fun canonico(valor: String): String {
        val limpio = limpio(valor)
        if (limpio.length < 2) return valor.trim()

        val cuerpo = limpio.dropLast(1)
        val verificador = limpio.last()
        if (cuerpo.length !in 7..8 || !cuerpo.all { it in '0'..'9' }) return valor.trim()
        if (verificador != 'K' && !verificador.isDigit()) return valor.trim()

        val cuerpoConPuntos = cuerpo.reversed().chunked(3).joinToString(".").reversed()
        return "$cuerpoConPuntos-$verificador"
    }

    /** Alias de [canonico], apropiado para persistir un RUT en formato uniforme. */
    fun normalizado(valor: String): String = canonico(valor)

    fun valido(valor: String): Boolean {
        val limpio = limpio(valor)
        if (limpio.length !in 8..9) return false

        val cuerpo = limpio.dropLast(1)
        if (cuerpo.length !in 7..8 || !cuerpo.all { it in '0'..'9' }) return false
        if (cuerpo.all { it == '0' }) return false

        val verificador = limpio.last()
        if (verificador != 'K' && !verificador.isDigit()) return false
        return calcularDv(cuerpo) == verificador
    }

    /** Calcula el dígito verificador mediante módulo 11; devuelve null si el cuerpo es inválido. */
    fun calcularDv(cuerpo: String): Char? {
        val cuerpoLimpio = cuerpo.trim()
        if (cuerpoLimpio.length !in 7..8 || !cuerpoLimpio.all { it in '0'..'9' }) return null
        if (cuerpoLimpio.all { it == '0' }) return null

        val suma = cuerpoLimpio.reversed().foldIndexed(0) { indice, total, digito ->
            val factor = 2 + (indice % 6)
            total + digito.digitToInt() * factor
        }
        return when (val resultado = 11 - (suma % 11)) {
            11 -> '0'
            10 -> 'K'
            else -> ('0'.code + resultado).toChar()
        }
    }

    fun digitoVerificador(cuerpo: String): String? = calcularDv(cuerpo)?.toString()

    fun error(valor: String): String? = if (valido(valor)) null else MENSAJE_RUT_INVALIDO

    /** Mantiene el formato progresivo usado por los campos de texto. */
    fun formatearMientrasEscribe(valor: String): String {
        val limpio = valor.trim().uppercase(Locale.ROOT)
            .filter { it in '0'..'9' || it == 'K' }
            .take(9)
        if (limpio.length <= 1) return limpio

        val cuerpo = limpio.dropLast(1)
        val verificador = limpio.last()
        val cuerpoConPuntos = cuerpo.reversed().chunked(3).joinToString(".").reversed()
        return "$cuerpoConPuntos-$verificador"
    }
}
