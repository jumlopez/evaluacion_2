package com.rinconsur.conteo.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rinconsur.conteo.R
import com.rinconsur.conteo.RinconApp
import com.rinconsur.conteo.model.Periodo
import com.rinconsur.conteo.model.RegistroFlujo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla de registros. [registros] viene del periodo elegido y
 * [accesoId] filtra en memoria lo que ya se leyó de SQLite.
 */
data class RegistrosUiState(
    val cargando: Boolean = true,
    val registros: List<RegistroFlujo> = emptyList(),
    val periodo: Periodo = Periodo.SIETE_DIAS,
    val accesoId: Int? = null,
    val mensaje: String? = null
) {

    /** Registros que cumplen el filtro de acceso elegido. */
    val visibles: List<RegistroFlujo>
        get() = accesoId?.let { id -> registros.filter { it.accesoId == id } } ?: registros

    val totalPersonas: Int get() = visibles.sumOf { it.cantidad }

    val totalNinos: Int get() = visibles.sumOf { it.ninosAcompanantes }
}

/**
 * CRUD completo de los registros de entrada y salida (crear, leer, modificar y
 * eliminar). Room sigue siendo la fuente de verdad: el cambio se guarda en el
 * teléfono al instante y la copia al backend es best-effort, así que perder la
 * conexión nunca pierde ni bloquea la edición.
 *
 * Las reglas de negocio no se modifican desde aquí: las define el negocio y el
 * servidor Spring Boot las aplica al validar cada registro.
 */
class RegistrosViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RinconApp
    private val repositorio = app.repositorio

    private val _estado = MutableStateFlow(RegistrosUiState())
    val estado: StateFlow<RegistrosUiState> = _estado.asStateFlow()

    init {
        observar()
    }

    /** Vuelve a leer SQLite cada vez que cambia el periodo elegido. */
    private fun observar() {
        viewModelScope.launch {
            _estado.map { it.periodo }.distinctUntilChanged().collectLatest { periodo ->
                repositorio.observar(periodo).collect { registros ->
                    _estado.update { it.copy(cargando = false, registros = registros) }
                }
            }
        }
    }

    fun onPeriodo(periodo: Periodo) = _estado.update { it.copy(periodo = periodo, cargando = true) }

    fun onAcceso(accesoId: Int?) = _estado.update { it.copy(accesoId = accesoId) }

    /**
     * Crea el registro cuando [original] es null y lo modifica cuando ya existe.
     * Después de guardar en Room se copia al servidor sin bloquear la pantalla.
     */
    fun guardar(original: RegistroFlujo?, nuevo: RegistroFlujo) {
        viewModelScope.launch {
            if (original == null) {
                repositorio.guardarTodos(listOf(nuevo))
                app.alcanceApp.launch { app.flujoRemoto.enviarRegistros(listOf(nuevo)) }
                _estado.update { it.copy(mensaje = texto(R.string.registros_creado)) }
            } else {
                repositorio.actualizarRegistro(nuevo)
                app.alcanceApp.launch { app.flujoRemoto.actualizarRegistro(original, nuevo) }
                _estado.update { it.copy(mensaje = texto(R.string.registros_actualizado)) }
            }
        }
    }

    fun eliminar(registro: RegistroFlujo) {
        viewModelScope.launch {
            repositorio.eliminarRegistro(registro)
            app.alcanceApp.launch { app.flujoRemoto.eliminarRegistro(registro) }
            _estado.update { it.copy(mensaje = texto(R.string.registros_eliminado)) }
        }
    }

    fun consumirMensaje() = _estado.update { it.copy(mensaje = null) }

    private fun texto(recurso: Int): String =
        getApplication<Application>().getString(recurso)
}
