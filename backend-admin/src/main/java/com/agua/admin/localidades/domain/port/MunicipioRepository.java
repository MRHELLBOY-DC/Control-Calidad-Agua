package com.agua.admin.localidades.domain.port;

import com.agua.admin.localidades.domain.model.Municipio;
import java.util.Optional;

public interface MunicipioRepository {
  Municipio guardar(Municipio modelo);

  Optional<Municipio> buscarPorId(Long id);

  boolean existeNombre(String nombre, Long departamentoId, Long excluirId);

  com.agua.admin.shared.domain.model.Pagina<Municipio> listar(
      Long departamentoId,
      String nombre,
      com.agua.admin.shared.domain.valueobject.Paginacion paginacion);
}
