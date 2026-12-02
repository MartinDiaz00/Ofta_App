package com.equipo7.oftaapp.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equipo7.oftaapp.model.ExamenOftalmologico
import com.equipo7.oftaapp.model.Paciente
import com.equipo7.oftaapp.model.Usuario
import com.equipo7.oftaapp.ui.components.AvatarIniciales
import com.equipo7.oftaapp.ui.components.EncabezadoSeccion
import com.equipo7.oftaapp.ui.components.ExamenCard
import com.equipo7.oftaapp.ui.components.EstadoVacio
import com.equipo7.oftaapp.ui.components.HeroDegradado
import com.equipo7.oftaapp.ui.components.Pildora
import com.equipo7.oftaapp.ui.theme.BordeClinico
import com.equipo7.oftaapp.ui.theme.DegradadoPrincipal
import com.equipo7.oftaapp.ui.theme.DegradadoVioleta
import com.equipo7.oftaapp.ui.theme.DivisorSuave
import com.equipo7.oftaapp.ui.theme.TextoSecundario
import com.equipo7.oftaapp.ui.theme.VerdeOfta
import com.equipo7.oftaapp.util.Fechas
import com.equipo7.oftaapp.viewmodel.PacienteDetalleUiState

@Composable
fun PacienteDetalleScreen(
    uiState: PacienteDetalleUiState,
    usuario: Usuario,
    onExamenClick: (String) -> Unit,
    onEditarPaciente: (Paciente) -> Unit,
    onFiltrarTipo: (String?) -> Unit,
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

    val paciente = uiState.paciente
    if (paciente == null) {
        EstadoVacio(
            titulo = "Paciente no disponible",
            detalle = uiState.error ?: "No se encontró la ficha solicitada.",
            modifier = modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            HeroDegradado(colores = DegradadoVioleta) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.20f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AvatarIniciales(
                                nombre = paciente.nombreCompleto,
                                tamano = 56.dp,
                                colores = DegradadoPrincipal
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = paciente.nombreCompleto,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "RUT ${paciente.rut} · ${paciente.edad} años",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Pildora(
                                    texto = paciente.prevision,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Pildora(
                                    texto = if (paciente.activo) "Activo" else "Inactivo",
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EncabezadoSeccion(
                        icono = Icons.Filled.RemoveRedEye,
                        titulo = "Datos del paciente",
                        color = VerdeOfta
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = DivisorSuave)
                    Spacer(modifier = Modifier.height(6.dp))
                    FilaDato(
                        icono = Icons.Filled.CalendarMonth,
                        etiqueta = "Nacimiento",
                        valor = Fechas.larga(paciente.fechaNacimiento)
                    )
                    FilaDato(
                        icono = Icons.Filled.RemoveRedEye,
                        etiqueta = "Previsión",
                        valor = paciente.prevision
                    )
                    FilaDato(
                        icono = Icons.Filled.Email,
                        etiqueta = "Correo",
                        valor = paciente.correo.ifBlank { "No registrado" }
                    )
                    FilaDato(
                        icono = Icons.Filled.Phone,
                        etiqueta = "Teléfono principal",
                        valor = paciente.telefonoPrincipal
                    )
                    FilaDato(
                        icono = Icons.Filled.Phone,
                        etiqueta = "Teléfono secundario",
                        valor = paciente.telefonoSecundario?.ifBlank { "No registrado" } ?: "No registrado"
                    )

                    if (usuario.rol.puedeGestionarPacientes()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onEditarPaciente(paciente) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Editar datos del paciente",
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EncabezadoSeccion(
                    icono = Icons.Filled.RemoveRedEye,
                    titulo = "Exámenes del paciente",
                    subtitulo = if (uiState.tipoSeleccionado == null) {
                        "Historial completo"
                    } else {
                        "Filtrado por ${uiState.tipoSeleccionado}"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Pildora(
                    texto = if (uiState.tipoSeleccionado == null) {
                        uiState.totalExamenes.toString()
                    } else {
                        "${uiState.examenes.size}/${uiState.totalExamenes}"
                    },
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (uiState.tiposDisponibles.size > 1) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FiltroTipo(
                            texto = "Todos",
                            seleccionado = uiState.tipoSeleccionado == null,
                            onClick = { onFiltrarTipo(null) }
                        )
                    }
                    items(uiState.tiposDisponibles, key = { it }) { tipo ->
                        FiltroTipo(
                            texto = tipo,
                            seleccionado = uiState.tipoSeleccionado == tipo,
                            onClick = { onFiltrarTipo(tipo) }
                        )
                    }
                }
            }
        }

        if (uiState.examenes.isEmpty()) {
            item {
                EstadoVacio(
                    titulo = if (uiState.totalExamenes == 0) "Sin exámenes" else "Sin resultados",
                    detalle = if (uiState.totalExamenes == 0) {
                        "Este paciente todavía no tiene exámenes registrados."
                    } else {
                        "No hay exámenes de este tipo. Selecciona Todos para ver el historial completo."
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
                text = "Datos ficticios, solo para demostración.",
                style = MaterialTheme.typography.bodySmall,
                color = TextoSecundario,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun FiltroTipo(
    texto: String,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        shape = RoundedCornerShape(50),
        label = {
            Text(
                text = texto,
                fontWeight = if (seleccionado) FontWeight.Bold else FontWeight.Medium
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = TextoSecundario,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
private fun FilaDato(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    etiqueta: String,
    valor: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = VerdeOfta,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodySmall,
            color = TextoSecundario,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1.3f)
        )
    }
}
