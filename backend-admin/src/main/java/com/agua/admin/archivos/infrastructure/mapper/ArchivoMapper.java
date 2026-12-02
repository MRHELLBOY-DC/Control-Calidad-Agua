package com.agua.admin.archivos.infrastructure.mapper;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.archivos.infrastructure.entity.ArchivoEntity;
import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import jakarta.persistence.EntityManager;

public final class ArchivoMapper {
  private ArchivoMapper() {}

  public static Archivo aDominio(ArchivoEntity e) {
    return new Archivo(
        e.getId(),
        e.getArchivoExternoId(),
        e.getNombreOriginal(),
        e.getTipoMime(),
        e.getTamano(),
        e.getReferenciaAlmacenamiento(),
        e.getRegistradoEn(),
        e.getMuestreo() == null ? null : e.getMuestreo().getId(),
        e.getCuerpoAgua() == null ? null : e.getCuerpoAgua().getId(),
        e.isGestionado());
  }

  public static void copiar(Archivo m, ArchivoEntity e, EntityManager em) {
    e.setArchivoExternoId(m.archivoExternoId());
    e.setGestionado(m.gestionado());
    e.setNombreOriginal(m.nombreOriginal());
    e.setTipoMime(m.tipoMime());
    e.setTamano(m.tamano());
    e.setReferenciaAlmacenamiento(m.referenciaAlmacenamiento());
    e.setRegistradoEn(m.registradoEn());
    e.setMuestreo(
        m.muestreoId() == null ? null : em.getReference(MuestreoEntity.class, m.muestreoId()));
    e.setCuerpoAgua(
        m.cuerpoAguaId() == null
            ? null
            : em.getReference(CuerpoAguaEntity.class, m.cuerpoAguaId()));
  }
}
