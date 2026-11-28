package com.rinconsur.conteo.api.dto;

/**
 * Resumen de un acceso. {@code aforoNeto} nunca es negativo, igual que en la app.
 */
public record ResumenAccesoDto(
        int accesoId,
        int personasEntradas,
        int personasSalidas,
        int aforoNeto,
        int compradores,
        int ninosEntradas,
        int ninosSalidas,
        double pctCompra
) {
}
