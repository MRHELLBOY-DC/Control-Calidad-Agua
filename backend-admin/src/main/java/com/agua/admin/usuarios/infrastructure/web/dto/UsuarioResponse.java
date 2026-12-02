package com.agua.admin.usuarios.infrastructure.web.dto;

import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.LocalDateTime;

public record UsuarioResponse(
    Long id,
    String nombre,
    String apellido,
    String email,
    Rol rol,
    EstadoUsuario estado,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn) {
  public static UsuarioResponse de(Usuario u) {
    return new UsuarioResponse(
        u.id(),
        u.nombre(),
        u.apellido(),
        u.correo().valor(),
        u.rol(),
        u.estado(),
        u.creadoEn(),
        u.actualizadoEn());
  }
}
