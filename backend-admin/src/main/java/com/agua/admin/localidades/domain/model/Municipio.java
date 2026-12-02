package com.agua.admin.localidades.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

public record Municipio(Long id, String nombre, Long departamentoId) {
  public Municipio {
    identidad(id);
    nombre = com.agua.admin.shared.domain.valueobject.NombreGeografico.normalizar(nombre);
    referencia(departamentoId);
  }
}
