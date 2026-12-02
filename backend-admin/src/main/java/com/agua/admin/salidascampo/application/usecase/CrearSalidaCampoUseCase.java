package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.valueobject.*;

public interface CrearSalidaCampoUseCase {
  DetalleSalidaCampo crear(Long administradorId, PlanSalida plan);
}
