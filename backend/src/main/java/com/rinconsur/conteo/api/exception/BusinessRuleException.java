package com.rinconsur.conteo.api.exception;

/**
 * Los datos son válidos en forma pero violan una regla del negocio (por ejemplo un
 * acceso no habilitado). El manejador global lo traduce a 400.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String mensaje) {
        super(mensaje);
    }
}
