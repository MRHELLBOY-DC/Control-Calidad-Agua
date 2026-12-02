package com.agua.files.archivos.domain.model;

import static com.agua.files.archivos.domain.exception.ArchivoException.Motivo.*;

import com.agua.files.archivos.domain.exception.ArchivoException;
import java.util.*;

public enum FormatoArchivo {
  JPEG("image/jpeg", "jpg"),
  PNG("image/png", "png"),
  WEBP("image/webp", "webp"),
  MP4("video/mp4", "mp4"),
  WEBM("video/webm", "webm");
  private final String mime, extension;

  FormatoArchivo(String mime, String extension) {
    this.mime = mime;
    this.extension = extension;
  }

  public String mime() {
    return mime;
  }

  public String extension() {
    return extension;
  }

  public boolean imagen() {
    return mime.startsWith("image/");
  }

  public void validarDeclaracion(String nombre, String declarado) {
    String ext = nombre.substring(nombre.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    if (!(ext.equals(extension) || this == JPEG && ext.equals("jpeg")))
      throw new ArchivoException(FORMATO, "Extension no coincide con el contenido");
    if (declarado == null || !mime.equals(declarado.toLowerCase(Locale.ROOT)))
      throw new ArchivoException(FORMATO, "MIME declarado no coincide con el contenido");
  }
}
