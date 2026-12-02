package com.agua.admin;

import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

final class Fixtures {
  static BigDecimal n(String n) {
    return new BigDecimal(n);
  }

  static Usuario usuario(long id, Rol rol) {
    String b = Base64.getEncoder().encodeToString(new byte[32]);
    var fecha = LocalDateTime.of(2026, 11, 29, 10, 0);
    return new Usuario(
        id,
        "Nombre",
        "Apellido",
        new CorreoElectronico("u" + id + "@example.test"),
        new PasswordHash("pbkdf2-sha256$600000$" + b + "$" + b),
        rol,
        EstadoUsuario.ACTIVO,
        fecha,
        fecha);
  }

  static SalidaCampo salida(long muestreos) {
    return new SalidaCampo(
        1L,
        "Salida de prueba",
        new PeriodoSalida(LocalDate.of(2026, 11, 29), LocalDate.of(2026, 11, 30)),
        EstadoSalida.PROGRAMADA,
        usuario(1, Rol.ADMINISTRADOR),
        Set.of(usuario(2, Rol.TECNICO)),
        Set.of(10L),
        muestreos);
  }
}
