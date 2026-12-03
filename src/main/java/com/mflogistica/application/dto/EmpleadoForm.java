package com.mflogistica.application.dto;

import com.mflogistica.domain.model.RolUsuario;
import com.mflogistica.domain.model.TipoDocumento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmpleadoForm(
        @NotBlank @Size(max = 120) String nombres,
        @NotBlank @Size(max = 120) String apellidos,
        @NotNull TipoDocumento tipoDocumento,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{5,20}") String numeroDocumento,
        @NotNull RolUsuario rol
) {
}
