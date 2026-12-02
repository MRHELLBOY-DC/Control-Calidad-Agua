package com.agua.admin.usuarios.domain.model;

import com.agua.admin.usuarios.domain.valueobject.Rol;

public record IdentidadUsuario(Long id, String nombre, String email, Rol rol, long tokenVersion) {
  public static IdentidadUsuario de(Usuario u) {
    return new IdentidadUsuario(u.id(), u.nombre(), u.correo().valor(), u.rol(), u.tokenVersion());
  }
}
