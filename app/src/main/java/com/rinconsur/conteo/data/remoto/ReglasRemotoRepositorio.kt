package com.rinconsur.conteo.data.remoto

import com.rinconsur.conteo.model.ReglaNegocio

/**
 * Acceso a las reglas de negocio del backend. Cada método devuelve
 * [ResultadoRemoto] en vez de lanzar excepciones, así el ViewModel solo decide qué
 * mostrar y los tests pueden usar un [ApiRincon] falso.
 */
class ReglasRemotoRepositorio(private val api: ApiRincon) {

    suspend fun listar(): ResultadoRemoto<List<ReglaNegocio>> =
        ejecutar { api.listarReglas().map(ReglaRemota::aModelo) }

    suspend fun obtenerPorClave(clave: String): ResultadoRemoto<ReglaNegocio> =
        ejecutar { api.obtenerReglaPorClave(clave).aModelo() }

    /** Crea la regla si no tiene id y la actualiza si ya existe en el servidor. */
    suspend fun guardar(regla: ReglaNegocio): ResultadoRemoto<ReglaNegocio> = ejecutar {
        val dto = ReglaRemota.desdeModelo(regla)
        if (regla.id == null) {
            api.crearRegla(dto).aModelo()
        } else {
            api.actualizarRegla(regla.id, dto).aModelo()
        }
    }

    suspend fun eliminar(id: Long): ResultadoRemoto<Unit> = ejecutar { api.eliminarRegla(id) }

    private suspend inline fun <T> ejecutar(bloque: () -> T): ResultadoRemoto<T> = try {
        ResultadoRemoto.Ok(bloque())
    } catch (error: Exception) {
        ClienteRemoto.errorDe(error)
    }
}
