package com.agua.admin.localidades.infrastructure.web;

import com.agua.admin.localidades.application.usecase.GestionarComunidades;
import com.agua.admin.localidades.infrastructure.web.dto.*;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comunidades")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ComunidadController {
  private final GestionarComunidades comunidades;

  public ComunidadController(GestionarComunidades comunidades) {
    this.comunidades = comunidades;
  }

  @PostMapping
  public ResponseEntity<ComunidadResponse> registrar(@Valid @RequestBody ComunidadRequest r) {
    var c = comunidades.registrar(r.nombre(), r.municipioId());
    return ResponseEntity.created(URI.create("/api/comunidades/" + c.id()))
        .body(ComunidadResponse.de(c));
  }

  @PutMapping("/{id}")
  public ComunidadResponse editar(
      @PathVariable @Positive Long id, @Valid @RequestBody ComunidadRequest r) {
    return ComunidadResponse.de(comunidades.editar(id, r.nombre(), r.municipioId()));
  }

  @GetMapping("/{id}")
  public ComunidadResponse obtener(@PathVariable @Positive Long id) {
    return ComunidadResponse.de(comunidades.consultar(id));
  }

  @GetMapping
  public PaginaResponse<ComunidadResponse> listar(
      @RequestParam(required = false) @Positive Long departamentoId,
      @RequestParam(required = false) @Positive Long municipioId,
      @RequestParam(required = false) String nombre,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return PaginaResponse.de(
        comunidades.listar(departamentoId, municipioId, nombre, new Paginacion(page, size)),
        ComunidadResponse::de);
  }
}
