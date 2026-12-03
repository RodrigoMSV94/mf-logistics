package com.mflogistica.infrastructure.persistence.repository;

import com.mflogistica.infrastructure.persistence.entity.TarifaEmpresaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;

public interface SpringDataTarifaEmpresaRepository extends JpaRepository<TarifaEmpresaEntity, Long> {
    Optional<TarifaEmpresaEntity> findByEmpresaId(Long empresaId);

    @Override
    @EntityGraph(attributePaths = "empresa")
    java.util.List<TarifaEmpresaEntity> findAll();
}
