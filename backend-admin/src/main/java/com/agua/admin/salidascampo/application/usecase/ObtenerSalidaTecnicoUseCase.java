package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.valueobject.*;

public interface ObtenerSalidaTecnicoUseCase {
  DetalleSalidaCampo obtenerAsignada(Long tecnicoId, Long id);
}
