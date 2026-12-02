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
@RequestMapping("/api/municipios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class MunicipioController {
  private final GestionarMunicipios municipios;
  private final GestionarComunidades comunidades;

  public MunicipioController(GestionarMunicipios municipios, GestionarComunidades comunidades) {
    this.municipios = municipios;
    this.comunidades = comunidades;
  }

  @PostMapping
  public ResponseEntity<MunicipioResponse> registrar(@Valid @RequestBody MunicipioRequest r) {
    var m = municipios.registrar(r.nombre(), r.departamentoId());
    return ResponseEntity.created(URI.create("/api/municipios/" + m.id()))
        .body(MunicipioResponse.de(m));
  }

  @PutMapping("/{id}")
  public MunicipioResponse editar(
      @PathVariable @Positive Long id, @Valid @RequestBody MunicipioRequest r) {
    return MunicipioResponse.de(municipios.editar(id, r.nombre(), r.departamentoId()));
  }

  @GetMapping("/{id}")
  public MunicipioResponse obtener(@PathVariable @Positive Long id) {
    return MunicipioResponse.de(municipios.consultar(id));
  }

  @GetMapping
  public PaginaResponse<MunicipioResponse> listar(
      @RequestParam(required = false) @Positive Long departamentoId,
      @RequestParam(required = false) String nombre,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return PaginaResponse.de(
        municipios.listar(departamentoId, nombre, new Paginacion(page, size)),
        MunicipioResponse::de);
  }

  @GetMapping("/{id}/comunidades")
  public PaginaResponse<ComunidadResponse> comunidades(
      @PathVariable @Positive Long id,
      @RequestParam(required = false) String nombre,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    municipios.consultar(id);
    return PaginaResponse.de(
        comunidades.listar(null, id, nombre, new Paginacion(page, size)), ComunidadResponse::de);
  }
}
