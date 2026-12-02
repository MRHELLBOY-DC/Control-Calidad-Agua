package com.agua.admin.archivos.infrastructure.repository;

import com.agua.admin.archivos.infrastructure.entity.ArchivoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArchivoJpaRepository extends JpaRepository<ArchivoEntity, Long> {
  java.util.Optional<ArchivoEntity> findByArchivoExternoId(String id);

  java.util.List<ArchivoEntity> findByCuerpoAguaIdInOrderByIdAsc(java.util.Collection<Long> ids);

  @org.springframework.data.jpa.repository.Modifying(
      clearAutomatically = true,
      flushAutomatically = true)
  @org.springframework.data.jpa.repository.Query(
      "delete from ArchivoEntity a where a.id=:id and a.cuerpoAgua.id=:cuerpo")
  int eliminarDeCuerpo(
      @org.springframework.data.repository.query.Param("id") Long id,
      @org.springframework.data.repository.query.Param("cuerpo") Long cuerpo);

  java.util.List<ArchivoEntity> findByMuestreoIdInOrderByIdAsc(java.util.Collection<Long> ids);
}
