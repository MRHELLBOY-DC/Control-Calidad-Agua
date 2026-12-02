package com.agua.admin.muestreos.application.usecase;

public interface ListarMuestreosUseCase {
  com.agua.admin.shared.domain.model.Pagina<DetalleMuestreo> listar(
      Long actorId,
      com.agua.admin.muestreos.domain.valueobject.FiltroMuestreos filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina,
      com.agua.admin.muestreos.domain.valueobject.OrdenMuestreos orden);

  com.agua.admin.shared.domain.model.Pagina<DetalleMuestreo> listarPorSalida(
      Long actorId,
      Long recursoId,
      com.agua.admin.muestreos.domain.valueobject.FiltroMuestreos filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina,
      com.agua.admin.muestreos.domain.valueobject.OrdenMuestreos orden);

  com.agua.admin.shared.domain.model.Pagina<DetalleMuestreo> listarPorCuerpo(
      Long actorId,
      Long recursoId,
      com.agua.admin.muestreos.domain.valueobject.FiltroMuestreos filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina,
      com.agua.admin.muestreos.domain.valueobject.OrdenMuestreos orden);
}
