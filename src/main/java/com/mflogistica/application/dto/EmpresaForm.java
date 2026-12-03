package com.mflogistica.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EmpresaForm(Long id, @NotBlank @Size(max = 150) String nombre, boolean activa) {
}
