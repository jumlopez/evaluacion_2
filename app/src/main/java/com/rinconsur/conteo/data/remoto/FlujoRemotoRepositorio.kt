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
