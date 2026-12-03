package com.mflogistica.application.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record EntregaDiariaForm(
        @NotNull LocalDate fecha,
        @NotNull Long empresaId,
        @Min(0) int cantidadAPuerta,
        @Min(0) int cantidadPudo,
        @Min(0) int cantidadDobleA,
        @Min(0) int cantidadIncidencias
) {
}
