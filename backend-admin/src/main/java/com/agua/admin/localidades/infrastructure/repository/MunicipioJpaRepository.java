package com.agua.admin.localidades.infrastructure.repository;

import com.agua.admin.localidades.infrastructure.entity.MunicipioEntity;
import org.springframework.data.jpa.repository.*;

public interface MunicipioJpaRepository
    extends JpaRepository<MunicipioEntity, Long>, JpaSpecificationExecutor<MunicipioEntity> {
  @org.springframework.data.jpa.repository.Query(
      "select count(e) from MunicipioEntity e where e.nombre=:nombre and e.departamento.id=:padre"
          + " and (:excluir is null or e.id<>:excluir)")
  long contarNombre(
      @org.springframework.data.repository.query.Param("nombre") String nombre,
      @org.springframework.data.repository.query.Param("excluir") Long excluir,
      @org.springframework.data.repository.query.Param("padre") Long padre);
}
