package com.agua.admin.localidades.infrastructure.mapper;

import com.agua.admin.localidades.domain.model.Comunidad;
import com.agua.admin.localidades.infrastructure.entity.ComunidadEntity;
import com.agua.admin.localidades.infrastructure.entity.MunicipioEntity;
import jakarta.persistence.EntityManager;

public final class ComunidadMapper {
  private ComunidadMapper() {}

  public static Comunidad aDominio(ComunidadEntity e) {
    return new Comunidad(e.getId(), e.getNombre(), e.getMunicipio().getId());
  }

  public static void copiar(Comunidad m, ComunidadEntity e, EntityManager em) {
    e.setNombre(m.nombre());
    e.setMunicipio(em.getReference(MunicipioEntity.class, m.municipioId()));
  }
}
