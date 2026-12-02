package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.valueobject.*;

public interface CambiarEstadoSalidaCampoUseCase {
  DetalleSalidaCampo cambiarEstado(Long administradorId, Long id, EstadoSalida estado);
}
