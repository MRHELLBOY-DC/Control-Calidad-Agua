package com.agua.admin.salidascampo.application.usecase;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import java.util.List;

public record DetalleSalidaCampo(SalidaCampo salida, List<CuerpoAgua> cuerposAgua) {
  public DetalleSalidaCampo {
    cuerposAgua = List.copyOf(cuerposAgua);
  }
}
