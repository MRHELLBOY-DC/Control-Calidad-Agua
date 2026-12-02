package com.agua.admin.muestreos.application.usecase;

public interface EditarMuestreoUseCase {
  DetalleMuestreo editar(Long actorId, Long id, ComandoMuestreo comando);
}
