package com.agua.admin.portalpublico.infrastructure.web;

import com.agua.admin.portalpublico.application.usecase.GestionarVisibilidadPublica;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class VisibilidadPublicaController {
  private final GestionarVisibilidadPublica servicio;

  public VisibilidadPublicaController(GestionarVisibilidadPublica servicio) {
    this.servicio = servicio;
  }

  public record Visibilidad(@NotNull Boolean publico) {}

  @PatchMapping("/api/cuerpos-agua/{id}/archivos/{archivoId}/visibilidad-publica")
  public ResponseEntity<Void> configurar(
      Authentication a,
      @PathVariable @Positive Long id,
      @PathVariable @Positive Long archivoId,
      @Valid @RequestBody Visibilidad r) {
    servicio.configurar(Long.valueOf(a.getName()), id, archivoId, r.publico());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/api/cuerpos-agua/{id}/archivos-publicos")
  public Set<Long> publicos(Authentication a, @PathVariable @Positive Long id) {
    return servicio.publicos(Long.valueOf(a.getName()), id);
  }
}
