package com.mflogistica.infrastructure.persistence.entity;

import com.mflogistica.domain.model.RolUsuario;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "registros_entrega_diaria",
        uniqueConstraints = @UniqueConstraint(name = "uk_entrega_fecha_usuario_empresa",
                columnNames = {"fecha", "usuario_id", "empresa_id"}))
public class RegistroEntregaDiariaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate fecha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private UserEntity usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private EmpresaEntity empresa;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol_tarifa_aplicada", nullable = false, length = 20)
    private RolUsuario rolTarifaAplicada;

    @Column(name = "cantidad_a_puerta", nullable = false)
    private int cantidadAPuerta;

    @Column(name = "cantidad_pudo", nullable = false)
    private int cantidadPudo;

    @Column(name = "cantidad_doble_a", nullable = false)
    private int cantidadDobleA;

    @Column(name = "cantidad_incidencias", nullable = false)
    private int cantidadIncidencias;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "aPuerta", column = @Column(name = "tarifa_ingreso_a_puerta", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "pudo", column = @Column(name = "tarifa_ingreso_pudo", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "dobleA", column = @Column(name = "tarifa_ingreso_doble_a", nullable = false, precision = 10, scale = 2))
    })
    private TarifasIngresoEmbeddable tarifasIngresoAplicadas;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "aPuerta", column = @Column(name = "tarifa_pago_a_puerta", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "pudo", column = @Column(name = "tarifa_pago_pudo", nullable = false, precision = 10, scale = 2)),
            @AttributeOverride(name = "dobleA", column = @Column(name = "tarifa_pago_doble_a", nullable = false, precision = 10, scale = 2))
    })
    private TarifasPagoEmbeddable tarifasPagoAplicadas;
}
