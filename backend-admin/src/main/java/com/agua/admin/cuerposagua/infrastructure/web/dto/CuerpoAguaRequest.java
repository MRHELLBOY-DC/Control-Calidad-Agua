package com.agua.admin.cuerposagua.infrastructure.web.dto;

import com.agua.admin.cuerposagua.application.usecase.ComandoCuerpoAgua;
import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import com.agua.admin.shared.domain.valueobject.NombreGeografico;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record CuerpoAguaRequest(
    @NotBlank @Size(max = 150) String nombre,
    @NotBlank @Size(max = 2000) String descripcion,
    @NotNull TipoCuerpoAgua tipo,
    @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
    @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud,
    @NotNull @Positive Long comunidadId,
    @Size(max = 100) List<@NotNull @Valid ReferenciaMultimediaRequest> archivos) {
  public CuerpoAguaRequest {
    nombre = NombreGeografico.normalizar(nombre);
  }

  public ComandoCuerpoAgua comando() {
    return new ComandoCuerpoAgua(
        nombre,
        descripcion,
        tipo,
        latitud,
        longitud,
        comunidadId,
        archivos == null
            ? null
            : archivos.stream().map(ReferenciaMultimediaRequest::aDominio).toList());
  }
}
