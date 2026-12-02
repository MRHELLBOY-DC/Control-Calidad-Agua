package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.salidascampo.domain.model.SalidaCampo;

public interface GestionarSalida {
  SalidaCampo guardar(SalidaCampo salida);

  void eliminar(Long id);
}
