package com.agua.admin.salidascampo.infrastructure.repository;

import com.agua.admin.salidascampo.infrastructure.entity.SalidaCampoEntity;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface SalidaCampoJpaRepository
    extends JpaRepository<SalidaCampoEntity, Long>, JpaSpecificationExecutor<SalidaCampoEntity> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select s from SalidaCampoEntity s where s.id=:id")
  Optional<SalidaCampoEntity> bloquearPorId(@Param("id") Long id);

  @Query(
      "select s from SalidaCampoEntity s where s.id=:id and exists (select t.id from"
          + " SalidaCampoEntity x join x.tecnicos t where x.id=s.id and t.id=:tecnico)")
  Optional<SalidaCampoEntity> buscarAsignada(@Param("id") Long id, @Param("tecnico") Long tecnico);

  @Query(
      "select distinct s from SalidaCampoEntity s left join fetch s.tecnicos left join fetch"
          + " s.administrador where s.id in :ids")
  List<SalidaCampoEntity> cargarTecnicos(@Param("ids") Set<Long> ids);

  @Query(
      "select distinct s from SalidaCampoEntity s left join fetch s.cuerposAgua where s.id in :ids")
  List<SalidaCampoEntity> cargarCuerpos(@Param("ids") Set<Long> ids);
}
