package com.agua.admin.muestreos.infrastructure.mapper;

import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.muestreos.domain.model.Muestreo;
import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import com.agua.admin.salidascampo.infrastructure.entity.SalidaCampoEntity;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;

public final class MuestreoMapper {
  private MuestreoMapper() {}

  public static Muestreo aDominio(MuestreoEntity e) {
    return new Muestreo(
        e.getId(),
        e.getFechaHora(),
        e.getObservaciones(),
        e.getTecnico().getId(),
        e.getCuerpoAgua().getId(),
        e.getSalidaCampo().getId(),
        e.getEstado(),
        e.getCreadoEn(),
        e.getActualizadoEn());
  }

  public static void copiar(Muestreo m, MuestreoEntity e, EntityManager em) {
    e.setFechaHora(m.fechaHora());
    e.setObservaciones(m.observaciones());
    e.setTecnico(em.getReference(UsuarioEntity.class, m.tecnicoId()));
    e.setCuerpoAgua(em.getReference(CuerpoAguaEntity.class, m.cuerpoAguaId()));
    e.setSalidaCampo(em.getReference(SalidaCampoEntity.class, m.salidaCampoId()));
    e.setEstado(m.estado());
  }
}
