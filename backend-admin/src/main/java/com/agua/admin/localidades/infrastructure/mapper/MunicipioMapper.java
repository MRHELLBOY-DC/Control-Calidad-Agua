package com.agua.admin.localidades.infrastructure.mapper;

import com.agua.admin.localidades.domain.model.Municipio;
import com.agua.admin.localidades.infrastructure.entity.DepartamentoEntity;
import com.agua.admin.localidades.infrastructure.entity.MunicipioEntity;
import jakarta.persistence.EntityManager;

public final class MunicipioMapper {
  private MunicipioMapper() {}

  public static Municipio aDominio(MunicipioEntity e) {
    return new Municipio(e.getId(), e.getNombre(), e.getDepartamento().getId());
  }

  public static void copiar(Municipio m, MunicipioEntity e, EntityManager em) {
    e.setNombre(m.nombre());
    e.setDepartamento(em.getReference(DepartamentoEntity.class, m.departamentoId()));
  }
}
