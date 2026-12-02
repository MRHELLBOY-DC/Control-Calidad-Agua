package com.agua.admin.usuarios.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.usuarios.domain.valueobject.CorreoElectronico;
import com.agua.admin.usuarios.domain.valueobject.EstadoUsuario;
import com.agua.admin.usuarios.domain.valueobject.PasswordHash;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.time.LocalDateTime;

public record Usuario(
    Long id,
    String nombre,
    String apellido,
    CorreoElectronico correo,
    PasswordHash passwordHash,
    Rol rol,
    EstadoUsuario estado,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn,
    long tokenVersion) {
  public Usuario {
    identidad(id);
    exigir(tokenVersion >= 0, "Version de seguridad invalida");
    nombre = texto(nombre, 100, "Nombre");
    apellido = texto(apellido, 100, "Apellido");
    requerido(correo);
    requerido(passwordHash);
    requerido(rol);
    requerido(estado);
    requerido(creadoEn);
    requerido(actualizadoEn);
    exigir(!actualizadoEn.isBefore(creadoEn), "Actualizacion anterior a la creacion");
  }

  public Usuario(
      Long id,
      String nombre,
      String apellido,
      CorreoElectronico correo,
      PasswordHash hash,
      Rol rol,
      EstadoUsuario estado,
      LocalDateTime creado,
      LocalDateTime actualizado) {
    this(id, nombre, apellido, correo, hash, rol, estado, creado, actualizado, 0);
  }

  public Usuario editar(
      String nombre,
      String apellido,
      CorreoElectronico correo,
      Rol rol,
      PasswordHash hash,
      LocalDateTime ahora) {
    return new Usuario(
        id,
        nombre,
        apellido,
        correo,
        hash,
        rol,
        estado,
        creadoEn,
        ahora,
        Math.addExact(tokenVersion, 1));
  }

  public Usuario cambiarEstado(EstadoUsuario nuevo, LocalDateTime ahora) {
    if (estado == nuevo) return this;
    return new Usuario(
        id,
        nombre,
        apellido,
        correo,
        passwordHash,
        rol,
        nuevo,
        creadoEn,
        ahora,
        Math.addExact(tokenVersion, 1));
  }

  public void exigirTecnicoActivo() {
    exigir(rol == Rol.TECNICO && estado == EstadoUsuario.ACTIVO, "Se requiere tecnico activo");
  }

  public void exigirAdministradorActivo() {
    exigir(
        rol == Rol.ADMINISTRADOR && estado == EstadoUsuario.ACTIVO,
        "Se requiere administrador activo");
  }
}
