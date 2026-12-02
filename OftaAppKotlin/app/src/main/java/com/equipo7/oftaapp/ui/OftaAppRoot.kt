package com.equipo7.oftaapp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.equipo7.oftaapp.OftaApplication
import com.equipo7.oftaapp.ui.navigation.OftaNavHost
import com.equipo7.oftaapp.ui.screens.LoginScreen
import com.equipo7.oftaapp.ui.theme.OftaAppTheme
import com.equipo7.oftaapp.ui.theme.filtroDaltonismo
import com.equipo7.oftaapp.util.MatrizDaltonismo
import com.equipo7.oftaapp.viewmodel.FabricasViewModel
import com.equipo7.oftaapp.viewmodel.SesionViewModel

@Composable
fun OftaAppRoot() {
    val app = LocalContext.current.applicationContext as OftaApplication
    val sesionViewModel: SesionViewModel = viewModel(
        key = "sesion",
        factory = FabricasViewModel.sesion(app)
    )
    val sesion by sesionViewModel.uiState.collectAsStateWithLifecycle()
    val textoGrande by sesionViewModel.textoGrande.collectAsStateWithLifecycle()
    val altoContraste by sesionViewModel.altoContraste.collectAsStateWithLifecycle()
    val modoDaltonismo by sesionViewModel.modoDaltonismo.collectAsStateWithLifecycle()
    val matrizDaltonismo = remember(modoDaltonismo) { MatrizDaltonismo.para(modoDaltonismo) }

    OftaAppTheme(altoContraste = altoContraste, textoGrande = textoGrande) {
        Surface(
            modifier = Modifier.fillMaxSize().filtroDaltonismo(matrizDaltonismo),
            color = MaterialTheme.colorScheme.background
        ) {
            val usuario = sesion.usuario
            if (usuario == null) {
                LoginScreen(
                    error = sesion.error,
                    errores = sesion.errores,
                    preparando = sesion.preparando,
                    onIniciarSesion = sesionViewModel::iniciarSesion,
                    onCampoModificado = sesionViewModel::errorAtendido
                )
            } else {
                OftaNavHost(
                    app = app,
                    usuario = usuario,
                    textoGrande = textoGrande,
                    onCambiarTextoGrande = sesionViewModel::cambiarTextoGrande,
                    altoContraste = altoContraste,
                    onCambiarAltoContraste = sesionViewModel::cambiarAltoContraste,
                    modoDaltonismo = modoDaltonismo,
                    onCambiarModoDaltonismo = sesionViewModel::cambiarModoDaltonismo,
                    onCerrarSesion = sesionViewModel::cerrarSesion
                )
            }
        }
    }
}
