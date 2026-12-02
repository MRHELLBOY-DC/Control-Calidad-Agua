package com.agua.admin.reportes.infrastructure.web;

import com.agua.admin.reportes.application.usecase.ConsultarReportes;
import com.agua.admin.reportes.domain.model.LecturasReportes.*;
import com.agua.admin.shared.infrastructure.web.dto.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reportes")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ReporteController {
  private final ConsultarReportes servicio;

  public ReporteController(ConsultarReportes servicio) {
    this.servicio = servicio;
  }

  @GetMapping("/comunidades")
  public PaginaResponse<Territorial> comunidades(
      Authentication a, @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return PaginaResponse.de(
        servicio.territorios(Long.valueOf(a.getName()), false, q.filtro(), q.pagina()), v -> v);
  }

  @GetMapping("/comunidades/{id}")
  public Territorial comunidad(
      Authentication a,
      @PathVariable @Positive Long id,
      @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return servicio.comunidad(Long.valueOf(a.getName()), id, q.filtro());
  }

  @GetMapping("/cuerpos-agua")
  public PaginaResponse<Territorial> cuerpos(
      Authentication a, @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return PaginaResponse.de(
        servicio.territorios(Long.valueOf(a.getName()), true, q.filtro(), q.pagina()), v -> v);
  }

  @GetMapping("/turbidez")
  public PaginaResponse<Medicion> turbidez(
      Authentication a, @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return PaginaResponse.de(
        servicio.mediciones(Long.valueOf(a.getName()), false, q.filtro(), q.pagina()), v -> v);
  }

  @GetMapping("/caudal")
  public PaginaResponse<Medicion> caudal(
      Authentication a, @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return PaginaResponse.de(
        servicio.mediciones(Long.valueOf(a.getName()), true, q.filtro(), q.pagina()), v -> v);
  }

  @GetMapping("/salidas-campo")
  public PaginaResponse<Salida> salidas(
      Authentication a, @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return PaginaResponse.de(
        servicio.salidas(Long.valueOf(a.getName()), q.filtro(), q.pagina()), v -> v);
  }

  @GetMapping("/tecnicos")
  public PaginaResponse<Tecnico> tecnicos(
      Authentication a, @Valid @ModelAttribute ConsultaLecturaRequest q) {
    return PaginaResponse.de(
        servicio.tecnicos(Long.valueOf(a.getName()), q.filtro(), q.pagina()), v -> v);
  }
}
