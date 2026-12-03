package com.mflogistica.infrastructure.persistence.repository;

import com.mflogistica.infrastructure.persistence.entity.RegistroEntregaDiariaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SpringDataRegistroEntregaRepository extends JpaRepository<RegistroEntregaDiariaEntity, Long> {
    List<RegistroEntregaDiariaEntity> findAllByFechaAndEmpresaId(LocalDate fecha, Long empresaId);
    List<RegistroEntregaDiariaEntity> findByFechaBetween(LocalDate desde, LocalDate hasta);
    @EntityGraph(attributePaths = {"empresa", "usuario"})
    List<RegistroEntregaDiariaEntity> findByUsuarioIdAndFechaBetweenOrderByFechaDesc(
            Long usuarioId, LocalDate desde, LocalDate hasta);
    @Query("select e from RegistroEntregaDiariaEntity e join fetch e.empresa join fetch e.usuario "
            + "where e.fecha = :fecha order by e.empresa.nombre, e.usuario.fullName")
    List<RegistroEntregaDiariaEntity> findAllByFechaWithAssociations(@Param("fecha") LocalDate fecha);
}
