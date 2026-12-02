package com.agua.admin.shared.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

public record Paginacion(int pagina, int tamano) {
  public Paginacion {
    exigir(
        pagina >= 0 && tamano >= 1 && tamano <= 100,
        "Paginacion invalida: page >= 0, size entre 1 y 100");
  }
}
