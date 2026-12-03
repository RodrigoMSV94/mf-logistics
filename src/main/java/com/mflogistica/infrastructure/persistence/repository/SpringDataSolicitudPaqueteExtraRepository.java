package com.mflogistica.infrastructure.persistence.repository;

import com.mflogistica.domain.model.EstadoSolicitudPaquete;
import com.mflogistica.domain.model.TipoPaquete;
import com.mflogistica.infrastructure.persistence.entity.SolicitudPaqueteExtraEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface SpringDataSolicitudPaqueteExtraRepository
        extends JpaRepository<SolicitudPaqueteExtraEntity, Long> {
    @EntityGraph(attributePaths = {"empresa", "usuario"})
    List<SolicitudPaqueteExtraEntity> findAllByEstadoOrderByFechaAsc(EstadoSolicitudPaquete estado);

    @EntityGraph(attributePaths = {"empresa", "usuario"})
    List<SolicitudPaqueteExtraEntity> findAllByUsuarioIdOrderByFechaDesc(Long usuarioId);

    long countByEstado(EstadoSolicitudPaquete estado);

    long countByFechaAndUsuarioIdAndEmpresaIdAndTipoPaqueteAndEstado(
            java.time.LocalDate fecha, Long usuarioId, Long empresaId,
            TipoPaquete tipoPaquete, EstadoSolicitudPaquete estado);
}
