package com.agua.admin.cuerposagua.infrastructure.web;

import com.agua.admin.cuerposagua.application.usecase.GestionarCuerposAgua;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.cuerposagua.infrastructure.web.dto.*;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cuerpos-agua")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CuerpoAguaController {
  private final GestionarCuerposAgua cuerpos;

  public CuerpoAguaController(GestionarCuerposAgua cuerpos) {
    this.cuerpos = cuerpos;
  }

  @PostMapping
  public ResponseEntity<CuerpoAguaResponse> registrar(@Valid @RequestBody CuerpoAguaRequest r) {
    var c = cuerpos.registrar(r.comando());
    return ResponseEntity.created(URI.create("/api/cuerpos-agua/" + c.cuerpo().id()))
        .body(CuerpoAguaResponse.de(c));
  }

  @PutMapping("/{id}")
  public CuerpoAguaResponse editar(
      @PathVariable @Positive Long id, @Valid @RequestBody CuerpoAguaRequest r) {
    return CuerpoAguaResponse.de(cuerpos.editar(id, r.comando()));
  }

  @GetMapping("/{id}")
  public CuerpoAguaResponse obtener(@PathVariable @Positive Long id) {
    return CuerpoAguaResponse.de(cuerpos.consultar(id));
  }

  @GetMapping
  public PaginaResponse<CuerpoAguaResponse> listar(
      @RequestParam(required = false) @Positive Long departamentoId,
      @RequestParam(required = false) @Positive Long municipioId,
      @RequestParam(required = false) @Positive Long comunidadId,
      @RequestParam(required = false) String nombre,
      @RequestParam(required = false) TipoCuerpoAgua tipo,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return PaginaResponse.de(
        cuerpos.listar(
            new FiltroCuerposAgua(departamentoId, municipioId, comunidadId, nombre, tipo),
            new Paginacion(page, size)),
        CuerpoAguaResponse::de);
  }
}
