package com.mflogistica.application.dto;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MesEmpleadoDto(YearMonth mes, int paquetes, BigDecimal acumulado) {
}
