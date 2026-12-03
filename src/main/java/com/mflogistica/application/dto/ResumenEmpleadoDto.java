package com.mflogistica.application.dto;

import java.math.BigDecimal;

public record ResumenEmpleadoDto(
        Long usuarioId,
        String nombre,
        String rol,
        int cantidadAPuerta,
        int cantidadPudo,
        int cantidadDobleA,
        BigDecimal acumulado
) {
}
