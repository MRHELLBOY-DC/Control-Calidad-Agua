package com.agua.admin.muestreos.infrastructure.mapper;

import com.agua.admin.muestreos.domain.model.RevisionMuestreo;
import com.agua.admin.muestreos.infrastructure.entity.RevisionMuestreoEntity;

public final class RevisionMuestreoMapper {
  private RevisionMuestreoMapper() {}

  public static RevisionMuestreo aDominio(RevisionMuestreoEntity e) {
    return new RevisionMuestreo(
        e.id, e.muestreoId, e.responsableId, e.estadoAnterior, e.estadoNuevo, e.motivo, e.fecha);
  }

  public static RevisionMuestreoEntity aEntidad(RevisionMuestreo r) {
    var e = new RevisionMuestreoEntity();
    e.muestreoId = r.muestreoId();
    e.responsableId = r.responsableId();
    e.estadoAnterior = r.estadoAnterior();
    e.estadoNuevo = r.estadoNuevo();
    e.motivo = r.motivo();
    e.fecha = r.fecha();
    return e;
  }
}
