package com.rinconsur.conteo.api.servicio;

/** Se lanza cuando un dato incumple una regla de negocio: el manejador responde 400. */
public class ReglaVioladaException extends RuntimeException {

    public ReglaVioladaException(String mensaje) {
        super(mensaje);
    }
}
