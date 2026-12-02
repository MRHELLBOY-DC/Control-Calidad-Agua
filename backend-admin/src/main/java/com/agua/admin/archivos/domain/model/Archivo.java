package com.agua.admin.archivos.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.time.LocalDateTime;

/** Metadatos de referencia. Los bytes y la ruta fisica pertenecen a file-service. */
public record Archivo(
    Long id,
    String archivoExternoId,
    String nombreOriginal,
    String tipoMime,
    long tamano,
    String referenciaAlmacenamiento,
    LocalDateTime registradoEn,
    Long muestreoId,
    Long cuerpoAguaId,
    boolean gestionado) {
  public Archivo {
    identidad(id);
    archivoExternoId = texto(archivoExternoId, 128, "ID externo");
    nombreOriginal = texto(nombreOriginal, 255, "Nombre original");
    tipoMime = texto(tipoMime, 127, "MIME");
    referenciaAlmacenamiento = texto(referenciaAlmacenamiento, 512, "Referencia");
    requerido(registradoEn);
    exigir(tamano >= 0, "Tamano negativo");
    exigir(
        (muestreoId == null) != (cuerpoAguaId == null),
        "El archivo requiere exactamente un propietario");
    if (muestreoId != null) referencia(muestreoId);
    if (cuerpoAguaId != null) referencia(cuerpoAguaId);
  }

  public Archivo(
      Long id,
      String externo,
      String nombre,
      String mime,
      long tamano,
      String referencia,
      LocalDateTime fecha,
      Long muestreo,
      Long cuerpo) {
    this(id, externo, nombre, mime, tamano, referencia, fecha, muestreo, cuerpo, false);
  }
}
