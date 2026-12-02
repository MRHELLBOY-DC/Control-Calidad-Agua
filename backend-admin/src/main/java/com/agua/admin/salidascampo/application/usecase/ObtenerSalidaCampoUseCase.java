package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.valueobject.*;

public interface ObtenerSalidaCampoUseCase {
  DetalleSalidaCampo obtener(Long administradorId, Long id);
}
