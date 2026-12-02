package com.agua.admin.muestreos.application.usecase;

public interface EnviarMuestreoRevisionUseCase {
  DetalleMuestreo enviarRevision(Long actorId, Long id);
}
