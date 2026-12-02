package com.agua.admin.archivos.infrastructure.web;

import com.agua.admin.archivos.application.usecase.GestionarMultimedia;
import com.agua.admin.archivos.domain.model.OperacionArchivo.TipoRecurso;
import com.agua.admin.archivos.infrastructure.web.dto.MultimediaResponse;
import jakarta.servlet.http.HttpServletResponse;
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
@RequestMapping("/api/tecnico/muestreos/{id}/archivos")
@PreAuthorize("hasRole('TECNICO')")
public class ArchivosMuestreoController {
  private final GestionarMultimedia archivos;

  public ArchivosMuestreoController(GestionarMultimedia archivos) {
    this.archivos = archivos;
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<MultimediaResponse> subir(
      Authentication a, @PathVariable @Positive Long id, @RequestPart("file") MultipartFile file)
      throws IOException {
    try (var in = file.getInputStream()) {
      var ref =
          archivos.subir(
              Long.valueOf(a.getName()),
              TipoRecurso.MUESTREO,
              id,
              file.getOriginalFilename(),
              file.getContentType(),
              file.getSize(),
              in);
      return ResponseEntity.created(
              URI.create("/api/tecnico/muestreos/" + id + "/archivos/" + ref.id() + "/contenido"))
          .body(MultimediaResponse.de(ref));
    }
  }

  @GetMapping
  public List<MultimediaResponse> listar(Authentication a, @PathVariable @Positive Long id) {
    return archivos.listar(Long.valueOf(a.getName()), TipoRecurso.MUESTREO, id).stream()
        .map(MultimediaResponse::de)
        .toList();
  }

  @GetMapping("/{archivoId}/contenido")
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
        TipoRecurso.MUESTREO,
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

  @DeleteMapping("/{archivoId}")
  public ResponseEntity<Void> eliminar(
      Authentication a, @PathVariable @Positive Long id, @PathVariable @Positive Long archivoId) {
    return ResponseEntity.status(
            archivos.eliminar(Long.valueOf(a.getName()), TipoRecurso.MUESTREO, id, archivoId)
                ? 204
                : 202)
        .build();
  }
}
