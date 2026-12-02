package com.agua.admin.muestreos.application.usecase;

public interface ListarMuestreosTecnicoUseCase {
  com.agua.admin.shared.domain.model.Pagina<DetalleMuestreo> listarPropios(
      Long actorId,
      com.agua.admin.muestreos.domain.valueobject.FiltroMuestreos filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina,
      com.agua.admin.muestreos.domain.valueobject.OrdenMuestreos orden);

  com.agua.admin.shared.domain.model.Pagina<DetalleMuestreo> listarPropiosPorSalida(
      Long actorId,
      Long recursoId,
      com.agua.admin.muestreos.domain.valueobject.FiltroMuestreos filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina,
      com.agua.admin.muestreos.domain.valueobject.OrdenMuestreos orden);
}
