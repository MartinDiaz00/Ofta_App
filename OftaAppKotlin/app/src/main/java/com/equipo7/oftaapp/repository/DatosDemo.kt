package com.equipo7.oftaapp.repository

import android.content.Context
import androidx.room.withTransaction
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.entity.DocumentoExamenEntity
import com.equipo7.oftaapp.data.local.entity.ExamenEntity
import com.equipo7.oftaapp.data.local.entity.PacienteEntity
import com.equipo7.oftaapp.data.local.entity.UsuarioEntity
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.PdfReport
import com.equipo7.oftaapp.util.RutChileno
import com.equipo7.oftaapp.util.Seguridad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.random.Random

class DatosDemo(
    private val database: AppDatabase,
    private val context: Context
) {
    private val mutex = Mutex()

    suspend fun inicializar() {
        mutex.withLock {
            if (database.usuarioDao().contar() > 0) return
            withContext(Dispatchers.IO) { crearDatos() }
        }
    }

    private suspend fun crearDatos() {
        val pacientes = pacientesDemo()
        val usuarios = usuariosDemo(pacientes)
        val fechaBase = LocalDate.now()
        val tipos = listOf(
            "Agudeza visual",
            "Campimetría computarizada",
            "Topografía corneal",
            "Tonometría de aplanación",
            "OCT",
            "Fondo de ojo"
        )
        val profesionales = listOf("Dra. Valentina Fernández", "Dr. Roberto Silva")
        val sucursales = listOf("Puerto Montt", "Santiago", "Valdivia")
        val ojos = listOf("Derecho", "Izquierdo", "Ambos")
        val estados = listOf(
            EstadoExamen.ENTREGADO,
            EstadoExamen.VALIDADO,
            EstadoExamen.PENDIENTE,
            EstadoExamen.OBSERVADO,
            EstadoExamen.ENTREGADO,
            EstadoExamen.VALIDADO,
            EstadoExamen.PENDIENTE,
            EstadoExamen.VALIDADO,
            EstadoExamen.ENTREGADO,
            EstadoExamen.OBSERVADO,
            EstadoExamen.VALIDADO,
            EstadoExamen.PENDIENTE,
            EstadoExamen.ENTREGADO,
            EstadoExamen.VALIDADO,
            EstadoExamen.OBSERVADO,
            EstadoExamen.ENTREGADO,
            EstadoExamen.PENDIENTE,
            EstadoExamen.VALIDADO
        )

        fun observacionDe(estado: EstadoExamen): String = when (estado) {
            EstadoExamen.PENDIENTE ->
                "Examen registrado y pendiente de revisión clínica."
            EstadoExamen.VALIDADO ->
                "Informe revisado. Se recomienda control según indicación."
            EstadoExamen.OBSERVADO ->
                "Se solicita repetir el examen por calidad de imagen insuficiente."
            EstadoExamen.ENTREGADO ->
                "Informe revisado y entregado al paciente."
        }

        // Exámenes sintéticos para el resto de pacientes (no incluye al paciente demo).
        val pool = pacientes.filter { it.id != "pac-001" }.ifEmpty { pacientes }
        val examenesBase = estados.mapIndexed { indice, estado ->
            val numero = indice + 1
            val paciente = pool[indice % pool.size]
            val fecha = fechaBase.minusDays((indice * 3L) + 2L)
            ExamenDemo(
                entity = ExamenEntity(
                    id = "exa-%03d".format(numero),
                    pacienteId = paciente.id,
                    tipoExamen = tipos[indice % tipos.size],
                    fecha = fecha.toString(),
                    hora = "%02d:%02d".format(9 + indice % 7, (indice % 2) * 30),
                    sucursal = sucursales[indice % sucursales.size],
                    profesional = profesionales[indice % profesionales.size],
                    ojoEvaluado = ojos[indice % ojos.size],
                    estado = estado.name,
                    observaciones = observacionDe(estado),
                    creadoPorId = "usr-tens-1",
                    createdAt = System.currentTimeMillis() - ((indice * 3L) + 2L) * 86_400_000L,
                    updatedAt = System.currentTimeMillis() - (indice * 3L + 1L) * 86_400_000L
                ),
                paciente = paciente,
                estado = estado
            )
        }

        // El paciente demo (rol PACIENTE) tiene EXACTAMENTE 3 exámenes con resultados distintos:
        // Validado + Pendiente (en espera) + Observado. Sin tocar a los demás.
        val pac001 = pacientes.first { it.id == "pac-001" }
        fun examenPac001(id: String, estado: EstadoExamen, tipo: String, diasAtras: Long, hora: String, ojo: String) =
            ExamenDemo(
                entity = ExamenEntity(
                    id = id,
                    pacienteId = pac001.id,
                    tipoExamen = tipo,
                    fecha = fechaBase.minusDays(diasAtras).toString(),
                    hora = hora,
                    sucursal = sucursales.first(),
                    profesional = profesionales.first(),
                    ojoEvaluado = ojo,
                    estado = estado.name,
                    observaciones = observacionDe(estado),
                    creadoPorId = "usr-tens-1",
                    createdAt = System.currentTimeMillis() - diasAtras * 86_400_000L,
                    updatedAt = System.currentTimeMillis() - diasAtras * 86_400_000L
                ),
                paciente = pac001,
                estado = estado
            )

        val examenesPac001 = listOf(
            examenPac001("exa-p001-validado", EstadoExamen.VALIDADO, "Fondo de ojo", 21, "10:00", "Ambos"),
            examenPac001("exa-p001-pendiente", EstadoExamen.PENDIENTE, "Tonometría de aplanación", 7, "11:30", "Derecho"),
            examenPac001("exa-p001-observado", EstadoExamen.OBSERVADO, "OCT", 3, "09:15", "Izquierdo")
        )

        val examenes = examenesBase + examenesPac001

        val documentos = examenes.mapNotNull { examen ->
            if (examen.estado == EstadoExamen.PENDIENTE) return@mapNotNull null
            val nombreArchivo = "informe_${examen.entity.id}.pdf"
            val archivo = PdfReport.generarDemo(
                context = context,
                nombreArchivo = nombreArchivo,
                titulo = "Informe de examen oftalmológico",
                lineas = listOf(
                    "Paciente: ${examen.paciente.nombreCompleto}",
                    "RUT: ${examen.paciente.rut}",
                    "Tipo de examen: ${examen.entity.tipoExamen}",
                    "Fecha: ${Fechas.aVisible(examen.entity.fecha)}",
                    "Hora: ${examen.entity.hora}",
                    "Sucursal: ${examen.entity.sucursal}",
                    "Profesional: ${examen.entity.profesional}",
                    "Estado: ${examen.estado.etiqueta}",
                    "",
                    "Observaciones:",
                    examen.entity.observaciones,
                    "",
                    "Datos ficticios, solo para demostración. Documento generado por Ofta App."
                )
            )
            DocumentoExamenEntity(
                id = "doc-${examen.entity.id}",
                examenId = examen.entity.id,
                nombreOriginal = nombreArchivo,
                rutaInterna = "documentos/$nombreArchivo",
                mimeType = "application/pdf",
                tamanoBytes = archivo.length(),
                createdAt = examen.entity.createdAt + 3_600_000L
            )
        }

        database.withTransaction {
            pacientes.forEach { database.pacienteDao().insertar(it) }
            usuarios.forEach { database.usuarioDao().insertar(it) }
            examenes.forEach { database.examenDao().insertar(it.entity) }
            documentos.forEach { database.documentoDao().insertar(it) }
        }
    }

    private fun pacientesDemo(): List<PacienteEntity> {
        val nombres = listOf("Camila", "Matías", "Valentina", "Diego", "Antonia", "Sebastián", "Javiera", "Tomás", "Fernanda", "Martín")
        val apellidos = listOf("Rojas", "González", "Soto", "Herrera", "Muñoz", "Pérez", "Contreras", "Vidal", "Lagos", "Araya")
        val previsiones = listOf("Fonasa", "Isapre", "Particular", "Fonasa")
        val hoy = LocalDate.now()
        return (0 until 10).map { indice ->
            val semilla = indice + 41
            val aleatorio = Random(semilla.toLong())
            val nombre = nombres[indice]
            val apellido = apellidos[(indice * 3 + 1) % apellidos.size]
            val edad = 10 + aleatorio.nextInt(71)
            val nacimiento = hoy.minusYears(edad.toLong()).toString()
            val telefono = telefonoFicticio(semilla + 1)
            paciente(
                id = "pac-%03d".format(indice + 1),
                rut = rutFicticio(semilla),
                nombre = "$nombre $apellido",
                fechaNacimiento = nacimiento,
                correo = "${com.equipo7.oftaapp.util.Busqueda.normalizar(nombre)}.${com.equipo7.oftaapp.util.Busqueda.normalizar(apellido)}@ofta-demo.test",
                telefono = telefono,
                prevision = previsiones[indice % previsiones.size]
            )
        }
    }

    private fun telefonoFicticio(semilla: Int): String {
        val aleatorio = Random(semilla.toLong() * 1_000_003L)
        val prohibidos = setOf("00000000", "11111111", "55555555", "99999999")
        var numero = ""
        do {
            numero = aleatorio.nextInt(100_000_000).toString().padStart(8, '0')
        } while (numero in prohibidos || numero.all { it == numero.first() })
        return "+569$numero"
    }
    private fun usuariosDemo(pacientes: List<PacienteEntity>): List<UsuarioEntity> {
        fun usuario(
            id: String,
            username: String,
            nombre: String,
            correo: String,
            rol: Rol,
            pacienteId: String? = null
        ): UsuarioEntity {
            val salt = Seguridad.nuevoSalt()
            return UsuarioEntity(
                id = id,
                username = username,
                passwordHash = Seguridad.hash("1234", salt),
                passwordSalt = salt,
                nombreCompleto = nombre,
                correo = correo,
                rol = rol.name,
                pacienteId = pacienteId
            )
        }
        // Sesión inicial mínima: 1 Administrador + 1 Oftalmólogo (médico) + 1 TENS + 1 Paciente.
        return listOf(
            usuario(
                "usr-admin", "admin.ofta", "Administrador Ofta",
                "admin@ofta-demo.test", Rol.ADMINISTRADOR
            ),
            usuario(
                "usr-oft-1", "dra.fernandez", "Dra. Valentina Fernández",
                "fernandez@ofta-demo.test", Rol.OFTALMOLOGO
            ),
            usuario(
                "usr-tens-1", "tens.martinez", "TENS Camila Martínez",
                "martinez@ofta-demo.test", Rol.TENS
            ),
            usuario(
                "usr-pac-1", "paciente.demo", pacientes.first { it.id == "pac-001" }.nombreCompleto,
                "paciente.demo@ofta-demo.test", Rol.PACIENTE, "pac-001"
            )
        )
    }

    private fun rutFicticio(semilla: Int): String {
        val aleatorio = Random(semilla.toLong() + 20_261_202L)
        // RUT sintético módulo-11 canónico; cuerpo restringido a 10.000.000..26.000.000 (nunca 50.xxx.xxx-x).
        val cuerpo = (10_000_000 + aleatorio.nextInt(16_000_001)).toString()
        val dv = RutChileno.calcularDv(cuerpo)
        return RutChileno.canonico(cuerpo + dv.toString())
    }

    private fun paciente(
        id: String,
        rut: String,
        nombre: String,
        fechaNacimiento: String,
        correo: String,
        telefono: String,
        prevision: String
    ): PacienteEntity {
        val partes = nombre.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return PacienteEntity(
            id = id,
            rut = rut,
            nombreCompleto = nombre,
            fechaNacimiento = fechaNacimiento,
            correo = correo,
            telefonoPrincipal = telefono,
            prevision = prevision,
            nombres = partes.dropLast(1).joinToString(" ").ifBlank { partes.firstOrNull().orEmpty() },
            apellidos = partes.takeLast(1).joinToString(" ").ifBlank { "Demostración" }
        )
    }

    private data class ExamenDemo(
        val entity: ExamenEntity,
        val paciente: PacienteEntity,
        val estado: EstadoExamen
    )
}

