package com.agua.admin.cuerposagua.application.usecase;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import java.util.List;

public record DetalleCuerpoAgua(CuerpoAgua cuerpo, List<Archivo> archivos) {
  public DetalleCuerpoAgua {
    archivos = List.copyOf(archivos);
  }
}
