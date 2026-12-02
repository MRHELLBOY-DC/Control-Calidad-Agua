package com.agua.admin.localidades.infrastructure.web.dto;

import com.agua.admin.localidades.domain.model.Municipio;

public record MunicipioResponse(Long id, String nombre, Long departamentoId) {
  public static MunicipioResponse de(Municipio modelo) {
    return new MunicipioResponse(modelo.id(), modelo.nombre(), modelo.departamentoId());
  }
}
