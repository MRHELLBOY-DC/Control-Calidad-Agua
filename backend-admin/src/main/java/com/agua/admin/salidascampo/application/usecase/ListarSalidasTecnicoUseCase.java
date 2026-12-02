package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;

public interface ListarSalidasTecnicoUseCase {
  Pagina<DetalleSalidaCampo> listarAsignadas(
      Long tecnicoId, FiltroSalidasTecnico filtro, Paginacion paginacion, OrdenSalidas orden);
}
