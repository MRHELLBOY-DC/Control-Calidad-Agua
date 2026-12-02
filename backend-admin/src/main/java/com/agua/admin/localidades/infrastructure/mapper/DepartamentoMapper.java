package com.agua.admin.localidades.infrastructure.mapper;

import com.agua.admin.localidades.domain.model.Departamento;
import com.agua.admin.localidades.infrastructure.entity.DepartamentoEntity;
import jakarta.persistence.EntityManager;

public final class DepartamentoMapper {
  private DepartamentoMapper() {}

  public static Departamento aDominio(DepartamentoEntity e) {
    return new Departamento(e.getId(), e.getNombre());
  }

  public static void copiar(Departamento m, DepartamentoEntity e, EntityManager em) {
    e.setNombre(m.nombre());
  }
}
