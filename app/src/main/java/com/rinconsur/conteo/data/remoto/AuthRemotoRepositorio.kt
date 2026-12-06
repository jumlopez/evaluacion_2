package com.rinconsur.conteo.data.remoto

import com.rinconsur.conteo.data.SesionActual

/**
 * Login y sesión contra el backend. Igual que [ReglasRemotoRepositorio],
 * devuelve [ResultadoRemoto] en vez de lanzar excepciones.
 */
class AuthRemotoRepositorio(private val api: ApiRincon) {

    suspend fun iniciarSesion(usuario: String, clave: String): ResultadoRemoto<SesionActual> =
        ejecutar { api.iniciarSesion(LoginRemoto(usuario.trim(), clave)).aModelo() }

    suspend fun sesionActual(): ResultadoRemoto<SesionActual> =
        ejecutar { api.sesionActual().aModelo() }

    suspend fun cerrarSesion(): ResultadoRemoto<Unit> = ejecutar { api.cerrarSesion() }

    /** Comprobación pública de que el backend está en marcha. */
    suspend fun estado(): ResultadoRemoto<EstadoRemoto> = ejecutar { api.estado() }

    private suspend inline fun <T> ejecutar(bloque: () -> T): ResultadoRemoto<T> = try {
        ResultadoRemoto.Ok(bloque())
    } catch (error: Exception) {
        ClienteRemoto.errorDe(error)
    }
}
