package com.agua.admin.muestreos.infrastructure.mapper;

import com.agua.admin.muestreos.domain.model.AnalisisCaudal;
import com.agua.admin.muestreos.infrastructure.entity.AnalisisCaudalEntity;
import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import jakarta.persistence.EntityManager;

public final class AnalisisCaudalMapper {
  private AnalisisCaudalMapper() {}

  public static AnalisisCaudal aDominio(AnalisisCaudalEntity e) {
    return new AnalisisCaudal(
        e.getId(),
        e.getMuestreo().getId(),
        e.getAncho(),
        e.getProfundidadMedia(),
        e.getVelocidadMedia());
  }

  public static void copiar(AnalisisCaudal m, AnalisisCaudalEntity e, EntityManager em) {
    e.setMuestreo(em.getReference(MuestreoEntity.class, m.muestreoId()));
    e.setAncho(m.ancho());
    e.setProfundidadMedia(m.profundidadMedia());
    e.setVelocidadMedia(m.velocidadMedia());
  }
}
