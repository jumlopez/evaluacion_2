package com.rinconsur.conteo.api.servicio;

/** Se lanza cuando el recurso pedido no existe: el manejador responde 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
