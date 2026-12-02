package com.agua.admin.cuerposagua.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.util.Locale;

/** Metadatos de referencia; nunca bytes ni una ruta local que deba abrir el backend. */
public record ReferenciaMultimedia(
    String archivoExternoId,
    String nombreOriginal,
    String tipoMime,
    long tamano,
    String referenciaAlmacenamiento) {
  public ReferenciaMultimedia {
    archivoExternoId = texto(archivoExternoId, 128, "ID externo");
    nombreOriginal = texto(nombreOriginal, 255, "Nombre original");
    tipoMime = texto(tipoMime, 127, "Tipo MIME").toLowerCase(Locale.ROOT);
    exigir(
        tipoMime.matches("(?:image|video)/[a-z0-9!#$&^_.+\\-]+"),
        "Solo referencias de imagenes y videos");
    exigir(tamano >= 0, "Tamano negativo");
    referenciaAlmacenamiento = texto(referenciaAlmacenamiento, 512, "Referencia");
  }
}
