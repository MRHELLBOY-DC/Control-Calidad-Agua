package com.agua.admin.salidascampo.infrastructure.web;

import com.agua.admin.salidascampo.application.usecase.*;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.salidascampo.infrastructure.web.dto.*;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/salidas-campo")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class SalidaCampoController {
  private final CrearSalidaCampoUseCase crear;
  private final EditarSalidaCampoUseCase editar;
  private final EliminarSalidaCampoUseCase eliminar;
  private final ObtenerSalidaCampoUseCase obtener;
  private final ListarSalidasCampoUseCase listar;
  private final CambiarEstadoSalidaCampoUseCase estados;

  public SalidaCampoController(
      CrearSalidaCampoUseCase crear,
      EditarSalidaCampoUseCase editar,
      EliminarSalidaCampoUseCase eliminar,
      ObtenerSalidaCampoUseCase obtener,
      ListarSalidasCampoUseCase listar,
      CambiarEstadoSalidaCampoUseCase estados) {
    this.crear = crear;
    this.editar = editar;
    this.eliminar = eliminar;
    this.obtener = obtener;
    this.listar = listar;
    this.estados = estados;
  }

  @PostMapping
  public ResponseEntity<SalidaCampoResponse> crear(
      Authentication auth, @Valid @RequestBody PlanSalidaRequest r) {
    var s = crear.crear(Long.valueOf(auth.getName()), r.plan());
    return ResponseEntity.created(URI.create("/api/salidas-campo/" + s.salida().id()))
        .body(SalidaCampoResponse.de(s));
  }

  @PutMapping("/{id}")
  public SalidaCampoResponse editar(
      Authentication auth,
      @PathVariable @Positive Long id,
      @Valid @RequestBody PlanSalidaRequest r) {
    return SalidaCampoResponse.de(editar.editar(Long.valueOf(auth.getName()), id, r.plan()));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> eliminar(Authentication auth, @PathVariable @Positive Long id) {
    eliminar.eliminar(Long.valueOf(auth.getName()), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}")
  public SalidaCampoResponse obtener(Authentication auth, @PathVariable @Positive Long id) {
    return SalidaCampoResponse.de(obtener.obtener(Long.valueOf(auth.getName()), id));
  }

  @PatchMapping("/{id}/estado")
  public SalidaCampoResponse estado(
      Authentication auth,
      @PathVariable @Positive Long id,
      @Valid @RequestBody EstadoSalidaRequest r) {
    return SalidaCampoResponse.de(
        estados.cambiarEstado(Long.valueOf(auth.getName()), id, r.estado()));
  }

  @GetMapping
  public PaginaResponse<SalidaCampoResponse> listar(
      Authentication auth,
      @RequestParam(required = false) @Positive Long departamentoId,
      @RequestParam(required = false) @Positive Long municipioId,
      @RequestParam(required = false) @Positive Long comunidadId,
      @RequestParam(required = false) @Positive Long cuerpoAguaId,
      @RequestParam(required = false) @Positive Long tecnicoId,
      @RequestParam(required = false) EstadoSalida estado,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fechaDesde,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fechaHasta,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "fechaInicio,desc") String sort) {
    return PaginaResponse.de(
        listar.listar(
            Long.valueOf(auth.getName()),
            new FiltroSalidasCampo(
                departamentoId,
                municipioId,
                comunidadId,
                cuerpoAguaId,
                tecnicoId,
                estado,
                fechaDesde,
                fechaHasta),
            new Paginacion(page, size),
            OrdenSalidaRequest.parse(sort)),
        SalidaCampoResponse::de);
  }
}
