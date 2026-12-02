package com.equipo7.oftaapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.EstadoExamen
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Rol
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.ui.components.CabeceraBienvenida
import com.equipo7.oftaapp.ui.components.EncabezadoSeccion
import com.equipo7.oftaapp.ui.components.ExamenCard
import com.equipo7.oftaapp.ui.components.EstadoVacio
import com.equipo7.oftaapp.ui.components.ResumenCard
import com.equipo7.oftaapp.ui.components.TextoError
import com.equipo7.oftaapp.ui.theme.DegradadoAmanecer
import com.equipo7.oftaapp.ui.theme.DegradadoAqua
import com.equipo7.oftaapp.ui.theme.DegradadoCoral
import com.equipo7.oftaapp.ui.theme.DegradadoIris
import com.equipo7.oftaapp.ui.theme.DegradadoMenta
import com.equipo7.oftaapp.ui.theme.DegradadoVioleta
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.viewmodel.InicioUiState
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun InicioScreen(
    uiState: InicioUiState,
    usuario: Usuario,
    onExamenClick: (String) -> Unit,
    onVerTodos: () -> Unit,
    onFiltrarEstado: (EstadoExamen?) -> Unit,
    modifier: Modifier = Modifier
) {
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

    val fechaHoy = remember {
        LocalDate.now()
            .format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es-CL")))
            .replaceFirstChar { it.uppercase() }
    }
    val saludo = when (usuario.rol) {
        Rol.PACIENTE -> "Bienvenido a tu espacio de salud visual"
        else -> "Bienvenido de nuevo"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.error != null) {
            item { TextoError(uiState.error) }
        }

        item {
            CabeceraBienvenida(
                saludo = saludo,
                nombre = usuario.nombreCompleto,
                detalle = "${usuario.rol.nombreMostrar} · $fechaHoy",
                icono = Icons.Filled.RemoveRedEye
            )
        }

        item {
            Spacer(modifier = Modifier.height(2.dp))
            EncabezadoSeccion(
                icono = Icons.Filled.Description,
                titulo = if (usuario.rol == Rol.PACIENTE) "Mis exámenes" else "Resumen de actividad",
                subtitulo = "Toca una tarjeta para filtrar los exámenes",
                color = VerdeOfta
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResumenCard(
                    titulo = "Exámenes",
                    valor = uiState.totalExamenes.toString(),
                    onClick = { onFiltrarEstado(null) },
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.Description,
                    colores = DegradadoAqua
                )
                ResumenCard(
                    titulo = "Pendientes",
                    valor = uiState.pendientes.toString(),
                    onClick = { onFiltrarEstado(EstadoExamen.PENDIENTE) },
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.Schedule,
                    colores = DegradadoAmanecer
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResumenCard(
                    titulo = "Validados",
                    valor = uiState.validados.toString(),
                    onClick = { onFiltrarEstado(EstadoExamen.VALIDADO) },
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.CheckCircle,
                    colores = DegradadoMenta
                )
                ResumenCard(
                    titulo = "Observados",
                    valor = uiState.observados.toString(),
                    onClick = { onFiltrarEstado(EstadoExamen.OBSERVADO) },
                    modifier = Modifier.weight(1f),
                    icono = Icons.Filled.Warning,
                    colores = DegradadoCoral
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ResumenCard(
                    titulo = "Entregados",
                    valor = uiState.entregados.toString(),
                    onClick = { onFiltrarEstado(EstadoExamen.ENTREGADO) },
                    modifier = Modifier.weight(1f),
                    icono = Icons.AutoMirrored.Filled.Send,
                    colores = DegradadoIris
                )
                if (usuario.rol != Rol.PACIENTE) {
                    ResumenCard(
                        titulo = "Pacientes",
                        valor = uiState.pacientes.toString(),
                        onClick = onVerTodos,
                        modifier = Modifier.weight(1f),
                        icono = Icons.Filled.People,
                        colores = DegradadoVioleta
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EncabezadoSeccion(
                    icono = Icons.Filled.RemoveRedEye,
                    titulo = "Últimos exámenes",
                    color = DegradadoIris.last(),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onVerTodos) {
                    Text(
                        text = "Ver todos",
                        color = VerdeOfta,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (uiState.examenes.isEmpty()) {
            item {
                EstadoVacio(
                    titulo = "Sin exámenes registrados",
                    detalle = if (usuario.rol.puedeRegistrarExamen()) {
                        "Usa el botón + para registrar el primer examen."
                    } else {
                        "Aún no hay exámenes disponibles para tu cuenta."
                    }
                )
            }
        } else {
            items(uiState.examenes, key = ExamenOftalmologico::id) { examen ->
                ExamenCard(
                    examen = examen,
                    onClick = { onExamenClick(examen.id) }
                )
            }
        }

        item {
            Text(
                text = "Datos ficticios, solo para demostración. Los registros se almacenan localmente.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
