package com.mflogistica.infrastructure.persistence.entity;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tarifas_empresa")
public class TarifaEmpresaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false, unique = true)
    private EmpresaEntity empresa;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "aPuerta", column = @Column(name = "ingreso_a_puerta", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "pudo", column = @Column(name = "ingreso_pudo", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "dobleA", column = @Column(name = "ingreso_doble_a", nullable = false, precision = 10, scale = 2))
    })
    private TarifasIngresoEmbeddable tarifasIngreso;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "aPuerta", column = @Column(name = "pago_conductor_a_puerta", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "pudo", column = @Column(name = "pago_conductor_pudo", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "dobleA", column = @Column(name = "pago_conductor_doble_a", nullable = false, precision = 10, scale = 2))
    })
    private TarifasPagoEmbeddable tarifasPagoConductor;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "aPuerta", column = @Column(name = "pago_andarin_a_puerta", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "pudo", column = @Column(name = "pago_andarin_pudo", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "dobleA", column = @Column(name = "pago_andarin_doble_a", nullable = false, precision = 10, scale = 2))
    })
    private TarifasPagoEmbeddable tarifasPagoAndarin;
}
