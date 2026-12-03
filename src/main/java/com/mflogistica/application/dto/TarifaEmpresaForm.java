package com.mflogistica.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TarifaEmpresaForm(
        @NotNull Long empresaId,
        @NotNull @DecimalMin("0.00") BigDecimal ingresoAPuerta,
        @NotNull @DecimalMin("0.00") BigDecimal ingresoPudo,
        @NotNull @DecimalMin("0.00") BigDecimal ingresoDobleA,
        @NotNull @DecimalMin("0.00") BigDecimal pagoConductorAPuerta,
        @NotNull @DecimalMin("0.00") BigDecimal pagoConductorPudo,
        @NotNull @DecimalMin("0.00") BigDecimal pagoConductorDobleA,
        @NotNull @DecimalMin("0.00") BigDecimal pagoAndarinAPuerta,
        @NotNull @DecimalMin("0.00") BigDecimal pagoAndarinPudo,
        @NotNull @DecimalMin("0.00") BigDecimal pagoAndarinDobleA
) {
}
