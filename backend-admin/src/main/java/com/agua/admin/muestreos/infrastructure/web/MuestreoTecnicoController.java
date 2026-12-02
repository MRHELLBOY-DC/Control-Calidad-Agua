package com.agua.admin.muestreos.infrastructure.web;

import com.agua.admin.muestreos.application.usecase.*;
import com.agua.admin.muestreos.infrastructure.web.dto.*;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@PreAuthorize("hasRole('TECNICO')")
public class MuestreoTecnicoController {
  private final RegistrarMuestreoUseCase registrar;
  private final EditarMuestreoUseCase editar;
  private final ObtenerMuestreoUseCase obtener;
  private final ListarMuestreosTecnicoUseCase listar;
  private final EnviarMuestreoRevisionUseCase enviar;

  public MuestreoTecnicoController(
      RegistrarMuestreoUseCase registrar,
      EditarMuestreoUseCase editar,
      ObtenerMuestreoUseCase obtener,
      ListarMuestreosTecnicoUseCase listar,
      EnviarMuestreoRevisionUseCase enviar) {
    this.registrar = registrar;
    this.editar = editar;
    this.obtener = obtener;
    this.listar = listar;
    this.enviar = enviar;
  }

  @PostMapping("/api/tecnico/muestreos")
  public ResponseEntity<MuestreoResponse> registrar(
      Authentication a, @Valid @RequestBody MuestreoRequest r) {
    var d = registrar.registrar(Long.valueOf(a.getName()), r.comando());
    return ResponseEntity.created(URI.create("/api/tecnico/muestreos/" + d.muestreo().id()))
        .body(MuestreoResponse.de(d));
  }

  @PutMapping("/api/tecnico/muestreos/{id}")
  public MuestreoResponse editar(
      Authentication a, @PathVariable @Positive Long id, @Valid @RequestBody MuestreoRequest r) {
    return MuestreoResponse.de(editar.editar(Long.valueOf(a.getName()), id, r.comando()));
  }

  @GetMapping("/api/tecnico/muestreos/{id}")
  public MuestreoResponse obtener(Authentication a, @PathVariable @Positive Long id) {
    return MuestreoResponse.de(obtener.obtener(Long.valueOf(a.getName()), id));
  }

  @GetMapping("/api/tecnico/muestreos")
  public PaginaResponse<MuestreoResponse> listar(
      Authentication a, @Valid @ModelAttribute ConsultaMuestreosRequest q) {
    return PaginaResponse.de(
        listar.listarPropios(Long.valueOf(a.getName()), q.filtro(), q.pagina(), q.orden()),
        MuestreoResponse::de);
  }

  @GetMapping("/api/tecnico/salidas-campo/{id}/muestreos")
  public PaginaResponse<MuestreoResponse> porSalida(
      Authentication a,
      @PathVariable @Positive Long id,
      @Valid @ModelAttribute ConsultaMuestreosRequest q) {
    return PaginaResponse.de(
        listar.listarPropiosPorSalida(
            Long.valueOf(a.getName()), id, q.filtro(), q.pagina(), q.orden()),
        MuestreoResponse::de);
  }

  @PatchMapping("/api/tecnico/muestreos/{id}/enviar-revision")
  public MuestreoResponse enviar(Authentication a, @PathVariable @Positive Long id) {
    return MuestreoResponse.de(enviar.enviarRevision(Long.valueOf(a.getName()), id));
  }
}
