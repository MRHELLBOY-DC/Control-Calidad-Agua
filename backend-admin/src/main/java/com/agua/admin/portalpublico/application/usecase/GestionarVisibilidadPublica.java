package com.agua.admin.portalpublico.application.usecase;

import java.util.Set;

public interface GestionarVisibilidadPublica {
  void configurar(Long actor, Long cuerpo, Long archivo, boolean publico);

  Set<Long> publicos(Long actor, Long cuerpo);
}
