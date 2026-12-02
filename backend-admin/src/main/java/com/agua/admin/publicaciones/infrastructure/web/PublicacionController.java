package com.agua.admin.publicaciones.infrastructure.web;

import com.agua.admin.publicaciones.application.usecase.GestionarPublicaciones;
import com.agua.admin.publicaciones.domain.model.*;
import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.web.dto.PaginaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.time.*;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class PublicacionController {
  private final GestionarPublicaciones casos;

  public PublicacionController(GestionarPublicaciones casos) {
    this.casos = casos;
  }

  public record Crear(
      @NotNull @Positive Long muestreoId,
      @NotBlank @Size(max = 200) String titulo,
      @Size(max = 12000) String articulo) {}

  public record Editar(
      @NotBlank @Size(max = 200) String titulo, @Size(max = 12000) String articulo) {}

  public record PublicacionAdministrativa(
      Long id,
      Long muestreoId,
      Long cuerpoAguaId,
      String titulo,
      String articulo,
      Long administradorId,
      LocalDateTime publicadoEn,
      LocalDateTime actualizadoEn,
      EstadoPublicacion estado,
      List<AccionPublicacion> historial) {
    static PublicacionAdministrativa de(Publicacion p) {
      return de(p, List.of());
    }

    static PublicacionAdministrativa de(Publicacion p, List<AccionPublicacion> h) {
      return new PublicacionAdministrativa(
          p.id(),
          p.muestreoId(),
          p.cuerpoAguaId(),
          p.titulo(),
          p.articulo(),
          p.administradorId(),
          p.publicadoEn(),
          p.actualizadoEn(),
          p.estado(),
          h);
    }
  }

  @PostMapping("/api/publicaciones")
  public ResponseEntity<PublicacionAdministrativa> crear(
      Authentication a, @Valid @RequestBody Crear c) {
    var p = casos.publicar(Long.valueOf(a.getName()), c.muestreoId(), c.titulo(), c.articulo());
    return ResponseEntity.created(URI.create("/api/publicaciones/" + p.id()))
        .body(PublicacionAdministrativa.de(p));
  }

  @PutMapping("/api/publicaciones/{id}")
  public PublicacionAdministrativa editar(
      Authentication a, @PathVariable @Positive Long id, @Valid @RequestBody Editar c) {
    return PublicacionAdministrativa.de(
        casos.editar(Long.valueOf(a.getName()), id, c.titulo(), c.articulo()));
  }

  @PatchMapping("/api/publicaciones/{id}/retirar")
  public PublicacionAdministrativa retirar(Authentication a, @PathVariable @Positive Long id) {
    return PublicacionAdministrativa.de(casos.retirar(Long.valueOf(a.getName()), id));
  }

  @PatchMapping("/api/publicaciones/{id}/republicar")
  public PublicacionAdministrativa republicar(Authentication a, @PathVariable @Positive Long id) {
    return PublicacionAdministrativa.de(casos.republicar(Long.valueOf(a.getName()), id));
  }

  @GetMapping("/api/publicaciones/{id}")
  public PublicacionAdministrativa obtener(Authentication a, @PathVariable @Positive Long id) {
    Long actor = Long.valueOf(a.getName());
    return PublicacionAdministrativa.de(casos.obtener(actor, id), casos.acciones(actor, id));
  }

  @GetMapping("/api/publicaciones")
  public PaginaResponse<PublicacionAdministrativa> listar(
      Authentication a,
      @RequestParam(required = false) Long cuerpoAguaId,
      @RequestParam(required = false) EstadoPublicacion estado,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fechaInicio,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
          LocalDate fechaFin,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return PaginaResponse.de(
        casos.listar(
            Long.valueOf(a.getName()),
            new FiltroPublicaciones(cuerpoAguaId, estado, fechaInicio, fechaFin),
            new Paginacion(page, size)),
        PublicacionAdministrativa::de);
  }

  @GetMapping("/api/muestreos/pendientes-publicacion")
  public PaginaResponse<MuestreoPendiente> pendientes(
      Authentication a,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    return PaginaResponse.de(
        casos.pendientes(Long.valueOf(a.getName()), new Paginacion(page, size)), m -> m);
  }
}
