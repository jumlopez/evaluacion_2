package com.rinconsur.conteo.api.dto;

import java.util.List;

/**
 * Cruce entre lo que contó el pórtico y lo que registró el operador de cámaras.
 * El pórtico no separa entrada de salida, así que se compara el total del acceso.
 */
public record CruceDto(
        List<FilaCruceDto> filas,
        int totalPorticoPersonas,
        int totalRegistrado,
        int diferencia,
        Double cobertura
) {

    public record FilaCruceDto(
            int accesoId,
            int porticoPersonas,
            int registradoEntradas,
            int registradoSalidas,
            int registradoTotal,
            int diferencia
    ) {
    }
}
