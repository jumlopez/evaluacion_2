package com.rinconsur.conteo.api.exception;

/** El recurso pedido no existe. El manejador global lo traduce a 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String mensaje) {
        super(mensaje);
    }
}
