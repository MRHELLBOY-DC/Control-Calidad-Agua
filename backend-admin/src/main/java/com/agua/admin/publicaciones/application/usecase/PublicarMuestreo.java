package com.agua.admin.publicaciones.application.usecase;

import com.agua.admin.publicaciones.domain.model.Publicacion;

public interface PublicarMuestreo {
  Publicacion ejecutar(Long muestreoId, Long administradorId, String titulo, String articulo);
}
