package com.agua.admin.localidades.infrastructure.web;

import com.agua.admin.localidades.application.usecase.*;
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
@RequestMapping("/api/departamentos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class DepartamentoController {
  private final GestionarDepartamentos departamentos;
  private final GestionarMunicipios municipios;

  public DepartamentoController(
      GestionarDepartamentos departamentos, GestionarMunicipios municipios) {
    this.departamentos = departamentos;
    this.municipios = municipios;
  }

  @PostMapping
  public ResponseEntity<DepartamentoResponse> registrar(@Valid @RequestBody DepartamentoRequest r) {
    var d = departamentos.registrar(r.nombre());
    return ResponseEntity.created(URI.create("/api/departamentos/" + d.id()))
        .body(DepartamentoResponse.de(d));
  }

  @PutMapping("/{id}")
  public DepartamentoResponse editar(
      @PathVariable @Positive Long id, @Valid @RequestBody DepartamentoRequest r) {
    return DepartamentoResponse.de(departamentos.editar(id, r.nombre()));
  }

  @GetMapping("/{id}")
  public DepartamentoResponse obtener(@PathVariable @Positive Long id) {
    return DepartamentoResponse.de(departamentos.consultar(id));
  }

  @GetMapping
  public PaginaResponse<DepartamentoResponse> listar(
      @RequestParam(required = false) String nombre,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return PaginaResponse.de(
        departamentos.listar(nombre, new Paginacion(page, size)), DepartamentoResponse::de);
  }

  @GetMapping("/{id}/municipios")
  public PaginaResponse<MunicipioResponse> municipios(
      @PathVariable @Positive Long id,
      @RequestParam(required = false) String nombre,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    departamentos.consultar(id);
    return PaginaResponse.de(
        municipios.listar(id, nombre, new Paginacion(page, size)), MunicipioResponse::de);
  }
}
