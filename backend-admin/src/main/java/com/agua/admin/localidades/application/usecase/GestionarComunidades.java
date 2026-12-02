package com.agua.admin.localidades.application.usecase;

import com.agua.admin.localidades.domain.model.Comunidad;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;

public interface GestionarComunidades {
  Comunidad registrar(String nombre, Long municipioId);

  Comunidad editar(Long id, String nombre, Long municipioId);

  Comunidad consultar(Long id);

  Pagina<Comunidad> listar(
      Long departamentoId, Long municipioId, String nombre, Paginacion paginacion);
}
