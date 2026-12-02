package com.agua.admin.shared.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.text.Normalizer;

/** Conserva mayusculas y acentos; compacta todos los espacios Unicode. */
public final class NombreGeografico {
  private NombreGeografico() {}

  public static String normalizar(String valor) {
    exigir(valor != null, "Nombre obligatorio");
    var nombre =
        Normalizer.normalize(valor, Normalizer.Form.NFC).replaceAll("(?U)\\s+", " ").strip();
    exigir(
        nombre.codePoints().noneMatch(Character::isISOControl), "Nombre con caracteres de control");
    return texto(nombre, 150, "Nombre");
  }

  public static String filtro(String valor) {
    if (valor == null) return null;
    var texto =
        Normalizer.normalize(valor, Normalizer.Form.NFC).replaceAll("(?U)\\s+", " ").strip();
    return texto.isEmpty() ? null : normalizar(texto);
  }
}
