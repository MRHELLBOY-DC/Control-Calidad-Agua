package com.agua.files.archivos.domain.port;

import com.agua.files.archivos.domain.model.Archivo;
import java.io.*;
import java.util.*;

/** Publicacion indivisible de metadatos y bytes; proveedor reemplazable. */
public interface AlmacenArchivos {
  ArchivoTemporal preparar(InputStream entrada, long maximo);

  Archivo publicar(Archivo archivo, ArchivoTemporal temporal);

  Optional<Archivo> buscar(UUID id);

  InputStream abrir(UUID id) throws IOException;

  void eliminar(UUID id);
}
