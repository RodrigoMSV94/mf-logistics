package com.mflogistica.infrastructure.persistence.repository;

import com.mflogistica.infrastructure.persistence.entity.EmpresaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataEmpresaRepository extends JpaRepository<EmpresaEntity, Long> {
    List<EmpresaEntity> findAllByOrderByNombreAsc();
}
