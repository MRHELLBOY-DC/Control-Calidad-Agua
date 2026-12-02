package com.agua.admin.localidades.infrastructure.web.dto;

import com.agua.admin.shared.domain.valueobject.NombreGeografico;
import jakarta.validation.constraints.*;

public record ComunidadRequest(
    @NotBlank @Size(max = 150) String nombre, @NotNull @Positive Long municipioId) {
  public ComunidadRequest {
    nombre = NombreGeografico.normalizar(nombre);
  }
}
