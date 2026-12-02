package com.agua.admin.publicaciones.infrastructure.repository;

import com.agua.admin.publicaciones.infrastructure.entity.PublicacionEntity;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PublicacionJpaRepository
    extends JpaRepository<PublicacionEntity, Long>, JpaSpecificationExecutor<PublicacionEntity> {
  @EntityGraph(attributePaths = {"muestreo", "muestreo.cuerpoAgua"})
  Optional<PublicacionEntity> findById(Long id);

  @EntityGraph(attributePaths = {"muestreo", "muestreo.cuerpoAgua"})
  Page<PublicacionEntity> findAll(
      org.springframework.data.jpa.domain.Specification<PublicacionEntity> spec, Pageable page);

  boolean existsByMuestreoId(Long id);

  @Query(value = "SELECT * FROM publicaciones WHERE id=:id FOR UPDATE", nativeQuery = true)
  Optional<PublicacionEntity> bloquear(@Param("id") Long id);
}
