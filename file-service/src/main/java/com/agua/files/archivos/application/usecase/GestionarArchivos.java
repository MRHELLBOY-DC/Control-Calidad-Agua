package com.agua.files.archivos.application.usecase;

import com.agua.files.archivos.domain.model.Archivo;
import java.io.*;
import java.util.UUID;

public interface GestionarArchivos {
  Archivo subir(UUID operacion, String nombre, String mime, Long responsable, InputStream entrada);

  Archivo metadata(UUID id);

  InputStream abrir(UUID id) throws IOException;

  void eliminar(UUID id);
}
