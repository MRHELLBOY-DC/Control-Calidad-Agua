package com.agua.admin.salidascampo.application.service;

import com.agua.admin.salidascampo.application.usecase.GestionarSalida;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarSalidaService implements GestionarSalida {
  private final SalidaCampoRepository salidas;

  public GestionarSalidaService(SalidaCampoRepository salidas) {
    this.salidas = salidas;
  }

  public SalidaCampo guardar(SalidaCampo salida) {
    if (salida.id() != null) salidas.bloquearPorId(salida.id()).orElseThrow().exigirEditable();
    salida.administrador().exigirAdministradorActivo();
    salida.tecnicos().forEach(t -> t.exigirTecnicoActivo());
    return salidas.guardar(salida);
  }

  public void eliminar(Long id) {
    salidas.bloquearPorId(id).orElseThrow().exigirEliminable();
    salidas.eliminar(id);
  }
}
