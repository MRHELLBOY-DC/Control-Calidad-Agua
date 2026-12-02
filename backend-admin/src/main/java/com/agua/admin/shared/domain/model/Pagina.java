package com.agua.admin.shared.domain.model;

import java.util.List;

public record Pagina<T>(List<T> contenido, int pagina, int tamano, long total) {
  public Pagina {
    contenido = List.copyOf(contenido);
  }
}
