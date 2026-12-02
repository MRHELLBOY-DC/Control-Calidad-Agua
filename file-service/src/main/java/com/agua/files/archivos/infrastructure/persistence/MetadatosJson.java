package com.agua.files.archivos.infrastructure.persistence;

import com.agua.files.archivos.domain.model.Archivo;
import java.io.*;
import java.nio.file.*;
import tools.jackson.databind.json.JsonMapper;

/** Metadatos propios del servicio, publicados en la misma unidad atomica que el binario. */
public class MetadatosJson {
  private final JsonMapper json = JsonMapper.builder().build();

  public void guardar(Path directorio, Archivo archivo) throws IOException {
    Files.write(
        directorio.resolve("metadata.json"),
        json.writeValueAsBytes(archivo),
        StandardOpenOption.CREATE_NEW);
  }

  public Archivo leer(Path directorio) throws IOException {
    return json.readValue(Files.readAllBytes(directorio.resolve("metadata.json")), Archivo.class);
  }
}
