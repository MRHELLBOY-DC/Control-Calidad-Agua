package com.agua.admin.cuerposagua.application.usecase;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.shared.domain.valueobject.NombreGeografico;
import java.math.BigDecimal;
import java.util.List;

public record ComandoCuerpoAgua(
    String nombre,
    String descripcion,
    TipoCuerpoAgua tipo,
    BigDecimal latitud,
    BigDecimal longitud,
    Long comunidadId,
    List<ReferenciaMultimedia> archivos) {
  public ComandoCuerpoAgua {
    nombre = NombreGeografico.normalizar(nombre);
    descripcion = texto(descripcion, 2000, "Descripcion");
    requerido(tipo);
    referencia(comunidadId);
    new Coordenadas(latitud, longitud);
    if (archivos != null) {
      archivos = List.copyOf(archivos);
      exigir(archivos.size() <= 100, "Maximo 100 referencias");
      exigir(
          archivos.stream().map(ReferenciaMultimedia::archivoExternoId).distinct().count()
              == archivos.size(),
          "Identificador de archivo repetido en solicitud");
    }
  }
}
