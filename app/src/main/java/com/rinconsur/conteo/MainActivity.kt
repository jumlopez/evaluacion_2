package com.rinconsur.conteo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rinconsur.conteo.ui.AppNavigation
import com.rinconsur.conteo.ui.AppRinconTheme
import com.rinconsur.conteo.ui.Cargando
import com.rinconsur.conteo.ui.LoginScreen
import com.rinconsur.conteo.viewmodel.SesionViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRinconTheme {
                val sesionViewModel: SesionViewModel = viewModel()
                val estado by sesionViewModel.estado.collectAsStateWithLifecycle()
                val sesion = estado.sesion
                when {
                    estado.cargando -> Cargando()
                    sesion == null -> LoginScreen(viewModel = sesionViewModel)
                    else -> AppNavigation(
                        sesion = sesion,
                        onCerrarSesion = sesionViewModel::cerrarSesion
                    )
                }
            }
        }
    }
}
