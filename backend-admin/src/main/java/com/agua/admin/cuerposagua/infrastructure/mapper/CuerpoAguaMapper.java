package com.agua.admin.cuerposagua.infrastructure.mapper;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.valueobject.Coordenadas;
import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.localidades.infrastructure.entity.ComunidadEntity;
import jakarta.persistence.EntityManager;

public final class CuerpoAguaMapper {
  private CuerpoAguaMapper() {}

  public static CuerpoAgua aDominio(CuerpoAguaEntity e) {
    return new CuerpoAgua(
        e.getId(),
        e.getNombre(),
        e.getDescripcion(),
        e.getTipo(),
        new Coordenadas(e.getLatitud(), e.getLongitud()),
        e.getComunidad().getId(),
        e.getCreadoEn(),
        e.getActualizadoEn());
  }

  public static void copiar(CuerpoAgua m, CuerpoAguaEntity e, EntityManager em) {
    e.setNombre(m.nombre());
    e.setDescripcion(m.descripcion());
    e.setTipo(m.tipo());
    e.setLatitud(m.coordenadas().latitud());
    e.setLongitud(m.coordenadas().longitud());
    e.setComunidad(em.getReference(ComunidadEntity.class, m.comunidadId()));
  }
}
