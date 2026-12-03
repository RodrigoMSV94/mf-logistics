package com.mflogistica.application.dto;

public record CuadreEmpresaDto(
        String empresa,
        int esperadoAPuerta,
        int entregadoAPuerta,
        int esperadoPudo,
        int entregadoPudo,
        int esperadoDobleA,
        int entregadoDobleA,
        int diferenciaTotal
) {
    public boolean cuadrado() {
        return esperadoAPuerta == entregadoAPuerta
                && esperadoPudo == entregadoPudo
                && esperadoDobleA == entregadoDobleA;
    }
}
