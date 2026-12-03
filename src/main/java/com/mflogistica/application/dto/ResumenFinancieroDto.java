package com.mflogistica.application.dto;

import java.math.BigDecimal;

public record ResumenFinancieroDto(
        Long empresaId,
        String empresa,
        int cantidadAPuerta,
        int cantidadPudo,
        int cantidadDobleA,
        BigDecimal ingresos,
        BigDecimal costes,
        BigDecimal margen,
        BigDecimal rentabilidad
) {
}
