package com.agua.admin.shared.domain.valueobject;

import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import java.math.BigDecimal;

public final class Validaciones {
  private Validaciones() {}

  public static void exigir(boolean condicion, String mensaje) {
    if (!condicion) throw new ReglaNegocioException(mensaje);
  }

  public static String texto(String valor, int maximo, String campo) {
    exigir(
        valor != null && !valor.isBlank() && valor.strip().length() <= maximo, campo + " invalido");
    return valor.strip();
  }

  public static Long referencia(Long id) {
    exigir(id != null && id > 0, "Referencia persistida obligatoria");
    return id;
  }

  public static void identidad(Long id) {
    exigir(id == null || id > 0, "ID invalido");
  }

  public static <T> T requerido(T valor) {
    exigir(valor != null, "Valor obligatorio");
    return valor;
  }

  public static BigDecimal decimal(BigDecimal n, int enteros, int escala, String campo) {
    exigir(n != null, campo + " obligatorio");
    var limpio = n.stripTrailingZeros();
    exigir(
        limpio.scale() <= escala && limpio.precision() - limpio.scale() <= enteros,
        campo + " excede la precision permitida");
    return n;
  }
}
