package com.rinconsur.conteo.api.exception;

/** Credenciales inválidas o sesión vencida: se responde 401. */
public class NoAutorizadoException extends RuntimeException {

    public NoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}
