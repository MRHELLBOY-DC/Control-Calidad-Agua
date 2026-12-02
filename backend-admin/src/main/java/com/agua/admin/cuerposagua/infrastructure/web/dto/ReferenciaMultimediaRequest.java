package com.agua.admin.cuerposagua.infrastructure.web.dto;

import com.agua.admin.cuerposagua.domain.valueobject.ReferenciaMultimedia;
import jakarta.validation.constraints.*;

public record ReferenciaMultimediaRequest(
    @NotBlank @Size(max = 128) String archivoExternoId,
    @NotBlank @Size(max = 255) String nombreOriginal,
    @NotBlank @Size(max = 127) String tipoMime,
    @NotNull @PositiveOrZero Long tamano,
    @NotBlank @Size(max = 512) String referenciaAlmacenamiento) {
  public ReferenciaMultimedia aDominio() {
    return new ReferenciaMultimedia(
        archivoExternoId, nombreOriginal, tipoMime, tamano, referenciaAlmacenamiento);
  }
}
