package com.rinconsur.conteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinconsur.conteo.R
import com.rinconsur.conteo.RinconApp
import com.rinconsur.conteo.data.SesionActual
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la sesión: si hay token válido, la app muestra la navegación. */
data class SesionUiState(
    val cargando: Boolean = true,
    val sesion: SesionActual? = null,
    val iniciando: Boolean = false,
    val error: String? = null
)

/**
 * Login contra el backend Spring Boot y control del token guardado.
 *
 * Al arrancar se restaura la sesión de SharedPreferences y se valida con
 * `GET /api/auth/sesion`; si el servidor responde 401 se borra el token. Si no
 * hay conexión se mantiene la sesión local hasta que expire, para no dejar al
 * operador fuera de la app por un corte de red.
 */
class SesionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinconApp

    private val _estado = MutableStateFlow(SesionUiState())
    val estado: StateFlow<SesionUiState> = _estado.asStateFlow()

    init {
        restaurar()
    }

    private fun restaurar() {
        val guardada = app.sesion.actual
        if (guardada == null) {
            _estado.update { it.copy(cargando = false) }
            return
        }
        _estado.update { it.copy(cargando = false, sesion = guardada) }
        viewModelScope.launch {
            when (val resultado = app.authRemoto.sesionActual()) {
                is ResultadoRemoto.Ok -> {
                    app.sesion.guardar(resultado.datos)
                    _estado.update { it.copy(sesion = resultado.datos, error = null) }
                }

                is ResultadoRemoto.Error -> if (resultado.codigo == 401) cerrarSesionLocal()
            }
        }
    }

    fun iniciarSesion(url: String, usuario: String, clave: String) {
        if (_estado.value.iniciando) return
        if (usuario.isBlank() || clave.isBlank()) {
            _estado.update { it.copy(error = texto(R.string.login_faltan_datos)) }
            return
        }
        if (!app.cambiarServidor(url)) {
            _estado.update { it.copy(error = texto(R.string.login_url_invalida)) }
            return
        }

        _estado.update { it.copy(iniciando = true, error = null) }
        viewModelScope.launch {
            when (val resultado = app.authRemoto.iniciarSesion(usuario, clave)) {
                is ResultadoRemoto.Ok -> {
                    app.sesion.guardar(resultado.datos)
                    _estado.update {
                        it.copy(cargando = false, iniciando = false, sesion = resultado.datos)
                    }
                }

                is ResultadoRemoto.Error -> _estado.update {
                    it.copy(
                        iniciando = false,
                        error = resultado.mensaje ?: texto(
                            if (resultado.codigo == 401) R.string.login_credenciales
                            else R.string.login_sin_conexion
                        )
                    )
                }
            }
        }
    }

    fun cerrarSesion() {
        viewModelScope.launch { app.authRemoto.cerrarSesion() }
        cerrarSesionLocal()
    }

    /** Borra el token local; se usa también cuando el servidor responde 401. */
    private fun cerrarSesionLocal() {
        app.sesion.limpiar()
        _estado.update {
            it.copy(cargando = false, iniciando = false, sesion = null, error = null)
        }
    }

    private fun texto(recurso: Int): String = getApplication<Application>().getString(recurso)
}
