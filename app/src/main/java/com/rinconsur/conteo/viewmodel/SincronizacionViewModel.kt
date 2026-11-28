package com.rinconsur.conteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinconsur.conteo.R
import com.rinconsur.conteo.RinconApp
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import com.rinconsur.conteo.data.remoto.datosONull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SincronizacionUiState(
    val enviando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
)

/**
 * Copia manual de todo lo guardado en Room hacia el backend. Sirve para poner al
 * día el servidor con datos capturados antes de tener backend o sin conexión.
 *
 * Se puede pulsar varias veces sin miedo: el servidor deduplica los registros de
 * flujo por contenido y guarda los pórticos por acceso y día.
 */
class SincronizacionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinconApp

    private val _estado = MutableStateFlow(SincronizacionUiState())
    val estado: StateFlow<SincronizacionUiState> = _estado.asStateFlow()

    fun sincronizar() {
        if (_estado.value.enviando) return
        _estado.value = SincronizacionUiState(enviando = true)

        viewModelScope.launch {
            val registros = app.repositorio.todosLosRegistros()
            val porticos = app.repositorio.todosLosPorticos()

            if (registros.isEmpty() && porticos.isEmpty()) {
                _estado.value = SincronizacionUiState(mensaje = texto(R.string.sync_sin_datos))
                return@launch
            }

            val flujo = app.flujoRemoto.enviarRegistros(registros)
            val porticosEnviados = app.flujoRemoto.enviarPorticos(porticos)
            _estado.value = resumir(registros.size, porticos.size, flujo, porticosEnviados)
        }
    }

    private fun resumir(
        totalRegistros: Int,
        totalPorticos: Int,
        flujo: ResultadoRemoto<Int>,
        porticos: ResultadoRemoto<Int>
    ): SincronizacionUiState {
        val fallo = listOf(flujo, porticos).firstNotNullOfOrNull { it as? ResultadoRemoto.Error }
        if (fallo != null) {
            return SincronizacionUiState(
                error = fallo.mensaje ?: texto(R.string.sync_sin_conexion)
            )
        }
        return SincronizacionUiState(
            mensaje = texto(
                R.string.sync_resultado,
                flujo.datosONull() ?: 0,
                totalRegistros,
                porticos.datosONull() ?: 0,
                totalPorticos
            )
        )
    }

    private fun texto(recurso: Int, vararg argumentos: Any): String =
        getApplication<Application>().getString(recurso, *argumentos)
}
