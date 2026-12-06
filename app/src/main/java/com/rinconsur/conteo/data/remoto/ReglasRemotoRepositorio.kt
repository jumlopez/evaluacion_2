package com.rinconsur.conteo.data.remoto

import com.rinconsur.conteo.model.ReglaNegocio

/**
 * Acceso de solo lectura a las reglas de negocio del backend. Cada método devuelve
 * [ResultadoRemoto] en vez de lanzar excepciones, así el ViewModel solo decide qué
 * mostrar y los tests pueden usar un [ApiRincon] falso.
 *
 * No hay `guardar` ni `eliminar`: las reglas son un catálogo fijo que administra el
 * servidor y la app no las modifica. El CRUD completo está en los registros de
 * entrada y salida ([FlujoRemotoRepositorio]).
 */
class ReglasRemotoRepositorio(private val api: ApiRincon) {

    suspend fun listar(): ResultadoRemoto<List<ReglaNegocio>> =
        ejecutar { api.listarReglas().map(ReglaRemota::aModelo) }

    suspend fun obtenerPorClave(clave: String): ResultadoRemoto<ReglaNegocio> =
        ejecutar { api.obtenerReglaPorClave(clave).aModelo() }

    private suspend inline fun <T> ejecutar(bloque: () -> T): ResultadoRemoto<T> = try {
        ResultadoRemoto.Ok(bloque())
    } catch (error: Exception) {
        ClienteRemoto.errorDe(error)
    }
}
