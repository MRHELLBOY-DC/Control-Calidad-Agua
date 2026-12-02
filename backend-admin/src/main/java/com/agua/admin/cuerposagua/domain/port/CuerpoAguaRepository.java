package com.agua.admin.cuerposagua.domain.port;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import java.util.Optional;

public interface CuerpoAguaRepository {
  CuerpoAgua guardar(CuerpoAgua modelo);

  Optional<CuerpoAgua> buscarPorId(Long id);

  Optional<CuerpoAgua> bloquearPorId(Long id);

  com.agua.admin.shared.domain.model.Pagina<CuerpoAgua> listar(
      com.agua.admin.cuerposagua.domain.valueobject.FiltroCuerposAgua filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion paginacion);

  java.util.List<CuerpoAgua> buscarPorIds(java.util.Set<Long> ids);
}
