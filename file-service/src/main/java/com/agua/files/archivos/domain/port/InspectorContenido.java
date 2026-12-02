package com.agua.files.archivos.domain.port;

import com.agua.files.archivos.domain.model.FormatoArchivo;

public interface InspectorContenido {
  FormatoArchivo inspeccionar(ArchivoTemporal temporal);
}
