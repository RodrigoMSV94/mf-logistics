package com.mflogistica.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Embeddable
public class TarifasPagoEmbeddable {

    @Column(precision = 10, scale = 2)
    private BigDecimal aPuerta;

    @Column(precision = 10, scale = 2)
    private BigDecimal pudo;

    @Column(precision = 10, scale = 2)
    private BigDecimal dobleA;
}
