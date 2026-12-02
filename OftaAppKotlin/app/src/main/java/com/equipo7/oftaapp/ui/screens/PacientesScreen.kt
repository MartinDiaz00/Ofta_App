package com.equipo7.oftaapp.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equipo7.oftaapp.model.Catalogos
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.ui.components.BotonGradiente
import com.equipo7.oftaapp.ui.components.CampoTexto
import com.equipo7.oftaapp.ui.components.EncabezadoSeccion
import com.equipo7.oftaapp.ui.components.EstadoVacio
import com.equipo7.oftaapp.ui.components.HeroDegradado
import com.equipo7.oftaapp.ui.components.PacienteCard
import com.equipo7.oftaapp.ui.components.Pildora
import com.equipo7.oftaapp.ui.components.SelectorCampo
import com.equipo7.oftaapp.ui.components.TextoError
import com.equipo7.oftaapp.ui.theme.BordeClinico
import com.equipo7.oftaapp.ui.theme.DegradadoVioleta
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.util.Validadores
import com.equipo7.oftaapp.viewmodel.EditorPaciente
import com.equipo7.oftaapp.viewmodel.PacientesUiState
import java.time.LocalDate

@Composable
fun PacientesScreen(
    uiState: PacientesUiState,
    usuario: Usuario,
    onBusqueda: (String) -> Unit,
    onNuevo: () -> Unit,
    onEditar: (Paciente) -> Unit,
    onAbrirFicha: (String) -> Unit,
    onActualizarEditor: ((EditorPaciente) -> EditorPaciente) -> Unit,
    onGuardar: () -> Unit,
    onCerrarEditor: () -> Unit,
    onMensaje: (String) -> Unit,
    onMensajeAtendido: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            onMensaje(it)
            onMensajeAtendido()
        }
    }

    if (usuario.rol == Rol.PACIENTE) {
        EstadoVacio(
            titulo = "Acceso restringido",
            detalle = "La gestión de pacientes está disponible para TENS, oftalmólogos y administradores.",
            modifier = modifier.fillMaxSize()
        )
        return
    }

    uiState.editor?.let { editor ->
        EditorPacienteDialog(
            editor = editor,
            guardando = uiState.guardando,
            onActualizar = onActualizarEditor,
            onGuardar = onGuardar,
            onCerrar = onCerrarEditor
        )
    }

    if (uiState.cargando) {
        Column(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(color = VerdeOfta)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (uiState.error != null) {
            item { TextoError(uiState.error) }
        }

        item {
            HeroDegradado(colores = DegradadoVioleta) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Directorio de pacientes",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = "${uiState.pacientes.size} fichas registradas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = uiState.busqueda,
                onValueChange = onBusqueda,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Buscar por nombre, RUT o teléfono") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null, tint = VerdeOfta)
                },
                trailingIcon = {
                    if (uiState.busqueda.isNotBlank()) {
                        IconButton(onClick = { onBusqueda("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = "Limpiar búsqueda"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VerdeOfta,
                    unfocusedBorderColor = BordeClinico,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    cursorColor = VerdeOfta
                )
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EncabezadoSeccion(
                    icono = Icons.Filled.People,
                    titulo = "Pacientes registrados",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Pildora(
                    texto = uiState.pacientes.size.toString(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        val filtrados = uiState.pacientesFiltrados

        if (filtrados.isEmpty()) {
            item {
                EstadoVacio(
                    titulo = if (uiState.pacientes.isEmpty()) "Sin pacientes" else "Sin resultados",
                    detalle = if (uiState.pacientes.isEmpty()) {
                        if (usuario.rol.puedeGestionarPacientes()) {
                            "Usa el botón + para registrar el primer paciente."
                        } else {
                            "No hay pacientes registrados."
                        }
                    } else {
                        "Prueba con otro nombre, RUT o teléfono."
                    }
                )
            }
        } else {
            items(filtrados, key = Paciente::id) { paciente ->
                PacienteCard(
                    paciente = paciente,
                    onClick = { onAbrirFicha(paciente.id) },
                    onEditar = if (usuario.rol.puedeGestionarPacientes()) {
                        { onEditar(paciente) }
                    } else {
                        null
                    }
                )
            }
        }

        item {
            Text(
                text = "Los datos de los pacientes son ficticios y se almacenan localmente.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.padding(top = 6.dp, bottom = 70.dp)
            )
        }
    }
}

@Composable
private fun EditorPacienteDialog(
    editor: EditorPaciente,
    guardando: Boolean,
    onActualizar: ((EditorPaciente) -> EditorPaciente) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit
) {
    val contexto = LocalContext.current
    val fecha = Fechas.parseVisible(editor.fechaNacimiento) ?: LocalDate.of(1990, 1, 1)

    Dialog(
        onDismissRequest = { if (!guardando) onCerrar() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(16.dp)
                .imePadding(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (editor.id.isBlank()) "Nuevo paciente" else "Editar paciente",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onCerrar, enabled = !guardando) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Cerrar")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (editor.errorGeneral != null) {
                    TextoError(editor.errorGeneral)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                var rutField by remember(editor.id) {
                    mutableStateOf(TextFieldValue(editor.rut, TextRange(editor.rut.length)))
                }
                // Sincroniza si el valor cambia externamente (ej. al abrir/cargar editor)
                if (rutField.text != editor.rut) {
                    rutField = rutField.copy(text = editor.rut, selection = TextRange(editor.rut.length))
                }
                OutlinedTextField(
                    value = rutField,
                    onValueChange = { input ->
                        val limpioAntesCursor = input.text
                            .take(input.selection.start.coerceIn(0, input.text.length))
                            .count { it.isDigit() || it.equals('k', true) || it == 'K' }
                        val formateado = Validadores.formatearRutMientrasEscribe(input.text)
                        var conteo = 0
                        var nuevaPos = formateado.length
                        for (i in formateado.indices) {
                            if (formateado[i].isDigit() || formateado[i] == 'K') conteo++
                            if (conteo >= limpioAntesCursor) {
                                nuevaPos = i + 1
                                break
                            }
                        }
                        if (limpioAntesCursor == 0) nuevaPos = 0
                        rutField = TextFieldValue(formateado, TextRange(nuevaPos.coerceIn(0, formateado.length)))
                        onActualizar { it.copy(rut = formateado) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("RUT") },
                    placeholder = { Text("12.345.678-9") },
                    isError = editor.errores["rut"] != null,
                    supportingText = editor.errores["rut"]?.let { { Text(it) } },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    enabled = !guardando,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VerdeOfta,
                        unfocusedBorderColor = BordeClinico,
                        focusedLabelColor = VerdeOfta,
                        cursorColor = VerdeOfta
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                CampoTexto(
                    etiqueta = "Nombres",
                    valor = editor.nombres,
                    onValorCambiado = { valor ->
                        onActualizar { it.copy(nombres = valor) }
                    },
                    error = editor.errores["nombres"],
                    habilitado = !guardando
                )
                Spacer(modifier = Modifier.height(8.dp))
                CampoTexto(
                    etiqueta = "Apellidos",
                    valor = editor.apellidos,
                    onValorCambiado = { valor ->
                        onActualizar { it.copy(apellidos = valor) }
                    },
                    error = editor.errores["apellidos"],
                    habilitado = !guardando
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Fecha de nacimiento",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextoSecundario
                )
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = {
                        DatePickerDialog(
                            contexto,
                            { _, anio, mes, dia ->
                                val elegida = LocalDate.of(anio, mes + 1, dia)
                                onActualizar { it.copy(fechaNacimiento = elegida.format(Fechas.formatoVisible)) }
                            },
                            fecha.year,
                            fecha.monthValue - 1,
                            fecha.dayOfMonth
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !guardando,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null
                    )
                    Text(
                        text = editor.fechaNacimiento.ifBlank { "Seleccionar fecha" },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                editor.errores["fechaNacimiento"]?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                CampoTexto(
                    etiqueta = "Correo electrónico",
                    valor = editor.correo,
                    onValorCambiado = { valor ->
                        onActualizar { it.copy(correo = valor) }
                    },
                    tipoTeclado = KeyboardType.Email,
                    error = editor.errores["correo"]
                )
                Spacer(modifier = Modifier.height(8.dp))
                CampoTexto(
                    etiqueta = "Teléfono principal",
                    valor = editor.telefonoPrincipal,
                    onValorCambiado = { valor ->
                        onActualizar { it.copy(telefonoPrincipal = valor) }
                    },
                    placeholder = "+56 9 1234 5678",
                    tipoTeclado = KeyboardType.Phone,
                    error = editor.errores["telefonoPrincipal"]
                )
                Spacer(modifier = Modifier.height(8.dp))
                CampoTexto(
                    etiqueta = "Teléfono secundario (opcional)",
                    valor = editor.telefonoSecundario,
                    onValorCambiado = { valor ->
                        onActualizar { it.copy(telefonoSecundario = valor) }
                    },
                    tipoTeclado = KeyboardType.Phone,
                    error = editor.errores["telefonoSecundario"]
                )
                Spacer(modifier = Modifier.height(8.dp))
                SelectorCampo(
                    etiqueta = "Previsión",
                    valor = editor.prevision,
                    opciones = Catalogos.previsiones,
                    etiquetaOpcion = { it },
                    onSeleccionar = { valor ->
                        onActualizar { it.copy(prevision = valor) }
                    },
                    habilitado = !guardando
                )

                Spacer(modifier = Modifier.height(18.dp))
                BotonGradiente(
                    texto = "Guardar paciente",
                    onClick = onGuardar,
                    icono = Icons.Filled.People,
                    habilitado = !guardando && editor.puedeGuardar,
                    cargando = guardando,
                    colores = DegradadoVioleta
                )
                TextButton(
                    onClick = onCerrar,
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(text = "Cancelar", color = TextoSecundario)
                }
            }
        }
    }
}
