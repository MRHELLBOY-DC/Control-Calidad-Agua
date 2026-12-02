package com.agua.admin.localidades.infrastructure.repository;

import com.agua.admin.localidades.infrastructure.entity.ComunidadEntity;
import org.springframework.data.jpa.repository.*;

public interface ComunidadJpaRepository
    extends JpaRepository<ComunidadEntity, Long>, JpaSpecificationExecutor<ComunidadEntity> {
  @org.springframework.data.jpa.repository.Query(
      "select count(e) from ComunidadEntity e where e.nombre=:nombre and e.municipio.id=:padre and"
          + " (:excluir is null or e.id<>:excluir)")
  long contarNombre(
      @org.springframework.data.repository.query.Param("nombre") String nombre,
      @org.springframework.data.repository.query.Param("excluir") Long excluir,
      @org.springframework.data.repository.query.Param("padre") Long padre);
}
