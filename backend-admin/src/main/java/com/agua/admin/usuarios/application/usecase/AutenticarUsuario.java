package com.agua.admin.usuarios.application.usecase;

import com.agua.admin.usuarios.domain.model.IdentidadUsuario;

public interface AutenticarUsuario {
  IdentidadUsuario ejecutar(String email, char[] password);
}
