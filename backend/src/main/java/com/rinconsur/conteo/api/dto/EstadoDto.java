package com.rinconsur.conteo.api.dto;

/** Respuesta pública para comprobar que el backend está en marcha. */
public record EstadoDto(String estado, long hora) {
}
