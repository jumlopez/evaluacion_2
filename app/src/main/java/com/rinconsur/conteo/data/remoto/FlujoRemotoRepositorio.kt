package com.rinconsur.conteo.data.remoto

import com.rinconsur.conteo.model.ConteoPortico
import com.rinconsur.conteo.model.RegistroFlujo

/**
 * Sube al backend lo que el operador ya guardó en Room. La app sigue siendo la
 * fuente de verdad: si el servidor no responde, el dato local no se pierde y el
 * envío se puede repetir desde "Sincronizar todo".
 *
 * Los envíos son idempotentes aunque el cliente los repita:
 *  - los registros de flujo viajan sin id y el servidor los deduplica por su
 *    contenido (misma observación = misma huella);
 *  - los pórticos se guardan por acceso y día, así que reenviarlos actualiza el
 *    conteo en vez de crear otro.
 */
class FlujoRemotoRepositorio(private val api: ApiRincon) {

    /** Envía los registros y devuelve cuántos aceptó el servidor. */
    suspend fun enviarRegistros(registros: List<RegistroFlujo>): ResultadoRemoto<Int> =
        enviarUnoPorUno(registros) { api.crearRegistro(it.aRemoto()) }

    /**
     * Copia best-effort de una edición al servidor. Como el servidor deduplica los
     * registros por contenido (huella), primero se busca el original por su
     * contenido; si no aparece (nunca llegó al servidor) se crea.
     */
    suspend fun actualizarRegistro(
        original: RegistroFlujo,
        nuevo: RegistroFlujo
    ): ResultadoRemoto<Unit> = try {
        val id = buscarIdRemoto(original)
        if (id == null) {
            api.crearRegistro(nuevo.aRemoto())
        } else {
            api.actualizarRegistro(id, nuevo.aRemoto())
        }
        ResultadoRemoto.Ok(Unit)
    } catch (error: Exception) {
        ClienteRemoto.errorDe(error)
    }

    /** Copia best-effort de un borrado al servidor; si el registro no estaba, no hace nada. */
    suspend fun eliminarRegistro(registro: RegistroFlujo): ResultadoRemoto<Unit> = try {
        buscarIdRemoto(registro)?.let { api.eliminarRegistro(it) }
        ResultadoRemoto.Ok(Unit)
    } catch (error: Exception) {
        ClienteRemoto.errorDe(error)
    }

    /**
     * Copia best-effort de un borrado en bloque. Pide la lista del servidor una
     * sola vez (en vez de una por fila) y elimina las coincidencias, así borrar
     * muchos registros no multiplica los tiempos de espera de la red.
     */
    suspend fun eliminarRegistros(registros: List<RegistroFlujo>): ResultadoRemoto<Int> {
        if (registros.isEmpty()) return ResultadoRemoto.Ok(0)
        return try {
            val remotos = api.listarFlujo()
            var eliminados = 0
            for (registro in registros) {
                val buscado = registro.aRemoto()
                val id = remotos.firstOrNull { it.copy(id = null) == buscado }?.id ?: continue
                try {
                    api.eliminarRegistro(id)
                    eliminados++
                } catch (error: Exception) {
                    if (ClienteRemoto.errorDe(error).codigo == null) {
                        return ClienteRemoto.errorDe(error)
                    }
                }
            }
            ResultadoRemoto.Ok(eliminados)
        } catch (error: Exception) {
            ClienteRemoto.errorDe(error)
        }
    }

    private suspend fun buscarIdRemoto(registro: RegistroFlujo): Long? {
        val buscado = registro.aRemoto()
        return api.listarFlujo().firstOrNull { it.copy(id = null) == buscado }?.id
    }

    /** Envía las lecturas de pórtico del día. */
    suspend fun enviarPorticos(conteos: List<ConteoPortico>): ResultadoRemoto<Int> =
        enviarUnoPorUno(conteos) { api.guardarPortico(it.aRemoto()) }

    /**
     * Un POST por elemento. Si el servidor rechaza uno (por ejemplo porque una
     * regla de negocio cambió) se sigue con el resto; pero si el fallo es de
     * conexión se corta para no esperar el timeout una vez por registro.
     */
    private suspend fun <T> enviarUnoPorUno(
        elementos: List<T>,
        enviar: suspend (T) -> Unit
    ): ResultadoRemoto<Int> {
        var enviados = 0
        for (elemento in elementos) {
            try {
                enviar(elemento)
                enviados++
            } catch (error: Exception) {
                val fallo = ClienteRemoto.errorDe(error)
                if (fallo.codigo == null) return fallo
            }
        }
        return ResultadoRemoto.Ok(enviados)
    }
}

/** El id local no viaja: el servidor asigna el suyo y deduplica por contenido. */
private fun RegistroFlujo.aRemoto() = RegistroRemoto(
    accesoId = accesoId,
    fechaHora = fechaHora,
    movimiento = movimiento,
    genero = genero,
    rangoEtario = rangoEtario,
    cantidad = cantidad,
    ninosAcompanantes = ninosAcompanantes,
    compro = compro
)

private fun ConteoPortico.aRemoto() = PorticoRemoto(
    accesoId = accesoId,
    fechaMillis = fechaMillis,
    personas = personas,
    actualizadoEn = actualizadoEn
)
