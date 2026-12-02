package com.agua.admin.muestreos.infrastructure.web;

import com.agua.admin.muestreos.application.usecase.*;
import com.agua.admin.muestreos.infrastructure.web.dto.*;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class MuestreoController {
  private final ObtenerMuestreoUseCase obtener;
  private final ListarMuestreosUseCase listar;
  private final AprobarMuestreoUseCase aprobar;
  private final ObservarMuestreoUseCase observar;

  public MuestreoController(
      ObtenerMuestreoUseCase obtener,
      ListarMuestreosUseCase listar,
      AprobarMuestreoUseCase aprobar,
      ObservarMuestreoUseCase observar) {
    this.obtener = obtener;
    this.listar = listar;
    this.aprobar = aprobar;
    this.observar = observar;
  }

  @GetMapping("/api/muestreos")
  public PaginaResponse<MuestreoResponse> listar(
      Authentication a, @Valid @ModelAttribute ConsultaMuestreosRequest q) {
    return PaginaResponse.de(
        listar.listar(Long.valueOf(a.getName()), q.filtro(), q.pagina(), q.orden()),
        MuestreoResponse::de);
  }

  @GetMapping("/api/muestreos/{id}")
  public MuestreoResponse obtener(Authentication a, @PathVariable @Positive Long id) {
    return MuestreoResponse.de(obtener.obtener(Long.valueOf(a.getName()), id));
  }

  @PatchMapping("/api/muestreos/{id}/aprobar")
  public MuestreoResponse aprobar(Authentication a, @PathVariable @Positive Long id) {
    return MuestreoResponse.de(aprobar.aprobar(Long.valueOf(a.getName()), id));
  }

  @PatchMapping("/api/muestreos/{id}/observar")
  public MuestreoResponse observar(
      Authentication a,
      @PathVariable @Positive Long id,
      @Valid @RequestBody ObservarMuestreoRequest r) {
    return MuestreoResponse.de(observar.observar(Long.valueOf(a.getName()), id, r.motivo()));
  }

  @GetMapping("/api/salidas-campo/{id}/muestreos")
  public PaginaResponse<MuestreoResponse> porSalida(
      Authentication a,
      @PathVariable @Positive Long id,
      @Valid @ModelAttribute ConsultaMuestreosRequest q) {
    return PaginaResponse.de(
        listar.listarPorSalida(Long.valueOf(a.getName()), id, q.filtro(), q.pagina(), q.orden()),
        MuestreoResponse::de);
  }

  @GetMapping("/api/cuerpos-agua/{id}/muestreos")
  public PaginaResponse<MuestreoResponse> porCuerpo(
      Authentication a,
      @PathVariable @Positive Long id,
      @Valid @ModelAttribute ConsultaMuestreosRequest q) {
    return PaginaResponse.de(
        listar.listarPorCuerpo(Long.valueOf(a.getName()), id, q.filtro(), q.pagina(), q.orden()),
        MuestreoResponse::de);
  }
}
