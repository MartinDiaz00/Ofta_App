package com.equipo7.oftaapp.model

enum class Rol {
    PACIENTE,
    TENS,
    OFTALMOLOGO,
    ADMINISTRADOR;

    val nombreMostrar: String
        get() = when (this) {
            PACIENTE -> "Paciente"
            TENS -> "TENS"
            OFTALMOLOGO -> "Oftalmólogo"
            ADMINISTRADOR -> "Administrador"
        }

    /** Qué hace cada rol en la práctica (Chile), en lenguaje claro y realista. */
    val descripcion: String
        get() = when (this) {
            PACIENTE ->
                "Consulta sus propios exámenes y resultados, recibe el informe PDF y ajusta " +
                    "accesibilidad. No registra, edita, valida ni entrega exámenes."
            TENS ->
                "TENS (Técnico de Enfermería): gestiona pacientes, agenda y captura exámenes, " +
                    "adjunta imágenes/documentos, los deja Pendiente, puede editar exámenes " +
                    "Pendiente u Observado, devolver un Observado a Pendiente, eliminar " +
                    "documentos y ver todos los pacientes. No valida, no observa ni entrega."
            OFTALMOLOGO ->
                "Médico oftalmólogo: gestiona pacientes, ve todos los pacientes y exámenes, " +
                    "edita exámenes, valida o marca Observado con motivo, entrega informes " +
                    "(PDF) y genera el documento. No registra exámenes, no gestiona usuarios " +
                    "ni elimina documentos."
            ADMINISTRADOR ->
                "Administrador: gestiona usuarios/roles y pacientes, configura el centro, " +
                    "registra y edita exámenes, valida, observa, entrega, elimina documentos " +
                    "y ve todos los pacientes."
        }

    fun puedeRegistrarExamen(): Boolean =
        this == TENS || this == ADMINISTRADOR

    fun puedeGestionarPacientes(): Boolean =
        this == TENS || this == OFTALMOLOGO || this == ADMINISTRADOR

    fun puedeGestionarUsuarios(): Boolean =
        this == ADMINISTRADOR

    fun puedeValidarExamen(): Boolean =
        this == OFTALMOLOGO || this == ADMINISTRADOR

    fun puedeEntregarExamen(): Boolean =
        this == OFTALMOLOGO || this == ADMINISTRADOR

    fun puedeEliminarDocumentos(): Boolean =
        this == TENS || this == ADMINISTRADOR

    fun puedeVerTodosLosPacientes(): Boolean =
        this != PACIENTE

    fun puedeEditarExamen(estado: EstadoExamen): Boolean = when (this) {
        ADMINISTRADOR -> true
        OFTALMOLOGO -> true
        TENS -> estado == EstadoExamen.PENDIENTE || estado == EstadoExamen.OBSERVADO
        PACIENTE -> false
    }

    companion object {
        fun desde(valor: String?): Rol = when (valor?.trim()?.uppercase()) {
            "TENS" -> TENS
            "OFTALMOLOGO", "OFTALMÓLOGO" -> OFTALMOLOGO
            "ADMINISTRADOR", "ADMIN" -> ADMINISTRADOR
            else -> PACIENTE
        }
    }
}
