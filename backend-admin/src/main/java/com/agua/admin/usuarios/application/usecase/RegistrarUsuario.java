package com.agua.admin.usuarios.application.usecase;

import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.Rol;

public interface RegistrarUsuario {
  Usuario ejecutar(String nombre, String apellido, String correo, char[] password, Rol rol);
}
