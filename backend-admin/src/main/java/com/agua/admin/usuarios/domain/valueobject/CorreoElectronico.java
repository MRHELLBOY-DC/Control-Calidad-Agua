package com.agua.admin.usuarios.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import java.util.Locale;

public record CorreoElectronico(String valor) {
  public CorreoElectronico {
    valor = texto(valor, 254, "Correo").toLowerCase(Locale.ROOT);
    exigir(valor.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"), "Correo invalido");
  }
}
