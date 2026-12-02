package com.agua.admin.cuerposagua.application.usecase;

import com.agua.admin.cuerposagua.domain.valueobject.FiltroCuerposAgua;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;

public interface GestionarCuerposAgua {
  DetalleCuerpoAgua registrar(ComandoCuerpoAgua comando);

  DetalleCuerpoAgua editar(Long id, ComandoCuerpoAgua comando);

  DetalleCuerpoAgua consultar(Long id);

  Pagina<DetalleCuerpoAgua> listar(FiltroCuerposAgua filtro, Paginacion paginacion);
}
