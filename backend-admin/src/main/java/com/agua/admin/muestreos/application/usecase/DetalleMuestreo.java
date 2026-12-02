package com.agua.admin.muestreos.application.usecase;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.muestreos.domain.model.*;
import java.util.List;

public record DetalleMuestreo(
    Muestreo muestreo,
    AnalisisTurbidez turbidez,
    AnalisisCaudal caudal,
    List<Archivo> archivos,
    List<RevisionMuestreo> historial) {
  public DetalleMuestreo {
    archivos = List.copyOf(archivos);
    historial = List.copyOf(historial);
  }
}
