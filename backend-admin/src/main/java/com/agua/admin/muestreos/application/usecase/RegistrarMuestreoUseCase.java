package com.agua.admin.muestreos.application.usecase;

public interface RegistrarMuestreoUseCase {
  DetalleMuestreo registrar(Long actorId, ComandoMuestreo comando);
}
