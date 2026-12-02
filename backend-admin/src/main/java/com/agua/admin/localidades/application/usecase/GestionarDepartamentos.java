package com.agua.admin.localidades.application.usecase;

import com.agua.admin.localidades.domain.model.Departamento;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;

public interface GestionarDepartamentos {
  Departamento registrar(String nombre);

  Departamento editar(Long id, String nombre);

  Departamento consultar(Long id);

  Pagina<Departamento> listar(String nombre, Paginacion paginacion);
}
