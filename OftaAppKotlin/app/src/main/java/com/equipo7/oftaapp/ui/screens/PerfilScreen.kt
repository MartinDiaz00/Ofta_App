package com.equipo7.oftaapp.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.BuildConfig
import com.equipo7.oftaapp.model.ModoDaltonismo
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.network.ExternaRemoteService
import com.equipo7.oftaapp.network.FhirNetworkModule
import com.equipo7.oftaapp.network.FhirRemoteService
import com.equipo7.oftaapp.network.googledrive.EstadoGoogleDrive
import com.equipo7.oftaapp.repository.GoogleDriveRepository
import com.equipo7.oftaapp.ui.components.AvatarIniciales
import com.equipo7.oftaapp.ui.components.BotonGradiente
import com.equipo7.oftaapp.ui.components.EncabezadoSeccion
import com.equipo7.oftaapp.ui.components.HeroDegradado
import com.equipo7.oftaapp.ui.components.Pildora
import com.equipo7.oftaapp.ui.theme.AzulIris
import com.equipo7.oftaapp.ui.theme.AmbarOfta
import com.equipo7.oftaapp.ui.theme.AmbarSuave
import com.equipo7.oftaapp.ui.theme.BordeClinico
import com.equipo7.oftaapp.ui.theme.DegradadoCoral
import com.equipo7.oftaapp.ui.theme.DegradadoIris
import com.equipo7.oftaapp.ui.theme.DegradadoMenta
import com.equipo7.oftaapp.ui.theme.DegradadoPrincipal
import com.equipo7.oftaapp.ui.theme.DegradadoVioleta
import com.equipo7.oftaapp.ui.theme.DivisorSuave
import com.equipo7.oftaapp.ui.theme.ErrorFormulario
import com.equipo7.oftaapp.ui.theme.TarjetaBlanca
import com.equipo7.oftaapp.ui.theme.TextoPrincipal
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.util.PermisoRedLocal
import kotlinx.coroutines.launch

