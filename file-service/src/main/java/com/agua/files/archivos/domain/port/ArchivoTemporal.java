package com.agua.files.archivos.domain.port;

import java.io.*;

public interface ArchivoTemporal extends AutoCloseable {
  InputStream abrir() throws IOException;

  long tamano();

  String sha256();

  void close();
}
