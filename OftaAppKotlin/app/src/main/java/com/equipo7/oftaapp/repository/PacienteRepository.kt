package com.equipo7.oftaapp.repository

import androidx.room.withTransaction
import com.equipo7.oftaapp.data.local.AppDatabase
import com.equipo7.oftaapp.data.local.aDominio
import com.equipo7.oftaapp.data.local.entity.PacienteEntity
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.network.FhirRemoteService
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.Validadores
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

class PacienteRepository(
    private val database: AppDatabase,
    private val fhirRemoteService: FhirRemoteService? = null
) {
    fun observarTodos(): Flow<List<Paciente>> =
        database.pacienteDao().observarTodos().map { pacientes ->
            pacientes.map { it.aDominio() }
        }

    fun observarPorId(id: String): Flow<Paciente?> =
        database.pacienteDao().observarPorId(id).map { it?.aDominio() }

    suspend fun obtenerPorId(id: String): Paciente? =
        database.pacienteDao().obtenerPorId(id)?.aDominio()

    suspend fun contar(): Int = database.pacienteDao().contar()

    suspend fun guardar(paciente: Paciente): Result<String> = runCatching {
        val nombres = paciente.nombresEfectivos.trim().replace(Regex("\\s+"), " ")
        val apellidos = paciente.apellidosEfectivos.trim().replace(Regex("\\s+"), " ")
        val rut = Validadores.rutFormateado(paciente.rut)
        val fecha = paciente.fechaNacimiento.trim()
        val fechaIso = Fechas.aIso(fecha) ?: fecha
        val correo = paciente.correo.trim()
        val telefono = Validadores.telefonoNormalizado(paciente.telefonoPrincipal)
        val telefonoSecundario = paciente.telefonoSecundario?.trim()?.takeIf { it.isNotBlank() }
            ?.let(Validadores::telefonoNormalizado)
        val prevision = paciente.prevision.trim()
        val nombre = listOf(nombres, apellidos).joinToString(" ")

        require(Validadores.rutValido(rut)) { Validadores.errorRut(rut).orEmpty() }
        require(
            paciente.nombreCompleto.trim().split(Regex("\\s+")).size >= 2 ||
                !paciente.nombres.isNullOrBlank() && !paciente.apellidos.isNullOrBlank()
        ) { "Nombres y apellidos son obligatorios." }
        require(Validadores.nombrePropioValido(nombres)) {
            "Los nombres deben tener entre 2 y 60 caracteres y usar solo letras y separadores válidos."
        }
        require(Validadores.apellidoValido(apellidos)) {
            "Los apellidos deben tener entre 2 y 60 caracteres y usar solo letras y separadores válidos."
        }
        val errorNacimiento = Validadores.errorFechaNacimiento(Fechas.aVisible(fechaIso))
        require(Fechas.parseIso(fechaIso) != null && errorNacimiento == null) {
            errorNacimiento ?: "La fecha de nacimiento no es válida."
        }
        require(Validadores.correoOpcionalValido(correo)) { "Ingresa un correo electrónico válido." }
        require(Validadores.telefonoOpcionalValido(telefono)) {
            "El teléfono debe usar el formato chileno +56 9 seguido de 8 dígitos."
        }
        require(telefonoSecundario == null || Validadores.telefonoOpcionalValido(telefonoSecundario)) {
            "El teléfono secundario debe usar el formato chileno +56 9 seguido de 8 dígitos."
        }
        require(Validadores.previsionValida(prevision)) { "La previsión es obligatoria." }

        val idNuevo = paciente.id.isBlank()
        val id = paciente.id.ifBlank { "pac-${UUID.randomUUID()}" }
        if (database.pacienteDao().existeRut(rut, if (idNuevo) "" else id)) {
            error("Ya existe un paciente registrado con ese RUT.")
        }

        val entity = PacienteEntity(
            id = id,
            rut = rut,
            nombreCompleto = nombre,
            fechaNacimiento = fechaIso,
            correo = correo,
            telefonoPrincipal = telefono,
            telefonoSecundario = telefonoSecundario,
            prevision = prevision,
            activo = true,
            nombres = nombres,
            apellidos = apellidos
        )
        database.withTransaction {
            if (idNuevo) {
                database.pacienteDao().insertar(entity)
            } else {
                database.pacienteDao().actualizar(entity)
            }
        }
        fhirRemoteService?.sincronizarPaciente(entity.aDominio())
        id
    }

    /** Reintenta pacientes locales hacia FHIR; no afecta el guardado local. */
    suspend fun sincronizarPendentes(): Result<Int> = runCatching {
        val servicio = fhirRemoteService ?: return@runCatching 0
        val pacientes = database.pacienteDao().observarTodos().first().map { it.aDominio() }
        pacientes.forEach { paciente ->
            servicio.sincronizarPaciente(paciente).getOrThrow()
        }
        pacientes.size
    }
}
