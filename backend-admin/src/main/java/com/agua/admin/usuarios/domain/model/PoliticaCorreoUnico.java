package com.agua.admin.usuarios.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.CorreoElectronico;

/** La restriccion UNIQUE del almacenamiento resuelve tambien las carreras concurrentes. */
public final class PoliticaCorreoUnico {
  private final UsuarioRepository usuarios;

  public PoliticaCorreoUnico(UsuarioRepository usuarios) {
    this.usuarios = usuarios;
  }

  public void validarNuevo(CorreoElectronico correo) {
    if (usuarios.existeCorreo(correo))
      throw new com.agua.admin.usuarios.domain.exception.ConflictoUsuarioException(
          "Correo ya registrado");
  }
}
