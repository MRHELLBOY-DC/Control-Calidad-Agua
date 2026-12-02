package com.agua.admin.localidades.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

public record Departamento(Long id, String nombre) {
  public Departamento {
    identidad(id);
    nombre = com.agua.admin.shared.domain.valueobject.NombreGeografico.normalizar(nombre);
  }
}
