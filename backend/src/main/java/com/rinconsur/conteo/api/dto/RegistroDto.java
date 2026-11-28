package com.rinconsur.conteo.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Registro de flujo. Las reglas de negocio (topes, accesos habilitados, catálogos)
 * se validan en el servidor contra la tabla de reglas, no aquí.
 */
public record RegistroDto(
        Long id,
        @NotNull(message = "el acceso es obligatorio")
        @Min(value = 1, message = "el acceso va de 1 a 4")
        @Max(value = 4, message = "el acceso va de 1 a 4")
        Integer accesoId,
        // Si no llega, el servidor usa la hora actual.
        Long fechaHora,
        @NotNull(message = "el movimiento es obligatorio")
        @Pattern(regexp = "ENTRADA|SALIDA", message = "el movimiento debe ser ENTRADA o SALIDA")
        String movimiento,
        @NotNull(message = "el género es obligatorio")
        String genero,
        @NotNull(message = "la característica etaria es obligatoria")
        String rangoEtario,
        @NotNull(message = "la cantidad es obligatoria")
        @Min(value = 1, message = "la cantidad mínima es 1")
        Integer cantidad,
        @Min(value = 0, message = "los niños acompañantes no pueden ser negativos")
        Integer ninosAcompanantes,
        Boolean compro
) {
}
