package com.equipo7.oftaapp.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.ModoDaltonismo
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.ui.components.SelectorCampo
import com.equipo7.oftaapp.viewmodel.PerfilUiState

@Composable
fun PerfilScreen(
    usuario: Usuario,
    uiState: PerfilUiState,
    onCambiarTextoGrande: (Boolean) -> Unit,
    onCambiarAltoContraste: (Boolean) -> Unit,
    onCambiarModoDaltonismo: (ModoDaltonismo) -> Unit,
    onConectarDrive: (Activity) -> Unit,
    onCompletarDrive: (Intent?) -> Unit,
    onConsumirAutorizacion: () -> Unit,
    onDesconectarDrive: () -> Unit,
    onCerrarSesion: () -> Unit,
    onMensajeAtendido: () -> Unit,
    onMensaje: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val contexto = LocalContext.current
    val actividad = contexto.encontrarActividad()
    var confirmarSalida by remember { mutableStateOf(false) }
    val launcherDrive = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { resultado ->
        onCompletarDrive(resultado.data)
    }

    LaunchedEffect(uiState.autorizacionPendiente) {
        val pendiente = uiState.autorizacionPendiente
        if (pendiente != null) {
            onConsumirAutorizacion()
            runCatching { launcherDrive.launch(IntentSenderRequest.Builder(pendiente.intentSender).build()) }
                .onFailure { onMensaje("No se pudo abrir la autorización de Google.") }
        }
    }
    LaunchedEffect(uiState.mensaje) {
        uiState.mensaje?.let {
            onMensaje(it)
            onMensajeAtendido()
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("Cerrar sesión") },
            text = { Text("Volverás a la pantalla de inicio de sesión. Los datos locales se conservarán.") },
            confirmButton = {
                Button(
                    onClick = { confirmarSalida = false; onCerrarSesion() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Cerrar sesión") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancelar")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SeccionPerfil("Datos personales") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = "Perfil de ${usuario.nombreCompleto}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(usuario.nombreCompleto, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("@${usuario.usuario}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Correo electrónico: ${usuario.correo.ifBlank { "No registrado" }}", style = MaterialTheme.typography.bodyMedium)
            }
        }

        item {
            SeccionPerfil("Rol y permisos") {
                Text(usuario.rol.nombreMostrar, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(usuario.rol.descripcion, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                permisos(usuario.rol).forEach { permiso ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(permiso, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            SeccionPerfil("Accesibilidad") {
                Interruptor(
                    titulo = "Alto contraste",
                    descripcion = "Aumenta el contraste en tema claro y oscuro.",
                    activo = uiState.altoContraste,
                    onCambiar = onCambiarAltoContraste
                )
                Interruptor(
                    titulo = "Texto grande",
                    descripcion = "Aumenta la tipografía de toda la aplicación.",
                    activo = uiState.textoGrande,
                    onCambiar = onCambiarTextoGrande
                )
                Spacer(Modifier.height(8.dp))
                SelectorCampo(
                    etiqueta = "Simulación de daltonismo",
                    valor = uiState.modoDaltonismo.etiqueta,
                    opciones = ModoDaltonismo.entries,
                    etiquetaOpcion = { it.etiqueta },
                    onSeleccionar = onCambiarModoDaltonismo
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { runCatching { contexto.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("Abrir configuración de accesibilidad") }
            }
        }

        item {
            SeccionPerfil("Cuenta") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Cloud, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Google Drive", fontWeight = FontWeight.SemiBold)
                        Text(
                            uiState.drive?.modoActivo?.etiqueta ?: "Consultando estado…",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (uiState.drive?.detalle?.isNotBlank() == true) {
                            Text(uiState.drive.detalle, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (uiState.drive?.conectado == true) {
                    OutlinedButton(
                        onClick = onDesconectarDrive,
                        enabled = !uiState.procesandoDrive,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) { Text("Desconectar Google Drive") }
                } else {
                    Button(
                        onClick = { actividad?.let(onConectarDrive) },
                        enabled = uiState.drive?.configurado == true && !uiState.procesandoDrive && actividad != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Text(if (uiState.procesandoDrive) "Esperando autorización…" else "Conectar Google Drive", modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Los informes PDF solo se envían a la carpeta autorizada Ofta App en el Drive del titular. FHIR es una sincronización clínica separada si está configurado.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { confirmarSalida = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Text("Cerrar sesión", modifier = Modifier.padding(start = 8.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Datos ficticios, solo para demostración.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        item {
            Text(
                "Ofta App · MG Ingeniería",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SeccionPerfil(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth()) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp).semantics { heading() }
            )
            contenido()
        }
    }
}

@Composable
private fun Interruptor(titulo: String, descripcion: String, activo: Boolean, onCambiar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, fontWeight = FontWeight.SemiBold)
            Text(descripcion, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = activo,
            onCheckedChange = onCambiar,
            modifier = Modifier.semantics {
                contentDescription = titulo
                stateDescription = if (activo) "Activado" else "Desactivado"
            }
        )
    }
}

private fun permisos(rol: Rol): List<String> = when (rol) {
    Rol.ADMINISTRADOR -> listOf("Gestionar pacientes y usuarios", "Registrar y editar exámenes", "Validar, observar y entregar", "Eliminar documentos", "Ver todos los pacientes")
    Rol.OFTALMOLOGO -> listOf("Gestionar pacientes", "Ver todos los pacientes y exámenes", "Editar exámenes", "Validar, observar y entregar")
    Rol.TENS -> listOf("Gestionar pacientes", "Registrar exámenes pendientes", "Editar exámenes pendientes u observados", "Devolver un examen observado a pendiente", "Eliminar documentos", "Ver todos los pacientes")
    Rol.PACIENTE -> listOf("Ver solo mis exámenes", "Abrir el detalle de mis exámenes", "Ajustar accesibilidad")
}

private tailrec fun Context.encontrarActividad(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.encontrarActividad()
    else -> null
}
