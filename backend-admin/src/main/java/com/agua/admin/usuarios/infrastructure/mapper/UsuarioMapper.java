package com.agua.admin.usuarios.infrastructure.mapper;

import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.CorreoElectronico;
import com.agua.admin.usuarios.domain.valueobject.PasswordHash;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import jakarta.persistence.EntityManager;

public final class UsuarioMapper {
  private UsuarioMapper() {}

  public static Usuario aDominio(UsuarioEntity e) {
    return new Usuario(
        e.getId(),
        e.getNombre(),
        e.getApellido(),
        new CorreoElectronico(e.getCorreo()),
        new PasswordHash(e.getPasswordHash()),
        e.getRol(),
        e.getEstado(),
        e.getCreadoEn(),
        e.getActualizadoEn(),
        e.getTokenVersion());
  }

  public static void copiar(Usuario m, UsuarioEntity e, EntityManager em) {
    e.setTokenVersion(m.tokenVersion());
    e.setNombre(m.nombre());
    e.setApellido(m.apellido());
    e.setCorreo(m.correo().valor());
    e.setPasswordHash(m.passwordHash().valor());
    e.setRol(m.rol());
    e.setEstado(m.estado());
    e.setCreadoEn(m.creadoEn());
    e.setActualizadoEn(m.actualizadoEn());
  }
}
