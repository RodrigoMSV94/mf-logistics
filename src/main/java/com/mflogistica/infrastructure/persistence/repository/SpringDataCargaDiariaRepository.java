package com.mflogistica.infrastructure.persistence.repository;

import com.mflogistica.infrastructure.persistence.entity.CargaDiariaAdminEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SpringDataCargaDiariaRepository extends JpaRepository<CargaDiariaAdminEntity, Long> {
    Optional<CargaDiariaAdminEntity> findByFechaAndEmpresaId(LocalDate fecha, Long empresaId);
    @EntityGraph(attributePaths = "empresa")
    List<CargaDiariaAdminEntity> findAllByFechaOrderByEmpresaNombreAsc(LocalDate fecha);
    List<CargaDiariaAdminEntity> findByFechaBetweenOrderByFechaDesc(LocalDate desde, LocalDate hasta);
}
