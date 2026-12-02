package com.agua.admin.localidades.infrastructure.repository;

import com.agua.admin.localidades.infrastructure.entity.DepartamentoEntity;
import org.springframework.data.jpa.repository.*;

public interface DepartamentoJpaRepository
    extends JpaRepository<DepartamentoEntity, Long>, JpaSpecificationExecutor<DepartamentoEntity> {
  @org.springframework.data.jpa.repository.Query(
      "select count(e) from DepartamentoEntity e where e.nombre=:nombre and (:excluir is null or"
          + " e.id<>:excluir)")
  long contarNombre(
      @org.springframework.data.repository.query.Param("nombre") String nombre,
      @org.springframework.data.repository.query.Param("excluir") Long excluir);
}
