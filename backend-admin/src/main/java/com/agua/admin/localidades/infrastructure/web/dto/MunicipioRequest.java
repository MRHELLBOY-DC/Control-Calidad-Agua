package com.agua.admin.localidades.infrastructure.web.dto;

import com.agua.admin.shared.domain.valueobject.NombreGeografico;
import jakarta.validation.constraints.*;

public record MunicipioRequest(
    @NotBlank @Size(max = 150) String nombre, @NotNull @Positive Long departamentoId) {
  public MunicipioRequest {
    nombre = NombreGeografico.normalizar(nombre);
  }
}
