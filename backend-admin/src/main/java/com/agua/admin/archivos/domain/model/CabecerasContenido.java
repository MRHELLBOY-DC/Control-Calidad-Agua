package com.agua.admin.archivos.domain.model;

import java.util.Map;

public record CabecerasContenido(int estado, Map<String, String> cabeceras) {
  public CabecerasContenido {
    cabeceras = Map.copyOf(cabeceras);
  }
}
