package com.equipo7.oftaapp.model

import com.equipo7.oftaapp.util.Busqueda
import com.equipo7.oftaapp.util.Fechas

object FiltroExamenes {
    fun aplicar(
        examenes: List<ExamenOftalmologico>,
        filtros: FiltrosExamen
    ): List<ExamenOftalmologico> {
        val texto = filtros.texto.trim()
        return examenes.filter { examen ->
            val coincideTexto = texto.isBlank() ||
                Busqueda.coincide(examen.pacienteNombre, texto) ||
                Busqueda.coincide(examen.pacienteRut, texto) ||
                Busqueda.coincide(examen.tipoExamen, texto) ||
                Busqueda.coincide(examen.sucursal, texto) ||
                Busqueda.coincide(examen.profesional, texto) ||
                Busqueda.coincide(examen.estado.etiqueta, texto)
            val coincideEstado = filtros.estado == null || examen.estado == filtros.estado
            val coincideTipo = filtros.tipoExamen == null || examen.tipoExamen == filtros.tipoExamen
            val coincideSucursal = filtros.sucursal == null || examen.sucursal == filtros.sucursal
            val coincideFecha = Fechas.dentroDeRango(examen.fecha, filtros.desde, filtros.hasta)
            coincideTexto && coincideEstado && coincideTipo && coincideSucursal && coincideFecha
        }
    }
}
