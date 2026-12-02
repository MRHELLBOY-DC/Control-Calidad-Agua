package com.agua.admin.muestreos.application.usecase;

import com.agua.admin.muestreos.domain.model.Muestreo;
import java.time.LocalDateTime;

public interface RegistrarMuestreo {
  Muestreo ejecutar(
      Long salidaId, Long tecnicoId, Long cuerpoId, LocalDateTime fecha, String observaciones);
}
