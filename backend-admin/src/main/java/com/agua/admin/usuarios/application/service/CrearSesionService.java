package com.agua.admin.usuarios.application.service;

import com.agua.admin.usuarios.application.usecase.CrearSesion;
import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.domain.port.TokenEmisor;
import com.agua.admin.usuarios.domain.valueobject.TokenAcceso;
import org.springframework.stereotype.Service;

@Service
public class CrearSesionService implements CrearSesion {
  private final TokenEmisor tokens;

  public CrearSesionService(TokenEmisor tokens) {
    this.tokens = tokens;
  }

  public TokenAcceso ejecutar(IdentidadUsuario usuario) {
    return tokens.emitir(usuario);
  }
}
