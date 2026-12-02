package com.agua.admin.muestreos.infrastructure.mapper;

import com.agua.admin.muestreos.domain.model.AnalisisTurbidez;
import com.agua.admin.muestreos.infrastructure.entity.AnalisisTurbidezEntity;
import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import jakarta.persistence.EntityManager;

public final class AnalisisTurbidezMapper {
  private AnalisisTurbidezMapper() {}

  public static AnalisisTurbidez aDominio(AnalisisTurbidezEntity e) {
    return new AnalisisTurbidez(e.getId(), e.getMuestreo().getId(), e.getNtu());
  }

  public static void copiar(AnalisisTurbidez m, AnalisisTurbidezEntity e, EntityManager em) {
    e.setMuestreo(em.getReference(MuestreoEntity.class, m.muestreoId()));
    e.setNtu(m.ntu());
  }
}
