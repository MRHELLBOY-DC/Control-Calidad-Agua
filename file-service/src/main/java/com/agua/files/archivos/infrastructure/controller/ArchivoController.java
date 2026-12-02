package com.agua.files.archivos.infrastructure.controller;

import com.agua.files.archivos.application.usecase.GestionarArchivos;
import com.agua.files.archivos.infrastructure.dto.ArchivoResponse;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class ArchivoController {
  private final GestionarArchivos archivos;

  public ArchivoController(GestionarArchivos archivos) {
    this.archivos = archivos;
  }

  @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ArchivoResponse> subir(
      @RequestPart("file") MultipartFile file,
      @RequestHeader("X-Upload-User") Long user,
      @RequestHeader(value = "Idempotency-Key", required = false) UUID key)
      throws IOException {
    try (var in = file.getInputStream()) {
      var a = archivos.subir(key, file.getOriginalFilename(), file.getContentType(), user, in);
      return ResponseEntity.created(URI.create("/api/files/" + a.id() + "/metadata"))
          .body(ArchivoResponse.de(a));
    }
  }

  @GetMapping("/{id}/metadata")
  public ArchivoResponse metadata(@PathVariable UUID id) {
    return ArchivoResponse.de(archivos.metadata(id));
  }

  @GetMapping({"/{id}/content", "/{id}/download"})
  public ResponseEntity<Resource> contenido(
      @PathVariable UUID id, jakarta.servlet.http.HttpServletRequest request) {
    var a = archivos.metadata(id);
    boolean download = request.getRequestURI().endsWith("/download");
    // Resource repetible con longitud conocida: Spring MVC sirve Range sin materializar todo el
    // archivo.
    Resource resource =
        new AbstractResource() {
          public String getDescription() {
            return "Contenido multimedia";
          }

          public long contentLength() {
            return a.tamano();
          }

          public InputStream getInputStream() throws IOException {
            return archivos.abrir(id);
          }

          public String getFilename() {
            return a.nombreOriginal();
          }
        };
    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType(a.tipoMime()))
        .cacheControl(CacheControl.noStore())
        .header("X-Content-Type-Options", "nosniff")
        .header("Accept-Ranges", "bytes")
        .header(
            HttpHeaders.CONTENT_DISPOSITION,
            (download ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(a.nombreOriginal(), StandardCharsets.UTF_8)
                .build()
                .toString())
        .body(resource);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> eliminar(@PathVariable UUID id) {
    archivos.eliminar(id);
    return ResponseEntity.noContent().build();
  }
}
