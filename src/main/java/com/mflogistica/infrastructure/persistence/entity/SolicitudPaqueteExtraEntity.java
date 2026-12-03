package com.mflogistica.infrastructure.persistence.entity;

import com.mflogistica.domain.model.EstadoSolicitudPaquete;
import com.mflogistica.domain.model.TipoPaquete;
import jakarta.persistence.Column;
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
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Getter
@Setter
@Entity
@Table(name = "solicitudes_paquete_extra")
public class SolicitudPaqueteExtraEntity {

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
    @Column(name = "tipo_paquete", nullable = false, length = 20)
    private TipoPaquete tipoPaquete;

    @Column(length = 1000)
    private String observacion;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] foto;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "nombre_archivo", nullable = false)
    private String nombreArchivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitudPaquete estado = EstadoSolicitudPaquete.PENDIENTE;

    @Column(name = "fecha_revision")
    private OffsetDateTime fechaRevision;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revisado_por_id")
    private UserEntity revisadoPor;
}
