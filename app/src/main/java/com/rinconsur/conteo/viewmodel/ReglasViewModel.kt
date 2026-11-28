package com.rinconsur.conteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinconsur.conteo.RinconApp
import com.rinconsur.conteo.data.remoto.ReglasRemotoRepositorio
import com.rinconsur.conteo.data.remoto.ResultadoRemoto
import com.rinconsur.conteo.model.ReglaNegocio
import com.rinconsur.conteo.model.ReglasPorDefecto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Avisos de una acción sobre las reglas, para el snackbar de la pantalla. */
enum class AvisoReglas { GUARDADA, ELIMINADA }

/**
 * Estado de la pantalla de reglas. [soloLectura] es true cuando el backend no
 * respondió y se están mostrando las reglas locales de [ReglasPorDefecto].
 */
data class ReglasUiState(
    val cargando: Boolean = true,
    val reglas: List<ReglaNegocio> = emptyList(),
    val soloLectura: Boolean = false,
    val sinConexion: Boolean = false,
    val errorServidor: String? = null,
    val guardando: Boolean = false,
    val aviso: AvisoReglas? = null
)

/**
 * CRUD de las reglas de negocio contra el backend Spring Boot (Retrofit). Si el
 * servidor no está disponible, la pantalla muestra las reglas locales en modo
 * lectura para no dejar al operador sin referencia.
 */
class ReglasViewModel(application: Application) : AndroidViewModel(application) {

    // Getter y no campo: si el operador cambia la IP del servidor en Perfil, el
    // repositorio tiene que apuntar al cliente Retrofit nuevo.
    private val repositorio: ReglasRemotoRepositorio
        get() = getApplication<RinconApp>().reglasRemoto

    private val _estado = MutableStateFlow(ReglasUiState())
    val estado: StateFlow<ReglasUiState> = _estado.asStateFlow()

    init {
        recargar()
    }

    fun recargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, errorServidor = null, sinConexion = false) }
            when (val resultado = repositorio.listar()) {
                is ResultadoRemoto.Ok -> _estado.update {
                    it.copy(
                        cargando = false,
                        reglas = resultado.datos,
                        soloLectura = false
                    )
                }

                is ResultadoRemoto.Error -> _estado.update {
                    it.copy(
                        cargando = false,
                        reglas = ReglasPorDefecto.lista,
                        soloLectura = true,
                        sinConexion = resultado.mensaje == null,
                        errorServidor = resultado.mensaje
                    )
                }
            }
        }
    }

    fun guardar(regla: ReglaNegocio) {
        if (_estado.value.soloLectura) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, errorServidor = null) }
            when (val resultado = repositorio.guardar(regla)) {
                is ResultadoRemoto.Ok -> {
                    _estado.update { it.copy(guardando = false, aviso = AvisoReglas.GUARDADA) }
                    recargar()
                }

                is ResultadoRemoto.Error -> _estado.update {
                    it.copy(
                        guardando = false,
                        sinConexion = resultado.mensaje == null,
                        errorServidor = resultado.mensaje
                    )
                }
            }
        }
    }

    fun eliminar(regla: ReglaNegocio) {
        val id = regla.id ?: return
        if (_estado.value.soloLectura) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, errorServidor = null) }
            when (val resultado = repositorio.eliminar(id)) {
                is ResultadoRemoto.Ok -> {
                    _estado.update { it.copy(guardando = false, aviso = AvisoReglas.ELIMINADA) }
                    recargar()
                }

                is ResultadoRemoto.Error -> _estado.update {
                    it.copy(
                        guardando = false,
                        sinConexion = resultado.mensaje == null,
                        errorServidor = resultado.mensaje
                    )
                }
            }
        }
    }

    fun consumirAviso() {
        _estado.update { it.copy(aviso = null) }
    }
}
