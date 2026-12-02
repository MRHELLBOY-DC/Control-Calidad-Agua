package com.agua.admin.publicaciones.infrastructure.mapper;

import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import com.agua.admin.publicaciones.domain.model.Publicacion;
import com.agua.admin.publicaciones.infrastructure.entity.PublicacionEntity;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;

public final class PublicacionMapper {
  private PublicacionMapper() {}

  public static Publicacion aDominio(PublicacionEntity e) {
    return new Publicacion(
        e.getId(),
        e.getMuestreo().getId(),
        e.getTitulo(),
        e.getArticulo(),
        e.getAdministrador().getId(),
        e.getPublicadoEn(),
        e.getMuestreo().getCuerpoAgua().getId(),
        e.getActualizadoEn(),
        e.getEstado());
  }

  public static void copiar(Publicacion m, PublicacionEntity e, EntityManager em) {
    e.setMuestreo(em.getReference(MuestreoEntity.class, m.muestreoId()));
    e.setTitulo(m.titulo());
    e.setArticulo(m.articulo());
    e.setAdministrador(em.getReference(UsuarioEntity.class, m.administradorId()));
    e.setPublicadoEn(m.publicadoEn());
    e.setActualizadoEn(m.actualizadoEn());
    e.setEstado(m.estado());
  }
}
