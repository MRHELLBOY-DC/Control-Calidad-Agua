package com.agua.admin.muestreos.infrastructure.repository;

import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MuestreoJpaRepository
    extends JpaRepository<MuestreoEntity, Long>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<MuestreoEntity> {
  long countBySalidaCampoId(Long salidaId);

  @org.springframework.data.jpa.repository.Query(
      value = "select id from muestreos where salida_id=:id limit 1 for update",
      nativeQuery = true)
  java.util.Optional<Long> primerMuestreoActual(
      @org.springframework.data.repository.query.Param("id") Long id);

  @org.springframework.data.jpa.repository.Query(
      value = "select * from muestreos where id=:id for update",
      nativeQuery = true)
  java.util.Optional<MuestreoEntity> bloquearPorId(
      @org.springframework.data.repository.query.Param("id") Long id);

  @org.springframework.data.jpa.repository.Query(
      "select m from MuestreoEntity m where m.estado=:estado and exists (select p.id from"
          + " PublicacionEntity p where p.muestreo=m and"
          + " p.estado=com.agua.admin.publicaciones.domain.valueobject.EstadoPublicacion.PUBLICADA)"
          + " order by m.fechaHora desc, m.id desc")
  java.util.List<MuestreoEntity> buscarPublicados(
      @org.springframework.data.repository.query.Param("estado")
          com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo estado);

  @org.springframework.data.jpa.repository.Query(
      value = "select count(*) from muestreos where salida_id=:id for update",
      nativeQuery = true)
  long contarActual(@org.springframework.data.repository.query.Param("id") Long id);

  @org.springframework.data.jpa.repository.Query(
      "select m.salidaCampo.id,count(m) from MuestreoEntity m where m.salidaCampo.id in :ids group"
          + " by m.salidaCampo.id")
  java.util.List<Object[]> contarPorSalidas(
      @org.springframework.data.repository.query.Param("ids") java.util.Set<Long> ids);

  java.util.Optional<MuestreoEntity> findByIdAndTecnicoId(Long id, Long tecnicoId);
}
