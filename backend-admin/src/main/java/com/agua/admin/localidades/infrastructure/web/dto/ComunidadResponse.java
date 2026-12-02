package com.agua.admin.localidades.infrastructure.web.dto;

import com.agua.admin.localidades.domain.model.Comunidad;

public record ComunidadResponse(Long id, String nombre, Long municipioId) {
  public static ComunidadResponse de(Comunidad modelo) {
    return new ComunidadResponse(modelo.id(), modelo.nombre(), modelo.municipioId());
  }
}
