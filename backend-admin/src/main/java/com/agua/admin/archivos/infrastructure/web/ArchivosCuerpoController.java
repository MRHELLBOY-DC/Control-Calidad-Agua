package com.agua.admin.archivos.infrastructure.web;

import com.agua.admin.archivos.application.usecase.GestionarMultimedia;
import com.agua.admin.archivos.domain.model.OperacionArchivo.TipoRecurso;
import com.agua.admin.archivos.infrastructure.web.dto.MultimediaResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.io.*;
import java.net.URI;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/cuerpos-agua/{id}")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ArchivosCuerpoController {
  private final GestionarMultimedia archivos;

  public ArchivosCuerpoController(GestionarMultimedia archivos) {
    this.archivos = archivos;
  }

  public record Galeria(List<MultimediaResponse> archivos, Long imagenPrincipalId) {}

  public record ImagenPrincipal(@Positive Long archivoId) {}

  @PostMapping(value = "/archivos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<MultimediaResponse> subir(
      Authentication auth, @PathVariable @Positive Long id, @RequestPart("file") MultipartFile file)
      throws IOException {
    try (var in = file.getInputStream()) {
      var a =
          archivos.subir(
              Long.valueOf(auth.getName()),
              TipoRecurso.CUERPO_AGUA,
              id,
              file.getOriginalFilename(),
              file.getContentType(),
              file.getSize(),
              in);
      return ResponseEntity.created(
              URI.create("/api/cuerpos-agua/" + id + "/archivos/" + a.id() + "/contenido"))
          .body(MultimediaResponse.de(a));
    }
  }

  @GetMapping("/archivos")
  public Galeria listar(Authentication a, @PathVariable @Positive Long id) {
    Long actor = Long.valueOf(a.getName());
    return new Galeria(
        archivos.listar(actor, TipoRecurso.CUERPO_AGUA, id).stream()
            .map(MultimediaResponse::de)
            .toList(),
        archivos.imagenPrincipal(actor, id).orElse(null));
  }

  @GetMapping("/archivos/{archivoId}/contenido")
  public void contenido(
      Authentication a,
      @PathVariable @Positive Long id,
      @PathVariable @Positive Long archivoId,
      @RequestHeader(value = "Range", required = false) String range,
      @RequestParam(defaultValue = "false") boolean descargar,
      HttpServletResponse res)
      throws IOException {
    archivos.contenido(
        Long.valueOf(a.getName()),
        TipoRecurso.CUERPO_AGUA,
        id,
        archivoId,
        range,
        descargar,
        h -> {
          res.setStatus(h.estado());
          h.cabeceras().forEach(res::setHeader);
        },
        res.getOutputStream());
  }

  @DeleteMapping("/archivos/{archivoId}")
  public ResponseEntity<Void> eliminar(
      Authentication a, @PathVariable @Positive Long id, @PathVariable @Positive Long archivoId) {
    boolean completo =
        archivos.eliminar(Long.valueOf(a.getName()), TipoRecurso.CUERPO_AGUA, id, archivoId);
    return ResponseEntity.status(completo ? 204 : 202).build();
  }

  @PatchMapping("/imagen-principal")
  public ResponseEntity<Void> principal(
      Authentication a, @PathVariable @Positive Long id, @Valid @RequestBody ImagenPrincipal r) {
    archivos.seleccionarPrincipal(Long.valueOf(a.getName()), id, r.archivoId());
    return ResponseEntity.noContent().build();
  }
}
