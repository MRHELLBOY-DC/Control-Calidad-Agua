package com.agua.admin.usuarios.domain.model;

import java.util.List;

public record PaginaUsuarios(List<Usuario> elementos, int pagina, int tamano, long total) {
  public PaginaUsuarios {
    elementos = List.copyOf(elementos);
  }
}
