package com.agua.admin.localidades.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

public record Comunidad(Long id, String nombre, Long municipioId) {
  public Comunidad {
    identidad(id);
    nombre = com.agua.admin.shared.domain.valueobject.NombreGeografico.normalizar(nombre);
    referencia(municipioId);
  }
}
