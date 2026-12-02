package com.agua.admin.archivos.infrastructure.web;

import com.agua.admin.archivos.application.usecase.GestionarMultimedia;
import com.agua.admin.archivos.domain.model.OperacionArchivo.TipoRecurso;
import com.agua.admin.archivos.infrastructure.web.dto.MultimediaResponse;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Positive;
import java.io.*;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/muestreos/{id}/archivos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class EvidenciasAdministradorController {
  private final GestionarMultimedia archivos;

  public EvidenciasAdministradorController(GestionarMultimedia archivos) {
    this.archivos = archivos;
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
}
