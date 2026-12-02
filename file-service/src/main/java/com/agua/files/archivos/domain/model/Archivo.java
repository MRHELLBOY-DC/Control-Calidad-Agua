package com.agua.files.archivos.domain.model;

import static com.agua.files.archivos.domain.exception.ArchivoException.Motivo.*;

import com.agua.files.archivos.domain.exception.ArchivoException;
import java.time.Instant;
import java.util.UUID;

public record Archivo(
    UUID id,
    String nombreOriginal,
    String nombreInterno,
    String tipoMime,
    String extension,
    long tamano,
    String rutaInterna,
    Long responsableId,
    Instant fechaCreacion,
    Estado estado,
    String sha256) {
  public enum Estado {
    ACTIVO,
    ELIMINADO
  }

  public Archivo {
    validarNombre(nombreOriginal);
    if (id == null
        || tamano <= 0
        || responsableId == null
        || responsableId <= 0
        || fechaCreacion == null
        || estado == null
        || sha256 == null
        || !sha256.matches("[0-9a-f]{64}"))
      throw new ArchivoException(INVALIDO, "Metadatos invalidos");
    if (!nombreInterno.equals(id + "." + extension)
        || !rutaInterna.equals(id + "/" + nombreInterno))
      throw new ArchivoException(INVALIDO, "Referencia interna invalida");
  }

  public static void validarNombre(String nombre) {
    if (nombre == null
        || nombre.isBlank()
        || nombre.length() > 255
        || nombre.equals(".")
        || nombre.contains("..")
        || nombre
            .codePoints()
            .anyMatch(
                c ->
                    Character.isISOControl(c)
                        || Character.getType(c) == Character.FORMAT
                        || c == 92
                        || c == 47
                        || c == 58
                        || c == 60
                        || c == 62
                        || c == 124
                        || c == 63
                        || c == 42
                        || c == 34))
      throw new ArchivoException(INVALIDO, "Nombre de archivo invalido");
  }
}
