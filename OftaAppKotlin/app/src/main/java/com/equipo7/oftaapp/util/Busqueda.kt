package com.equipo7.oftaapp.util

import java.text.Normalizer
import java.util.Locale

object Busqueda {
    fun normalizar(valor: String): String = Normalizer.normalize(valor.trim(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)

    fun coincide(texto: String, consulta: String): Boolean {
        val busqueda = normalizar(consulta)
        if (busqueda.isBlank()) return true
        val valor = normalizar(texto)
        if (valor.contains(busqueda)) return true
        val consultaRut = RutChileno.limpio(consulta).lowercase(Locale.ROOT)
        val valorRut = RutChileno.limpio(texto).lowercase(Locale.ROOT)
        return consultaRut.length >= 2 && valorRut.contains(consultaRut)
    }
}
