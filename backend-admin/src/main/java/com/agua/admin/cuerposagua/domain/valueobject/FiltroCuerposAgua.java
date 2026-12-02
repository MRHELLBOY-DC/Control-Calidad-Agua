package com.agua.admin.cuerposagua.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.shared.domain.valueobject.NombreGeografico;

public record FiltroCuerposAgua(
    Long departamentoId, Long municipioId, Long comunidadId, String nombre, TipoCuerpoAgua tipo) {
  public FiltroCuerposAgua {
    if (departamentoId != null) referencia(departamentoId);
    if (municipioId != null) referencia(municipioId);
    if (comunidadId != null) referencia(comunidadId);
    nombre = NombreGeografico.filtro(nombre);
  }
}
