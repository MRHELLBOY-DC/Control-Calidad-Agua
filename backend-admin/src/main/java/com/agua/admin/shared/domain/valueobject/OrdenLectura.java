package com.agua.admin.shared.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.util.*;

public record OrdenLectura(String campo, boolean ascendente) {
  public OrdenLectura {
    exigir(
        Set.of("id", "nombre", "fechaMuestreo", "fechaUltimoMuestreo", "publicadoEn", "tipo")
            .contains(campo),
        "Campo de orden no permitido");
  }

  public static OrdenLectura parse(String valor, String predeterminado, Set<String> permitidos) {
    if (valor == null) valor = predeterminado;
    var s = valor.split(",", -1);
    exigir(
        s.length == 2
            && permitidos.contains(s[0])
            && Set.of("asc", "desc").contains(s[1].toLowerCase(Locale.ROOT)),
        "Orden invalido");
    return new OrdenLectura(s[0], s[1].equalsIgnoreCase("asc"));
  }
}
