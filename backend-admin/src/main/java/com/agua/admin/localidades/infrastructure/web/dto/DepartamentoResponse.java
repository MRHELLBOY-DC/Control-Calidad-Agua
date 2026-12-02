package com.agua.admin.localidades.infrastructure.web.dto;

import com.agua.admin.localidades.domain.model.Departamento;

public record DepartamentoResponse(Long id, String nombre) {
  public static DepartamentoResponse de(Departamento modelo) {
    return new DepartamentoResponse(modelo.id(), modelo.nombre());
  }
}
