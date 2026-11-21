package com.equipo7.oftaapp

import com.equipo7.oftaapp.data.local.entity.ExamenEntity
import com.equipo7.oftaapp.data.local.entity.PacienteEntity
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.repository.EntradaExamen

object TestDatos {
    fun paciente(id: String = "pac-1", rut: String = "15.790.867-2") = Paciente(
        id = id,
        rut = rut,
        nombreCompleto = "Camila Rojas",
        fechaNacimiento = "1995-03-12",
        correo = "camila@example.com",
        telefonoPrincipal = "+56912345678",
        telefonoSecundario = "+56987654321",
        prevision = "Fonasa"
    )

    fun pacienteEntity(id: String = "pac-1", rut: String = "15.790.867-2") = PacienteEntity(
        id = id,
        rut = rut,
        nombreCompleto = "Camila Rojas",
        fechaNacimiento = "1995-03-12",
        correo = "camila@example.com",
        telefonoPrincipal = "+56912345678",
        telefonoSecundario = null,
        prevision = "Fonasa"
    )

    fun usuario(rol: Rol = Rol.TENS, pacienteId: String? = null) = Usuario(
        id = "usr-1",
        usuario = "usuario.demo",
        nombreCompleto = "Camila Rojas",
        correo = "camila@example.com",
        rol = rol,
        pacienteId = pacienteId
    )

    fun examen(
        id: String = "exa-1",
        pacienteId: String = "pac-1",
        estado: EstadoExamen = EstadoExamen.PENDIENTE,
        fecha: String = "2025-12-10"
    ) = ExamenOftalmologico(
        id = id,
        pacienteId = pacienteId,
        pacienteNombre = "Camila Rojas",
        pacienteRut = "15.790.867-2",
        tipoExamen = "Fondo de ojo",
        fecha = fecha,
        hora = "10:30",
        sucursal = "Puerto Montt",
        profesional = "Dra. Paz",
        ojoEvaluado = "Ambos",
        estado = estado,
        observaciones = "Sin hallazgos."
    )

    fun examenEntity(
        id: String = "exa-1",
        pacienteId: String = "pac-1",
        estado: EstadoExamen = EstadoExamen.PENDIENTE
    ) = ExamenEntity(
        id = id,
        pacienteId = pacienteId,
        tipoExamen = "Fondo de ojo",
        fecha = "2025-12-10",
        hora = "10:30",
        sucursal = "Puerto Montt",
        profesional = "Dra. Paz",
        ojoEvaluado = "Ambos",
        estado = estado.name,
        observaciones = "Sin hallazgos.",
        creadoPorId = "usr-1",
        createdAt = 100L,
        updatedAt = 200L
    )

    fun entrada(
        id: String = "",
        pacienteId: String = "pac-1",
        estado: EstadoExamen = EstadoExamen.PENDIENTE,
        fecha: String = "10/12/2025",
        observaciones: String = "Sin hallazgos."
    ) = EntradaExamen(
        id = id,
        pacienteId = pacienteId,
        tipoExamen = "Fondo de ojo",
        fecha = fecha,
        hora = "10:30",
        sucursal = "Puerto Montt",
        profesional = "Dra. Paz",
        ojoEvaluado = "Ambos",
        estado = estado,
        observaciones = observaciones
    )
}