@Composable
fun PerfilScreen(
    usuario: Usuario,
    textoGrande: Boolean,
    onCambiarTextoGrande: (Boolean) -> Unit,
    modoDaltonismo: ModoDaltonismo,
    onCambiarModoDaltonismo: (ModoDaltonismo) -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier,
    googleDriveRepository: GoogleDriveRepository? = null,
    onCancelarRespaldosDrive: () -> Unit = {},
    onMensaje: (String) -> Unit = {},
    fhirRemoteService: FhirRemoteService? = null,
    externaRemoteService: ExternaRemoteService? = null,
    onReintentarSincronizacion: (() -> Unit)? = null,
    permisoRedLocalConcedido: Boolean = true,
    onSolicitarPermisoRedLocal: () -> Unit = {}
) {
    val contexto = LocalContext.current
    var confirmarSalida by remember { mutableStateOf(false) }
    var probandoFhir by remember { mutableStateOf(false) }
    var resultadoFhir by remember { mutableStateOf<String?>(null) }
    var detalleFhir by remember { mutableStateOf<String?>(null) }
    var consultandoExterna by remember { mutableStateOf(false) }
    var resultadoExterna by remember { mutableStateOf<String?>(null) }
    var nombresExternos by remember { mutableStateOf<List<String>>(emptyList()) }
    var estadoGoogleDrive by remember { mutableStateOf<EstadoGoogleDrive?>(null) }
    var conectandoGoogleDrive by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val launcherGoogleDrive = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { resultado ->
        val repositorio = googleDriveRepository
        if (repositorio != null) {
            scope.launch {
                repositorio.completarConexion(resultado.data).onSuccess {
                    estadoGoogleDrive = repositorio.estado()
                    onMensaje("Google Drive conectado correctamente.")
                }.onFailure { fallo ->
                    onMensaje(fallo.message ?: "No se pudo conectar Google Drive.")
                }
                conectandoGoogleDrive = false
            }
        }
    }

    LaunchedEffect(googleDriveRepository) {
        estadoGoogleDrive = googleDriveRepository?.estado()
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            containerColor = TarjetaBlanca,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Cerrar sesión",
                    fontWeight = FontWeight.Bold,
                    color = TextoPrincipal
                )
            },
            text = {
                Text(
                    text = "Volverás a la pantalla de inicio de sesión. Los datos locales se conservarán.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarSalida = false
                        onCerrarSesion()
                    }
                ) {
                    Text(text = "Cerrar sesión", color = ErrorFormulario, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) {
                    Text(text = "Cancelar", color = TextoSecundario)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroDegradado(colores = DegradadoPrincipal) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .background(Color.White.copy(alpha = 0.20f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarIniciales(
                            nombre = usuario.nombreCompleto,
                            tamano = 70.dp,
                            colores = DegradadoVioleta
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = usuario.nombreCompleto,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "@${usuario.usuario}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Pildora(
                        texto = usuario.rol.nombreMostrar,
                        color = Color.White,
                        icono = Icons.Filled.Person
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = usuario.correo,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.CheckCircle,
                        titulo = "Permisos del rol",
                        color = DegradadoMenta.first()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    permisos(usuario.rol).forEach { permiso ->
                        Row(
                            modifier = Modifier.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(DegradadoMenta.first().copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = DegradadoMenta.first(),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = permiso,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextoPrincipal,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.Person,
                        titulo = "Accesibilidad",
                        color = DegradadoVioleta.last()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Texto grande",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = TextoPrincipal
                            )
                            Text(
                                text = "Aumenta el tamaño del texto en toda la aplicación.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario
                            )
                        }
                        Switch(
                            checked = textoGrande,
                            onCheckedChange = onCambiarTextoGrande,
                            modifier = Modifier.semantics {
                                contentDescription = "Texto grande"
                                stateDescription = if (textoGrande) "Activado" else "Desactivado"
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = DegradadoVioleta.last()
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = DivisorSuave)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "TalkBack",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = TextoPrincipal
                    )
                    Text(
                        text = "Lector de pantalla de Android. Es independiente del texto grande y del modo daltonismo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                contexto.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(text = "Abrir TalkBack y accesibilidad")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.RemoveRedEye,
                        titulo = "Modo daltonismo",
                        color = DegradadoVioleta.first()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Ajusta los colores de toda la aplicación para mejorar el contraste. " +
                            "Es independiente del texto grande y de TalkBack. Los modos son ajustes visuales, no diagnósticos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(modifier = Modifier.selectableGroup()) {
                        ModoDaltonismo.entries.forEach { modo ->
                            FilaModoDaltonismo(
                                modo = modo,
                                seleccionado = modoDaltonismo == modo,
                                onSeleccionar = onCambiarModoDaltonismo
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.Cloud,
                        titulo = "Respaldo en Google Drive",
                        color = AzulIris
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Con Google Drive conectado, al crear o editar un examen, OftaApp crea automáticamente una " +
                            "carpeta con el nombre del paciente y guarda el PDF del examen dentro " +
                            "de ella. Si la carpeta ya existe, se reutiliza.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario
                    )
                    Text(
                        text = "Las carpetas de pacientes y sus informes se guardan dentro de la carpeta principal de Drive configurada para OftaApp.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = DivisorSuave)
                    Spacer(modifier = Modifier.height(10.dp))
                    val estado = estadoGoogleDrive
                    if (estado == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Consultando estado de Google Drive…",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    } else {
                        Text(
                            text = when {
                                estado.conectado -> "Conectado a Google Drive"
                                estado.configurado -> "Google Drive disponible, sin conectar"
                                else -> "Respaldo local activo"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextoPrincipal
                        )
                        Text(
                            text = when {
                                estado.conectado -> "Los informes se suben a tu cuenta de Google."
                                estado.configurado -> "Conecta tu cuenta para subir a la nube. " +
                                    "Mientras tanto, los informes se guardan localmente."
                                else -> "Google Play services no está disponible. " +
                                    "Los informes se guardan en el almacenamiento de la app."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        if (estado.configurado) {
                            Spacer(modifier = Modifier.height(10.dp))
                            if (estado.conectado) {
                                OutlinedButton(
                                    onClick = {
                                        val repositorio = googleDriveRepository
                                        if (repositorio != null) {
                                            onCancelarRespaldosDrive()
                                            scope.launch {
                                                repositorio.desconectar()
                                                estadoGoogleDrive = repositorio.estado()
                                                onMensaje("Google Drive desconectado de este dispositivo.")
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(text = "Desconectar Google Drive")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        val repositorio = googleDriveRepository
                                        if (repositorio != null) {
                                            conectandoGoogleDrive = true
                                            scope.launch {
                                                repositorio.conectar().onSuccess { autorizacion ->
                                                    if (autorizacion == null) {
                                                        estadoGoogleDrive = repositorio.estado()
                                                        onMensaje("Google Drive conectado correctamente.")
                                                        conectandoGoogleDrive = false
                                                    } else {
                                                        runCatching {
                                                            val solicitud = IntentSenderRequest.Builder(
                                                                autorizacion.intentSender
                                                            ).build()
                                                            launcherGoogleDrive.launch(solicitud)
                                                        }.onFailure { fallo ->
                                                            onMensaje(
                                                                fallo.message
                                                                    ?: "No se pudo abrir la autorización de Google."
                                                            )
                                                            conectandoGoogleDrive = false
                                                        }
                                                    }
                                                }.onFailure { fallo ->
                                                    onMensaje(
                                                        fallo.message
                                                            ?: "No se pudo conectar Google Drive."
                                                    )
                                                    conectandoGoogleDrive = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !conectandoGoogleDrive,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (conectandoGoogleDrive) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Esperando autorización…",
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Cloud,
                                            contentDescription = null,
                                            tint = AzulIris
                                        )
                                        Text(
                                            text = "Conectar Google Drive",
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Modo activo: ${estado.modoActivo.etiqueta}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextoSecundario,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.Lock,
                        titulo = "Datos, API y privacidad",
                        color = AzulIris
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "La información operativa se guarda en Room dentro del dispositivo. Los documentos adjuntos se copian al almacenamiento interno y solo se comparten cuando tú lo solicitas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = DivisorSuave)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "La app integra Retrofit para comunicación HTTP y sincroniza recursos FHIR R4 (Patient, DiagnosticReport) con el microservicio HAPI FHIR cuando hay conectividad. Las notificaciones son locales. Datos de demostración académica.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario
                    )
                    if (!permisoRedLocalConcedido) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AmbarSuave)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = AmbarOfta,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Text(
                                        text = "Permiso de red local pendiente",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = TextoPrincipal,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                                Text(
                                    text = "Android 17 bloquea el acceso a la red local hasta que lo permitas. " +
                                        "Sin este permiso la app no puede conectar con el HAPI de la misma Wi-Fi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextoSecundario,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                Row(
                                    modifier = Modifier.padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onSolicitarPermisoRedLocal,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(text = "Permitir acceso")
                                    }
                                    TextButton(onClick = { PermisoRedLocal.abrirAjustes(contexto) }) {
                                        Text(text = "Ajustes", color = VerdeOfta, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    if (fhirRemoteService != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                if (!permisoRedLocalConcedido) {
                                    onSolicitarPermisoRedLocal()
                                } else {
                                    probandoFhir = true
                                    resultadoFhir = null
                                    detalleFhir = null
                                    scope.launch {
                                        val r = fhirRemoteService.verificarConexion()
                                        r.fold(
                                            onSuccess = {
                                                resultadoFhir = it.mensaje
                                                detalleFhir = it.detalle
                                            },
                                            onFailure = {
                                                resultadoFhir = "Error: ${it.message}"
                                                detalleFhir = null
                                            }
                                        )
                                        probandoFhir = false
                                    }
                                }
                            },
                            enabled = !probandoFhir,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (probandoFhir) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, tint = AzulIris)
                            }
                            Text(
                                text = if (probandoFhir) "Probando..." else "Probar conexión API/HAPI FHIR",
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                        Text(
                            text = "Qué hace: verifica el endpoint FHIR y consulta su CapabilityStatement " +
                                "(/metadata) para confirmar que el servidor responde. Al tocarlo se envía " +
                                "una petición HTTP y aquí se muestra el resultado (FHIR OK, versión R4 y " +
                                "cantidad de Patients/DiagnosticReports) o el error de red si el servicio " +
                                "está caído. No modifica ni envía datos clínicos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        Text(
                            text = "Endpoint: ${FhirNetworkModule.baseUrl()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                        resultadoFhir?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (it.startsWith("Error")) ErrorFormulario else VerdeOfta,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        detalleFhir?.let {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario
                            )
                        }
                        if (onReintentarSincronizacion != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onReintentarSincronizacion,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.CloudSync, contentDescription = null, tint = VerdeOfta)
                                Text(
                                    text = "Reintentar sincronización",
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                            Text(
                                text = "Reenvía pacientes y exámenes guardados en el dispositivo al servidor FHIR. " +
                                    "Es seguro: si el dato ya existe se actualiza en vez de duplicarse.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextoSecundario,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, BordeClinico.copy(alpha = 0.55f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.Public,
                        titulo = "API externa integrada",
                        color = DegradadoIris.last()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Además del microservicio propio, la app consume un directorio FHIR R4 público " +
                            "con pacientes sintéticos. Esta API externa es de solo lectura: no guarda ni envía " +
                            "los exámenes de OftApp. Al consultarla verá la respuesta real en pantalla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextoSecundario
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = DivisorSuave)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            consultandoExterna = true
                            resultadoExterna = null
                            nombresExternos = emptyList()
                            scope.launch {
                                val servicio = externaRemoteService
                                if (servicio == null) {
                                    resultadoExterna = "Error: servicio externo no disponible."
                                } else {
                                    servicio.consultarPacientesSinteticos().fold(
                                        onSuccess = {
                                            resultadoExterna = it.mensaje
                                            nombresExternos = it.nombres
                                        },
                                        onFailure = {
                                            resultadoExterna = "Error: ${it.message ?: "sin conexión"}"
                                        }
                                    )
                                }
                                consultandoExterna = false
                            }
                        },
                        enabled = !consultandoExterna && externaRemoteService != null,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (consultandoExterna) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Public, contentDescription = null, tint = DegradadoIris.last())
                        }
                        Text(
                            text = if (consultandoExterna) {
                                "Consultando API externa..."
                            } else {
                                "Consultar API externa (HAPI público)"
                            },
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Text(
                        text = "Endpoint: ${BuildConfig.EXTERNA_BASE_URL} · " +
                            "Retrofit independiente del microservicio · manejo de sin red y 4xx/5xx.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    resultadoExterna?.let { texto ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = texto,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (texto.startsWith("Error")) ErrorFormulario else VerdeOfta,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    nombresExternos.forEach { nombre ->
                        Text(
                            text = "• $nombre",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextoSecundario,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            BotonGradiente(
                texto = "Cerrar sesión",
                onClick = { confirmarSalida = true },
                icono = Icons.Filled.Logout,
                colores = DegradadoCoral
            )
        }

        item {
            Text(
                text = "MVP académico de OftaApp · Datos ficticios · No emite diagnósticos ni reemplaza una evaluación clínica.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun FilaModoDaltonismo(
    modo: ModoDaltonismo,
    seleccionado: Boolean,
    onSeleccionar: (ModoDaltonismo) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = seleccionado,
                onClick = { onSeleccionar(modo) },
                role = Role.RadioButton
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = seleccionado,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = DegradadoVioleta.last(),
                unselectedColor = TextoSecundario
            )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
        ) {
            Text(
                text = modo.etiqueta,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = TextoPrincipal
            )
            Text(
                text = modo.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario
            )
        }
    }
}

private fun permisos(rol: Rol): List<String> = when (rol) {
    Rol.ADMINISTRADOR -> listOf(
        "Gestionar pacientes y usuarios",
        "Registrar y editar exámenes",
        "Validar, observar y entregar exámenes",
        "Eliminar documentos adjuntos",
        "Ver todos los pacientes y exámenes"
    )
    Rol.OFTALMOLOGO -> listOf(
        "Ver todos los pacientes y exámenes",
        "Editar exámenes",
        "Validar, observar y entregar exámenes"
    )
    Rol.TENS -> listOf(
        "Gestionar pacientes",
        "Registrar exámenes pendientes",
        "Editar exámenes pendientes",
        "Ver todos los pacientes y exámenes"
    )
    Rol.PACIENTE -> listOf(
        "Ver solo mis exámenes",
        "Abrir el detalle de mis exámenes",
        "Ajustar tamaño de texto y modo daltonismo"
    )
}
