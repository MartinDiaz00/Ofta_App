package com.equipo7.oftaapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.repository.PacienteRepository
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorPaciente(
    val id: String = "",
    val rut: String = "",
    val nombres: String = "",
    val apellidos: String = "",
    val fechaNacimiento: String = "",
    val correo: String = "",
    val telefonoPrincipal: String = "",
    val telefonoSecundario: String = "",
    val prevision: String = "Fonasa",
    val errores: Map<String, String> = emptyMap(),
    val errorGeneral: String? = null
) {
    val nombreCompleto: String
        get() = "$nombres $apellidos".trim().replace(Regex("\\s+"), " ")

    val puedeGuardar: Boolean
        get() = validarEditorPaciente(this).isEmpty()
}

internal fun validarEditorPaciente(editor: EditorPaciente): Map<String, String> {
    val errores = linkedMapOf<String, String>()
    Validadores.errorRut(editor.rut)?.let { errores["rut"] = it }
    if (!Validadores.nombrePropioValido(editor.nombres)) {
        errores["nombres"] = "Usa de 2 a 60 caracteres: letras, espacios simples, guion o apóstrofe."
    }
    if (!Validadores.apellidoValido(editor.apellidos)) {
        errores["apellidos"] = "Usa de 2 a 60 caracteres: letras, espacios simples, guion o apóstrofe."
    }
    Validadores.errorFechaNacimiento(editor.fechaNacimiento)?.let {
        errores["fechaNacimiento"] = it
    }
    if (!Validadores.correoOpcionalValido(editor.correo.trim())) {
        errores["correo"] = "Ingresa un correo electrónico válido."
    }
    if (!Validadores.telefonoOpcionalValido(editor.telefonoPrincipal)) {
        errores["telefonoPrincipal"] = "Usa un celular chileno: +56 9 seguido de 8 dígitos."
    }
    if (!Validadores.telefonoOpcionalValido(editor.telefonoSecundario)) {
        errores["telefonoSecundario"] = "Usa un celular chileno: +56 9 seguido de 8 dígitos."
    }
    if (!Validadores.previsionValida(editor.prevision)) {
        errores["prevision"] = "Selecciona una previsión."
    }
    return errores
}

data class PacientesUiState(
    val cargando: Boolean = true,
    val pacientes: List<Paciente> = emptyList(),
    val busqueda: String = "",
    val editor: EditorPaciente? = null,
    val guardando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
) {
    val pacientesFiltrados: List<Paciente>
        get() = pacientes.filter { paciente ->
            com.equipo7.oftaapp.util.Busqueda.coincide(paciente.nombreCompleto, busqueda) ||
                com.equipo7.oftaapp.util.Busqueda.coincide(paciente.rut, busqueda) ||
                com.equipo7.oftaapp.util.Busqueda.coincide(paciente.telefonoPrincipal, busqueda)
        }
}

class PacientesViewModel(
    private val pacienteRepository: PacienteRepository,
    private val usuario: Usuario
) : ViewModel() {
    private val _uiState = MutableStateFlow(PacientesUiState())
    val uiState: StateFlow<PacientesUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            pacienteRepository.observarTodos()
                .catch {
                    _uiState.update {
                        it.copy(cargando = false, error = "No se pudieron cargar los pacientes.")
                    }
                }
                .collect { pacientes ->
                    _uiState.update { it.copy(cargando = false, pacientes = pacientes) }
                }
        }
    }

    fun setBusqueda(valor: String) {
        _uiState.update { it.copy(busqueda = valor) }
    }

    fun abrirNuevo() {
        if (!usuario.rol.puedeGestionarPacientes()) return
        _uiState.update { it.copy(editor = EditorPaciente()) }
    }

    fun abrirEditar(paciente: Paciente) {
        if (!usuario.rol.puedeGestionarPacientes()) return
        _uiState.update {
            it.copy(
                editor = EditorPaciente(
                    id = paciente.id,
                    rut = paciente.rut,
                    nombres = paciente.nombresEfectivos,
                    apellidos = paciente.apellidosEfectivos,
                    fechaNacimiento = Fechas.aVisible(paciente.fechaNacimiento),
                    correo = paciente.correo,
                    telefonoPrincipal = paciente.telefonoPrincipal,
                    telefonoSecundario = paciente.telefonoSecundario.orEmpty(),
                    prevision = paciente.prevision
                )
            )
        }
    }

    fun cerrarEditor() {
        if (_uiState.value.guardando) return
        _uiState.update { it.copy(editor = null) }
    }

    fun actualizarEditor(transformacion: (EditorPaciente) -> EditorPaciente) {
        _uiState.update { estado ->
            val editor = estado.editor ?: return@update estado
            val actualizado = transformacion(editor)
            estado.copy(
                editor = actualizado.copy(
                    errores = validarEditorPaciente(actualizado),
                    errorGeneral = null
                )
            )
        }
    }

    fun guardar() {
        if (!usuario.rol.puedeGestionarPacientes()) return
        val estado = _uiState.value
        val editor = estado.editor ?: return
        if (estado.guardando) return

        val errores = validarEditorPaciente(editor)
        val rut = Validadores.rutFormateado(editor.rut)
        val fechaIso = Fechas.aIso(editor.fechaNacimiento)
        val correo = editor.correo.trim()
        val telefono = editor.telefonoPrincipal.trim()
        val telefonoSecundario = editor.telefonoSecundario.trim()
        val prevision = editor.prevision.trim()

        if (errores.isNotEmpty()) {
            _uiState.update { it.copy(editor = editor.copy(errores = errores)) }
            return
        }

        _uiState.update { it.copy(guardando = true, editor = editor.copy(errores = emptyMap())) }
        viewModelScope.launch {
            val paciente = Paciente(
                id = editor.id,
                rut = rut,
                nombreCompleto = editor.nombreCompleto.trim().replace(Regex("\\s+"), " "),
                fechaNacimiento = fechaIso.orEmpty(),
                correo = correo,
                telefonoPrincipal = Validadores.telefonoNormalizado(telefono),
                telefonoSecundario = telefonoSecundario.ifBlank { null }?.let { Validadores.telefonoNormalizado(it) },
                prevision = prevision,
                nombres = editor.nombres.trim().replace(Regex("\\s+"), " "),
                apellidos = editor.apellidos.trim().replace(Regex("\\s+"), " ")
            )
            pacienteRepository.guardar(paciente)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            editor = null,
                            mensaje = "Paciente guardado correctamente."
                        )
                    }
                }
                .onFailure { fallo ->
                    _uiState.update {
                        it.copy(
                            guardando = false,
                            editor = editor.copy(
                                errorGeneral = fallo.message ?: "No se pudo guardar el paciente."
                            )
                        )
                    }
                }
        }
    }

    fun mensajeAtendido() {
        _uiState.update { it.copy(mensaje = null) }
    }
}
