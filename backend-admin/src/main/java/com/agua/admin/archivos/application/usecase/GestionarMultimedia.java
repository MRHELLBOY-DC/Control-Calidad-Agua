package com.agua.admin.archivos.application.usecase;

import com.agua.admin.archivos.domain.model.*;
import com.agua.admin.archivos.domain.model.OperacionArchivo.TipoRecurso;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;

public interface GestionarMultimedia {
  Archivo subir(
      Long actor,
      TipoRecurso tipo,
      Long recurso,
      String nombre,
      String mime,
      long tamano,
      InputStream contenido);

  List<Archivo> listar(Long actor, TipoRecurso tipo, Long recurso);

  void contenido(
      Long actor,
      TipoRecurso tipo,
      Long recurso,
      Long archivo,
      String range,
      boolean descargar,
      Consumer<CabecerasContenido> cabeceras,
      OutputStream destino);

  boolean eliminar(Long actor, TipoRecurso tipo, Long recurso, Long archivo);

  Optional<Long> imagenPrincipal(Long actor, Long cuerpo);

  void seleccionarPrincipal(Long actor, Long cuerpo, Long archivo);

  void recuperarPendientes();
}
