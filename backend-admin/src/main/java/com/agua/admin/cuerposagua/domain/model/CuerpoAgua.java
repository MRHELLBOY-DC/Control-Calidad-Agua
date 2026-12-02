package com.agua.admin.cuerposagua.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.cuerposagua.domain.valueobject.Coordenadas;
import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;

public record CuerpoAgua(
    Long id,
    String nombre,
    String descripcion,
    TipoCuerpoAgua tipo,
    Coordenadas coordenadas,
    Long comunidadId,
    java.time.LocalDateTime creadoEn,
    java.time.LocalDateTime actualizadoEn) {
  public CuerpoAgua {
    identidad(id);
    nombre = com.agua.admin.shared.domain.valueobject.NombreGeografico.normalizar(nombre);
    descripcion = texto(descripcion, 2000, "Descripcion");
    requerido(tipo);
    requerido(coordenadas);
    referencia(comunidadId);
    exigir((creadoEn == null) == (actualizadoEn == null), "Fechas de auditoria incompletas");
    if (creadoEn != null)
      exigir(!actualizadoEn.isBefore(creadoEn), "Actualizacion anterior a creacion");
  }

  public CuerpoAgua(
      Long id,
      String nombre,
      String descripcion,
      TipoCuerpoAgua tipo,
      Coordenadas coordenadas,
      Long comunidadId) {
    this(id, nombre, descripcion, tipo, coordenadas, comunidadId, null, null);
  }
}
