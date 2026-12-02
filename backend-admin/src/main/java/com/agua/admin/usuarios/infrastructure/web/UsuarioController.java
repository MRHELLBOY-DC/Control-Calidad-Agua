package com.agua.admin.usuarios.infrastructure.web;

import com.agua.admin.usuarios.application.usecase.*;
import com.agua.admin.usuarios.infrastructure.web.dto.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuarioController {
  private final RegistrarUsuario registrar;
  private final GestionarUsuarios usuarios;

  public UsuarioController(RegistrarUsuario registrar, GestionarUsuarios usuarios) {
    this.registrar = registrar;
    this.usuarios = usuarios;
  }

  @PostMapping
  public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody CrearUsuarioRequest request) {
    var u =
        registrar.ejecutar(
            request.nombre(),
            request.apellido(),
            request.email(),
            request.password().toCharArray(),
            request.rol());
    return ResponseEntity.created(URI.create("/api/usuarios/" + u.id()))
        .body(UsuarioResponse.de(u));
  }

  @GetMapping
  public UsuariosPageResponse listar(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return UsuariosPageResponse.de(usuarios.listar(page, size));
  }

  @GetMapping("/{id}")
  public UsuarioResponse consultar(@PathVariable @Positive Long id) {
    return UsuarioResponse.de(usuarios.consultar(id));
  }

  @PutMapping("/{id}")
  public UsuarioResponse editar(
      @PathVariable @Positive Long id, @Valid @RequestBody EditarUsuarioRequest r) {
    return UsuarioResponse.de(
        usuarios.editar(
            id,
            r.nombre(),
            r.apellido(),
            r.email(),
            r.rol(),
            r.password() == null ? null : r.password().toCharArray()));
  }

  @PatchMapping("/{id}/estado")
  public UsuarioResponse estado(
      @PathVariable @Positive Long id, @Valid @RequestBody EstadoUsuarioRequest r) {
    return UsuarioResponse.de(usuarios.cambiarEstado(id, r.estado()));
  }
}
