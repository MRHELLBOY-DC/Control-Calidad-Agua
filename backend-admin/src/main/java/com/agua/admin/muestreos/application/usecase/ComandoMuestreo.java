package com.agua.admin.muestreos.application.usecase;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.cuerposagua.domain.valueobject.ReferenciaMultimedia;
import com.agua.admin.muestreos.domain.valueobject.*;
import java.time.LocalDateTime;
import java.util.*;

public record ComandoMuestreo(
    Long salidaCampoId,
    Long cuerpoAguaId,
    LocalDateTime fechaMuestreo,
    String observaciones,
    MedicionTurbidez turbidez,
    MedicionCaudal caudal,
    List<ReferenciaMultimedia> archivos) {
  public ComandoMuestreo {
    referencia(salidaCampoId);
    referencia(cuerpoAguaId);
    requerido(fechaMuestreo);
    exigir(
        observaciones == null || observaciones.length() <= 2000,
        "Observaciones demasiado extensas");
    if (archivos != null) {
      archivos = List.copyOf(archivos);
      exigir(archivos.size() <= 100, "Maximo 100 archivos");
      exigir(
          archivos.stream().map(ReferenciaMultimedia::archivoExternoId).distinct().count()
              == archivos.size(),
          "Referencia duplicada");
    }
  }
}
