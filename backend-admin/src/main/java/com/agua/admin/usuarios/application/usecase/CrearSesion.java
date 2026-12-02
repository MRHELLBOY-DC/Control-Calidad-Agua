package com.agua.admin.usuarios.application.usecase;

import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.domain.valueobject.TokenAcceso;

public interface CrearSesion {
  TokenAcceso ejecutar(IdentidadUsuario usuario);
}
