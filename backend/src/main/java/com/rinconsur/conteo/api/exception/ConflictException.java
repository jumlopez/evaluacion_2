package com.rinconsur.conteo.api.exception;

/**
 * El recurso choca con uno que ya existe (clave duplicada, borrado bloqueado por
 * integridad). El manejador global lo traduce a 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String mensaje) {
        super(mensaje);
    }
}
