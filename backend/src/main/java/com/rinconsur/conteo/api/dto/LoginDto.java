package com.rinconsur.conteo.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Credenciales que envía la app al endpoint de login. */
public record LoginDto(
        @NotBlank(message = "el usuario es obligatorio")
        @Size(max = 60, message = "el usuario admite hasta 60 caracteres")
        String usuario,
        @NotBlank(message = "la contraseña es obligatoria")
        @Size(max = 120, message = "la contraseña admite hasta 120 caracteres")
        String clave
) {
}
