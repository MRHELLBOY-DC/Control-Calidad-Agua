package com.agua.admin.usuarios.infrastructure.web;

import com.agua.admin.usuarios.application.usecase.*;
import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.infrastructure.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthenticationManager manager;
  private final CrearSesion sesiones;
  private final GestionarUsuarios usuarios;

  public AuthController(
      AuthenticationManager manager, CrearSesion sesiones, GestionarUsuarios usuarios) {
    this.manager = manager;
    this.sesiones = sesiones;
    this.usuarios = usuarios;
  }

  @PostMapping("/login")
  public LoginResponse login(@Valid @RequestBody LoginRequest request) {
    var resultado =
        manager.authenticate(
            UsernamePasswordAuthenticationToken.unauthenticated(
                request.email(), request.password().toCharArray()));
    var identidad = (IdentidadUsuario) resultado.getPrincipal();
    return LoginResponse.de(sesiones.ejecutar(identidad), identidad);
  }

  @GetMapping("/me")
  public UsuarioResponse perfil(Authentication auth) {
    return UsuarioResponse.de(usuarios.consultar(Long.valueOf(auth.getName())));
  }
}
