package com.agua.admin.localidades.infrastructure.web.dto;

import com.agua.admin.shared.domain.valueobject.NombreGeografico;
import jakarta.validation.constraints.*;

public record DepartamentoRequest(@NotBlank @Size(max = 150) String nombre) {
  public DepartamentoRequest {
    nombre = NombreGeografico.normalizar(nombre);
  }
}
