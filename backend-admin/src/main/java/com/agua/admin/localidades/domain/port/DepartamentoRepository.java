package com.agua.admin.localidades.domain.port;

import com.agua.admin.localidades.domain.model.Departamento;
import java.util.Optional;

public interface DepartamentoRepository {
  Departamento guardar(Departamento modelo);

  Optional<Departamento> buscarPorId(Long id);

  boolean existeNombre(String nombre, Long excluirId);

  com.agua.admin.shared.domain.model.Pagina<Departamento> listar(
      String nombre, com.agua.admin.shared.domain.valueobject.Paginacion paginacion);
}
