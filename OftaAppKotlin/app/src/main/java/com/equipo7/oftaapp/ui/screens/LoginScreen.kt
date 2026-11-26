package com.equipo7.oftaapp.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.R
import com.equipo7.oftaapp.ui.components.AvatarIniciales
import com.equipo7.oftaapp.ui.components.BotonGradiente
import com.equipo7.oftaapp.ui.components.FondoOftalmologia
import com.equipo7.oftaapp.ui.components.IconosDeBarra
import com.equipo7.oftaapp.ui.components.TarjetaVidrio
import com.equipo7.oftaapp.ui.theme.AzulIris
import com.equipo7.oftaapp.ui.theme.DegradadoIris
import com.equipo7.oftaapp.ui.theme.DegradadoMenta
import com.equipo7.oftaapp.ui.theme.DegradadoAmanecer
import com.equipo7.oftaapp.ui.theme.DegradadoPrincipal
import com.equipo7.oftaapp.ui.theme.DegradadoVioleta
import com.equipo7.oftaapp.ui.theme.ErrorFormulario
import com.equipo7.oftaapp.ui.theme.TarjetaBlanca
import com.equipo7.oftaapp.ui.theme.TextoPrincipal
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.ui.theme.VerdeOftaClaro

private data class CuentaDemo(
    val usuario: String,
    val nombre: String,
    val rol: String
)

private val cuentasDemo = listOf(
    CuentaDemo("admin.ofta", "Administrador Ofta", "Administrador"),
    CuentaDemo("dra.fernandez", "Dra. Valentina Fernández", "Oftalmóloga"),
    CuentaDemo("dr.silva", "Dr. Roberto Silva", "Oftalmólogo"),
    CuentaDemo("tens.martinez", "TENS Camila Martínez", "TENS"),
    CuentaDemo("tens.rojas", "TENS Diego Rojas", "TENS"),
    CuentaDemo("paciente.demo", "Camila Rojas", "Paciente")
)

@Composable
fun LoginScreen(
    error: String?,
    errores: Map<String, String>,
    preparando: Boolean,
    onIniciarSesion: (usuario: String, contrasena: String) -> Unit,
    onCampoModificado: () -> Unit
) {
    IconosDeBarra(fondoClaro = false, fondoClaroNav = false)

    val contexto = LocalContext.current
    var confirmarSalida by remember { mutableStateOf(false) }
    var mostrarCuentas by remember { mutableStateOf(false) }
    var usuario by remember { mutableStateOf("") }
    var contrasena by remember { mutableStateOf("") }
    var verContrasena by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    BackHandler {
        if (confirmarSalida) confirmarSalida = false else confirmarSalida = true
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            containerColor = TarjetaBlanca,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Salir de OftaApp",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextoPrincipal
                )
            },
            text = {
                Text(
                    text = "¿Quieres salir de la aplicación?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextoSecundario
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarSalida = false
                        (contexto as? Activity)?.finish()
                    }
                ) {
                    Text(text = "Salir", fontWeight = FontWeight.Bold, color = ErrorFormulario)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) {
                    Text(text = "Cancelar", fontWeight = FontWeight.Bold, color = VerdeOfta)
                }
            }
        )
    }

    if (mostrarCuentas) {
        AlertDialog(
            onDismissRequest = { mostrarCuentas = false },
            containerColor = TarjetaBlanca,
            shape = RoundedCornerShape(24.dp),
            title = {
                Column {
                    Text(
                        text = "Cuentas de demostración",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextoPrincipal
                    )
                    Text(
                        text = "Contraseña para todas: 1234",
                        style = MaterialTheme.typography.bodySmall,
                        color = VerdeOfta
                    )
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Toca una cuenta para completar el formulario.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    cuentasDemo.forEachIndexed { indice, cuenta ->
                        val colores = listOf(
                            DegradadoPrincipal,
                            DegradadoVioleta,
                            DegradadoIris,
                            DegradadoMenta,
                            DegradadoAmanecer,
                            DegradadoPrincipal
                        )[indice % 6]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .background(
                                    Color(0xFFF6FAFD),
                                    RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarIniciales(
                                nombre = cuenta.nombre,
                                tamano = 38.dp,
                                colores = colores
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cuenta.nombre,
                                    color = TextoPrincipal,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${cuenta.usuario} · ${cuenta.rol}",
                                    color = TextoSecundario,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(
                                onClick = {
                                    usuario = cuenta.usuario
                                    contrasena = "1234"
                                    mostrarCuentas = false
                                    onCampoModificado()
                                }
                            ) {
                                Text(text = "Usar", color = VerdeOfta, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarCuentas = false }) {
                    Text(text = "Cerrar", color = VerdeOfta, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    val intentarIniciarSesion = {
        if (!preparando) {
            focusManager.clearFocus()
            onIniciarSesion(usuario, contrasena)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        FondoOftalmologia(Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(Color.White.copy(alpha = 0.95f), RoundedCornerShape(28.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = "Logo de OftaApp",
                    modifier = Modifier.size(72.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "OFTALMOLOGÍA",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Visión clara, gestión simple",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = VerdeOftaClaro,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Acceso seguro · datos ficticios",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            TarjetaVidrio(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Inicia sesión",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextoPrincipal
                    )
                    Text(
                        text = "Ingresa con tu cuenta institucional",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextoSecundario
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    OutlinedTextField(
                        value = usuario,
                        onValueChange = {
                            usuario = it
                            onCampoModificado()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Usuario") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = VerdeOfta
                            )
                        },
                        isError = errores["usuario"] != null,
                        supportingText = errores["usuario"]?.let { { Text(it) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = TarjetaBlanca,
                            unfocusedContainerColor = TarjetaBlanca,
                            focusedBorderColor = VerdeOfta,
                            unfocusedBorderColor = Color(0xFFD6E4EE),
                            cursorColor = VerdeOfta,
                            focusedLabelColor = VerdeOfta
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = contrasena,
                        onValueChange = {
                            contrasena = it
                            onCampoModificado()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Contraseña") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = AzulIris
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { verContrasena = !verContrasena }) {
                                Icon(
                                    imageVector = if (verContrasena) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (verContrasena) "Ocultar contraseña" else "Mostrar contraseña",
                                    tint = TextoSecundario
                                )
                            }
                        },
                        isError = errores["contrasena"] != null,
                        supportingText = errores["contrasena"]?.let { { Text(it) } },
                        singleLine = true,
                        visualTransformation = if (verContrasena) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { intentarIniciarSesion() }),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = TarjetaBlanca,
                            unfocusedContainerColor = TarjetaBlanca,
                            focusedBorderColor = AzulIris,
                            unfocusedBorderColor = Color(0xFFD6E4EE),
                            cursorColor = AzulIris,
                            focusedLabelColor = AzulIris
                        )
                    )

                    if (!error.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ErrorFormulario.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorFormulario,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    BotonGradiente(
                        texto = "Iniciar sesión",
                        onClick = intentarIniciarSesion,
                        habilitado = !preparando,
                        cargando = preparando,
                        textoCargando = "Preparando datos…",
                        colores = DegradadoPrincipal
                    )

                    TextButton(
                        onClick = { mostrarCuentas = true },
                        enabled = !preparando
                    ) {
                        Text(
                            text = "Ver cuentas demo",
                            style = MaterialTheme.typography.labelLarge,
                            color = AzulIris,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Uso clínico de demostración con datos ficticios. No emite diagnósticos.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.82f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B3A56).copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}
