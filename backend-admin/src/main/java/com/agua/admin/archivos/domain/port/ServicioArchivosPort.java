package com.agua.admin.archivos.domain.port;

import com.agua.admin.archivos.domain.model.*;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;

public interface ServicioArchivosPort {
  ArchivoRemoto subir(
      UUID operacion, Long actor, String nombre, String mime, long tamano, InputStream contenido);

  ArchivoRemoto metadata(UUID id);

  void contenido(
      UUID id,
      String range,
      boolean descargar,
      Consumer<CabecerasContenido> cabeceras,
      OutputStream destino);

  void eliminar(UUID id);
}
