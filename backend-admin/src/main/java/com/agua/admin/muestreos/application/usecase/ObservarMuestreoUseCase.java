package com.agua.admin.muestreos.application.usecase;

public interface ObservarMuestreoUseCase {
  DetalleMuestreo observar(Long actorId, Long id, String motivo);
}
