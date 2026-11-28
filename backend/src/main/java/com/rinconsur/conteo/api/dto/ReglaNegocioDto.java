package com.rinconsur.conteo.api.dto;

import com.rinconsur.conteo.api.dominio.TipoRegla;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Regla de negocio tal como viaja por HTTP. {@code id} es null al crear y lo asigna
 * el servidor.
 */
public record ReglaNegocioDto(
        Long id,
        @NotBlank(message = "la clave es obligatoria")
        @Size(max = 60, message = "la clave admite hasta 60 caracteres")
        String clave,
        @NotBlank(message = "el valor es obligatorio")
        @Size(max = 200, message = "el valor admite hasta 200 caracteres")
        String valor,
        TipoRegla tipo,
        @Size(max = 240, message = "la descripción admite hasta 240 caracteres")
        String descripcion,
        Boolean activa,
        Long actualizadoEn
) {
}
