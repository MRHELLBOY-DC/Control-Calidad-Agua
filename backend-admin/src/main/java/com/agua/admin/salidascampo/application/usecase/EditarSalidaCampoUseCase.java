package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.valueobject.*;

public interface EditarSalidaCampoUseCase {
  DetalleSalidaCampo editar(Long administradorId, Long id, PlanSalida plan);
}
