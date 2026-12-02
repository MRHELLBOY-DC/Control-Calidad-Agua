package com.agua.admin.salidascampo.infrastructure.web;

import com.agua.admin.salidascampo.application.usecase.*;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.salidascampo.infrastructure.web.dto.*;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tecnico/salidas-campo")
@PreAuthorize("hasRole('TECNICO')")
public class SalidaCampoTecnicoController {
  private final ListarSalidasTecnicoUseCase listar;
  private final ObtenerSalidaTecnicoUseCase obtener;

  public SalidaCampoTecnicoController(
      ListarSalidasTecnicoUseCase listar, ObtenerSalidaTecnicoUseCase obtener) {
    this.listar = listar;
    this.obtener = obtener;
  }

  @GetMapping("/{id}")
  public SalidaCampoResponse obtener(Authentication auth, @PathVariable @Positive Long id) {
    return SalidaCampoResponse.de(obtener.obtenerAsignada(Long.valueOf(auth.getName()), id));
  }

  @GetMapping
  public PaginaResponse<SalidaCampoResponse> listar(
      Authentication auth,
      @RequestParam(required = false) EstadoSalida estado,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fechaDesde,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fechaHasta,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "fechaInicio,desc") String sort) {
    return PaginaResponse.de(
        listar.listarAsignadas(
            Long.valueOf(auth.getName()),
            new FiltroSalidasTecnico(estado, fechaDesde, fechaHasta),
            new Paginacion(page, size),
            OrdenSalidaRequest.parse(sort)),
        SalidaCampoResponse::de);
  }
}
