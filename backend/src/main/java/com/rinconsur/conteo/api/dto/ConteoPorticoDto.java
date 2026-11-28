package com.rinconsur.conteo.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Total de personas que marcó el pórtico de un acceso en un día. */
public record ConteoPorticoDto(
        Long id,
        @NotNull(message = "el acceso es obligatorio")
        @Min(value = 1, message = "el acceso va de 1 a 4")
        @Max(value = 4, message = "el acceso va de 1 a 4")
        Integer accesoId,
        @NotNull(message = "el día es obligatorio")
        Long fechaMillis,
        @NotNull(message = "las personas son obligatorias")
        @Min(value = 0, message = "las personas no pueden ser negativas")
        Integer personas,
        Long actualizadoEn
) {
}
