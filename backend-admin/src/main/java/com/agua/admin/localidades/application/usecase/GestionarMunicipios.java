package com.agua.admin.localidades.application.usecase;

import com.agua.admin.localidades.domain.model.Municipio;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;

public interface GestionarMunicipios {
  Municipio registrar(String nombre, Long departamentoId);

  Municipio editar(Long id, String nombre, Long departamentoId);

  Municipio consultar(Long id);

  Pagina<Municipio> listar(Long departamentoId, String nombre, Paginacion paginacion);
}
