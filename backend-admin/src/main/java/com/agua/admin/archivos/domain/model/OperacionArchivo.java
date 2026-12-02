package com.agua.admin.archivos.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public record OperacionArchivo(
    UUID id,
    TipoRecurso recurso,
    Long recursoId,
    Long actorId,
    Estado estado,
    int intentos,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn,
    LocalDateTime proximoIntento) {
  public enum TipoRecurso {
    CUERPO_AGUA,
    MUESTREO
  }

  public enum Estado {
    CARGANDO,
    COMPENSAR,
    BORRADO_PENDIENTE,
    COMPLETADA,
    CANCELADA
  }

  public OperacionArchivo cambiar(
      Estado estado, LocalDateTime ahora, int intentos, LocalDateTime proximo) {
    return new OperacionArchivo(
        id, recurso, recursoId, actorId, estado, intentos, creadoEn, ahora, proximo);
  }
}
