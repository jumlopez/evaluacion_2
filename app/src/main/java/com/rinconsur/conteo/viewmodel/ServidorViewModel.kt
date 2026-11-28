package com.rinconsur.conteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinconsur.conteo.R
import com.rinconsur.conteo.RinconApp
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServidorUiState(
    val url: String = "",
    val probando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
)

/**
 * Cambia la dirección del backend en caliente y comprueba que responde.
 *
 * Sirve para el caso real de la evaluación: el APK ya está instalado en el
 * teléfono y el PC del profesor tiene otra IP. En vez de recompilar, se escribe
 * la IP aquí y la app reconstruye el cliente Retrofit.
 */
class ServidorViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinconApp

    private val _estado = MutableStateFlow(ServidorUiState(url = app.servidor.url))
    val estado: StateFlow<ServidorUiState> = _estado.asStateFlow()

    fun cambiarUrl(valor: String) {
        _estado.update { it.copy(url = valor, mensaje = null, error = null) }
    }

    /** Guarda la URL y lanza una petición real contra el servidor. */
    fun probar() {
        if (_estado.value.probando) return
        if (!app.cambiarServidor(_estado.value.url)) {
            _estado.update { it.copy(error = texto(R.string.servidor_url_invalida)) }
            return
        }
        _estado.update {
            it.copy(url = app.servidor.url, probando = true, mensaje = null, error = null)
        }

        viewModelScope.launch {
            when (val resultado = app.reglasRemoto.listar()) {
                is ResultadoRemoto.Ok -> _estado.update {
                    it.copy(
                        probando = false,
                        mensaje = texto(R.string.servidor_conectado, resultado.datos.size)
                    )
                }

                is ResultadoRemoto.Error -> _estado.update {
                    it.copy(
                        probando = false,
                        error = resultado.mensaje ?: texto(R.string.servidor_sin_conexion)
                    )
                }
            }
        }
    }

    private fun texto(recurso: Int, vararg argumentos: Any): String =
        getApplication<Application>().getString(recurso, *argumentos)
}
