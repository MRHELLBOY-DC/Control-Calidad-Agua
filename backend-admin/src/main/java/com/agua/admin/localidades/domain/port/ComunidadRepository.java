package com.agua.admin.localidades.domain.port;

import com.agua.admin.localidades.domain.model.Comunidad;
import java.util.Optional;

public interface ComunidadRepository {
  Comunidad guardar(Comunidad modelo);

  Optional<Comunidad> buscarPorId(Long id);

  boolean existeNombre(String nombre, Long municipioId, Long excluirId);

  com.agua.admin.shared.domain.model.Pagina<Comunidad> listar(
      Long departamentoId,
      Long municipioId,
      String nombre,
      com.agua.admin.shared.domain.valueobject.Paginacion paginacion);
}
