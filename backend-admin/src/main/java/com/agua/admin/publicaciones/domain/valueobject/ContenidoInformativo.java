package com.agua.admin.publicaciones.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

/** Texto plano: no HTML ni renderizado Markdown. */
public record ContenidoInformativo(String titulo, String articulo) {
  public ContenidoInformativo {
    titulo = texto(titulo, 200, "Titulo");
    if (articulo != null) {
      articulo = articulo.strip();
      if (articulo.isEmpty()) articulo = null;
    }
    exigir(articulo == null || articulo.length() <= 12000, "Articulo demasiado extenso");
    validar(titulo);
    if (articulo != null) validar(articulo);
  }

  private static void validar(String texto) {
    exigir(!texto.matches("(?s).*<\\s*[/!?A-Za-z].*"), "Solo se permite texto plano, sin HTML");
    exigir(
        texto
            .codePoints()
            .noneMatch(c -> Character.isISOControl(c) && c != 10 && c != 13 && c != 9),
        "Texto con controles no permitidos");
  }
}
