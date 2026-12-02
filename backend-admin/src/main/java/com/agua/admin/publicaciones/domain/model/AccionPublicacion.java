package com.agua.admin.publicaciones.domain.model;

import com.agua.admin.publicaciones.domain.valueobject.EstadoPublicacion;
import java.time.LocalDateTime;

public record AccionPublicacion(
    Long id,
    Long publicacionId,
    Long administradorId,
    Tipo accion,
    LocalDateTime fecha,
    EstadoPublicacion estado,
    String titulo,
    String articulo) {
  public enum Tipo {
    PUBLICAR,
    EDITAR,
    RETIRAR,
    REPUBLICAR
  }
}
