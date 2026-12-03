package com.mflogistica.application.dto;

import com.mflogistica.domain.model.TipoPaquete;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SolicitudExtraForm(
        @NotNull LocalDate fecha,
        @NotNull Long empresaId,
        @NotNull TipoPaquete tipoPaquete,
        @Size(max = 1000) String observacion
) {
}
