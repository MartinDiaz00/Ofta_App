package com.equipo7.oftaapp.util

import java.time.LocalDate
import java.time.Period

object Validadores {
    private val formatoNombre = Regex("^[\\p{L}]+(?:[ '\\-’][\\p{L}]+)*$")
    private val formatoTelefonoNormalizado = Regex("^\\+569\\d{8}$")

    /** Valida un nombre completo de 2 a 120 caracteres después de aplicar trim. */
    fun nombreValido(valor: String): Boolean = nombreValido(valor, maximo = 120)

    /** Valida un nombre o apellido individual de 2 a 60 caracteres después de aplicar trim. */
    fun nombrePropioValido(valor: String): Boolean = nombreValido(valor, maximo = 60)

    fun apellidoValido(valor: String): Boolean = nombrePropioValido(valor)

    private fun nombreValido(valor: String, maximo: Int): Boolean {
        val limpio = valor.trim()
        return limpio.length in 2..maximo &&
            !limpio.contains("  ") &&
            formatoNombre.matches(limpio)
    }

    fun rutValido(valor: String): Boolean = RutChileno.valido(valor)

    fun rutLimpio(valor: String): String = RutChileno.limpio(valor)

    fun rutFormateado(valor: String): String = RutChileno.canonico(valor)

    fun rutNormalizado(valor: String): String = RutChileno.normalizado(valor)

    fun errorRut(valor: String): String? = RutChileno.error(valor)

    fun correoValido(valor: String): Boolean {
        val limpio = valor.trim()
        if (limpio.isBlank() || limpio.length > 254) return false
        return limpio.matches(Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"))
    }

    fun correoOpcionalValido(valor: String): Boolean =
        valor.isBlank() || correoValido(valor)

    /** Normaliza a +569XXXXXXXX únicamente cuando el teléfono completo es válido. */
    fun telefonoNormalizado(valor: String): String {
        val limpio = valor.trim()
        if (!limpio.all { it.isDigit() || it == '+' || it.isWhitespace() || it == '-' }) {
            return limpio
        }
        val compacto = limpio.filterNot { it.isWhitespace() || it == '-' }
        return when {
            compacto.matches(Regex("^9\\d{8}$")) -> "+56$compacto"
            compacto.matches(Regex("^569\\d{8}$")) -> "+$compacto"
            compacto.matches(Regex("^\\+569\\d{8}$")) -> compacto
            else -> limpio
        }
    }

    fun telefonoValido(valor: String): Boolean =
        formatoTelefonoNormalizado.matches(telefonoNormalizado(valor))

    fun telefonoOpcionalValido(valor: String): Boolean =
        valor.isBlank() || telefonoValido(valor)

    fun previsionValida(valor: String): Boolean = valor.trim().isNotBlank()

    fun usuarioValido(valor: String): Boolean =
        valor.trim().matches(Regex("^[A-Za-z0-9._-]{3,40}$"))

    fun fechaValida(valor: String): Boolean = Fechas.parseVisible(valor) != null

    fun fechaNacimientoValida(valor: String, hoy: LocalDate = LocalDate.now()): Boolean =
        errorFechaNacimiento(valor, hoy) == null

    fun errorFechaNacimiento(valor: String?, hoy: LocalDate = LocalDate.now()): String? {
        if (valor.isNullOrBlank()) return "La fecha de nacimiento es obligatoria."
        val fecha = Fechas.parseVisible(valor)
            ?: return "La fecha de nacimiento debe tener el formato dd/MM/aaaa."
        if (fecha.isAfter(hoy)) return "La fecha de nacimiento no puede ser futura."
        if (Period.between(fecha, hoy).years !in 0..120) {
            return "La edad debe estar entre 0 y 120 años."
        }
        return null
    }

    fun fechaExamenValida(
        valor: String,
        fechaNacimiento: String? = null,
        hoy: LocalDate = LocalDate.now(),
    ): Boolean = errorFechaExamen(valor, fechaNacimiento, hoy) == null

    fun errorFechaExamen(
        valor: String?,
        fechaNacimiento: String? = null,
        hoy: LocalDate = LocalDate.now(),
    ): String? {
        if (valor.isNullOrBlank()) return "La fecha del examen es obligatoria."
        val fecha = Fechas.parseVisible(valor)
            ?: return "La fecha del examen debe tener el formato dd/MM/aaaa."
        // Se permite AGENDAR días futuros (no solo hoy/ayer); se mantiene no-anterior-al-nacimiento.
        if (!fechaNacimiento.isNullOrBlank()) {
            val nacimiento = Fechas.parseVisible(fechaNacimiento)
                ?: return "La fecha de nacimiento no es válida."
            if (fecha.isBefore(nacimiento)) {
                return "La fecha del examen no puede ser anterior a la fecha de nacimiento."
            }
        }
        return null
    }

    fun horaValida(valor: String): Boolean = Fechas.horaValida(valor)

    fun errorHora(valor: String?): String? = Fechas.errorHora(valor)

    fun textoValido(valor: String, minimo: Int = 1): Boolean =
        valor.trim().length >= minimo

    fun observacionValida(valor: String): Boolean = valor.trim().length <= 500

    fun claveValida(valor: String): Boolean = valor.length >= 4

    fun formatearRutMientrasEscribe(valor: String): String =
        RutChileno.formatearMientrasEscribe(valor)
}
