package com.agua.admin.usuarios.domain.port;

import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.domain.valueobject.TokenAcceso;

public interface TokenEmisor {
  TokenAcceso emitir(IdentidadUsuario usuario);
}
