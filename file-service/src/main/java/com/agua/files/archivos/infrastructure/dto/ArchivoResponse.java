package com.agua.files.archivos.infrastructure.dto;

import com.agua.files.archivos.domain.model.Archivo;
import java.time.Instant;
import java.util.UUID;

public record ArchivoResponse(
    UUID id,
    String nombreOriginal,
    String tipoMime,
    String extension,
    long tamano,
    Long responsableId,
    Instant fechaCreacion,
    Archivo.Estado estado) {
  public static ArchivoResponse de(Archivo a) {
    return new ArchivoResponse(
        a.id(),
        a.nombreOriginal(),
        a.tipoMime(),
        a.extension(),
        a.tamano(),
        a.responsableId(),
        a.fechaCreacion(),
        a.estado());
  }
}
