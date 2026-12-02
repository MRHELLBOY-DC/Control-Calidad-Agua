package com.agua.files.archivos.application.service;

import static com.agua.files.archivos.domain.exception.ArchivoException.Motivo.*;

import com.agua.files.archivos.application.usecase.GestionarArchivos;
import com.agua.files.archivos.domain.exception.ArchivoException;
import com.agua.files.archivos.domain.model.*;
import com.agua.files.archivos.domain.port.*;
import java.io.*;
import java.time.*;
import java.util.*;

public class GestionarArchivosService implements GestionarArchivos {
  private final AlmacenArchivos almacen;
  private final InspectorContenido inspector;
  private final Clock clock;
  private final long maxImagen, maxVideo;

  public GestionarArchivosService(
      AlmacenArchivos almacen,
      InspectorContenido inspector,
      Clock clock,
      long maxImagen,
      long maxVideo) {
    this.almacen = almacen;
    this.inspector = inspector;
    this.clock = clock;
    this.maxImagen = maxImagen;
    this.maxVideo = maxVideo;
  }

  public Archivo subir(
      UUID operacion, String nombre, String mime, Long responsable, InputStream entrada) {
    Archivo.validarNombre(nombre);
    if (responsable == null || responsable <= 0)
      throw new ArchivoException(INVALIDO, "Responsable obligatorio");
    try (var temporal = almacen.preparar(entrada, Math.max(maxImagen, maxVideo))) {
      var formato = inspector.inspeccionar(temporal);
      formato.validarDeclaracion(nombre, mime);
      if (temporal.tamano() > (formato.imagen() ? maxImagen : maxVideo))
        throw new ArchivoException(TAMANO, "Archivo supera el limite de su formato");
      var id = operacion == null ? UUID.randomUUID() : operacion;
      var interno = id + "." + formato.extension();
      return almacen.publicar(
          new Archivo(
              id,
              nombre,
              interno,
              formato.mime(),
              formato.extension(),
              temporal.tamano(),
              id + "/" + interno,
              responsable,
              clock.instant(),
              Archivo.Estado.ACTIVO,
              temporal.sha256()),
          temporal);
    }
  }

  public Archivo metadata(UUID id) {
    return almacen
        .buscar(id)
        .orElseThrow(() -> new ArchivoException(NO_ENCONTRADO, "Archivo no encontrado"));
  }

  public InputStream abrir(UUID id) throws IOException {
    metadata(id);
    return almacen.abrir(id);
  }

  public void eliminar(UUID id) {
    almacen.eliminar(id);
  }
}
