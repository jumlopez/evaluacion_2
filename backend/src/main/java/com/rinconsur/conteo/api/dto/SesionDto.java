package com.rinconsur.conteo.api.dto;

import com.rinconsur.conteo.api.dominio.RolUsuario;

/** Sesión que devuelve el servidor al iniciar sesión o al consultar la actual. */
public record SesionDto(
        String token,
        String usuario,
        String nombre,
        RolUsuario rol,
        long expiraEn
) {
}
