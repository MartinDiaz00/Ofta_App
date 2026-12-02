package com.equipo7.oftaapp.model

import com.equipo7.oftaapp.util.Fechas

data class Paciente(
    val id: String,
    val rut: String,
    val nombreCompleto: String,
    val fechaNacimiento: String,
    val correo: String,
    val telefonoPrincipal: String,
    val telefonoSecundario: String? = null,
    val prevision: String,
    val activo: Boolean = true,
    val nombres: String? = null,
    val apellidos: String? = null
) {
    val edad: Int
        get() = Fechas.edad(fechaNacimiento)

    val nombresEfectivos: String
        get() = nombres?.trim()?.takeIf { it.isNotBlank() }
            ?: nombreCompleto.trim().split(Regex("\\s+")).dropLast(1).joinToString(" ")
                .ifBlank { nombreCompleto.trim() }

    val apellidosEfectivos: String
        get() = apellidos?.trim()?.takeIf { it.isNotBlank() }
            ?: nombreCompleto.trim().split(Regex("\\s+")).takeLast(1).joinToString("")

    val nombreParaDrive: String
        get() = listOf(apellidosEfectivos, nombresEfectivos)
            .filter { it.isNotBlank() }
            .joinToString(" ")
}
