package com.equipo7.oftaapp.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "pacientes", indices = [Index(value = ["rut"], unique = true)])
data class PacienteEntity(
    @PrimaryKey val id: String,
    val rut: String,
    val nombreCompleto: String,
    val fechaNacimiento: String,
    val correo: String,
    val telefonoPrincipal: String,
    val telefonoSecundario: String? = null,
    val prevision: String = "Sin especificar",
    val activo: Boolean = true,
    val nombres: String? = null,
    val apellidos: String? = null
)

@Entity(
    tableName = "usuarios",
    foreignKeys = [
        ForeignKey(
            entity = PacienteEntity::class,
            parentColumns = ["id"],
            childColumns = ["pacienteId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["username"], unique = true), Index("pacienteId")]
)
data class UsuarioEntity(
    @PrimaryKey val id: String,
    val username: String,
    val passwordHash: String,
    val passwordSalt: String,
    val nombreCompleto: String,
    val correo: String,
    val rol: String,
    val pacienteId: String? = null,
    val activo: Boolean = true
)

@Entity(
    tableName = "examenes",
    foreignKeys = [
        ForeignKey(
            entity = PacienteEntity::class,
            parentColumns = ["id"],
            childColumns = ["pacienteId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("pacienteId"),
        Index("estado"),
        Index("fecha"),
        Index("creadoPorId")
    ]
)
data class ExamenEntity(
    @PrimaryKey val id: String,
    val pacienteId: String,
    val tipoExamen: String,
    val fecha: String,
    val hora: String,
    val sucursal: String,
    val profesional: String,
    val ojoEvaluado: String,
    val estado: String,
    val observaciones: String,
    val creadoPorId: String,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "''") val conclusion: String = "",
    @ColumnInfo(defaultValue = "''") val agudezaVisualDerecha: String = "",
    @ColumnInfo(defaultValue = "''") val agudezaVisualIzquierda: String = "",
    @ColumnInfo(defaultValue = "''") val presionIntraocularDerecha: String = "",
    @ColumnInfo(defaultValue = "''") val presionIntraocularIzquierda: String = "",
    @ColumnInfo(defaultValue = "''") val refraccionEsferica: String = "",
    @ColumnInfo(defaultValue = "''") val longitudAxial: String = "",
    @ColumnInfo(defaultValue = "'PENDIENTE'") val sincronizacion: String = "PENDIENTE",
    @ColumnInfo(defaultValue = "''") val detalleSincronizacion: String = "",
    val driveFileId: String? = null
)

@Entity(
    tableName = "documentos_examen",
    foreignKeys = [
        ForeignKey(
            entity = ExamenEntity::class,
            parentColumns = ["id"],
            childColumns = ["examenId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("examenId")]
)
data class DocumentoExamenEntity(
    @PrimaryKey val id: String,
    val examenId: String,
    val nombreOriginal: String,
    val rutaInterna: String,
    val mimeType: String,
    val tamanoBytes: Long,
    val createdAt: Long = System.currentTimeMillis()
)
