package com.agua.admin.archivos.infrastructure.client;

import com.agua.admin.archivos.domain.exception.ServicioArchivosException;
import com.agua.admin.archivos.domain.model.*;
import com.agua.admin.archivos.domain.port.ServicioArchivosPort;
import java.io.*;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.*;

public class FileServiceRestClient implements ServicioArchivosPort {
  private final RestClient http;

  public FileServiceRestClient(RestClient http) {
    this.http = http;
  }

  private ServicioArchivosException fallo() {
    return new ServicioArchivosException(503, "Servicio de archivos no disponible");
  }

  private ServicioArchivosException error(int status) {
    return new ServicioArchivosException(
        Set.of(400, 409, 413, 415).contains(status) ? status : status == 404 ? 502 : 503,
        status == 404
            ? "Contenido remoto no disponible"
            : "Operacion rechazada o servicio de archivos no disponible");
  }

  public ArchivoRemoto subir(
      UUID id, Long actor, String nombre, String mime, long tamano, InputStream in) {
    try {
      var r =
          new InputStreamResource(in) {
            public String getFilename() {
              return nombre;
            }

            public long contentLength() {
              return tamano;
            }
          };
      var partHeaders = new HttpHeaders();
      partHeaders.setContentType(
          MediaType.parseMediaType(mime == null ? "application/octet-stream" : mime));
      var body = new LinkedMultiValueMap<String, Object>();
      body.add("file", new HttpEntity<>(r, partHeaders));
      var resultado =
          http.post()
              .uri("/api/files")
              .header("Idempotency-Key", id.toString())
              .header("X-Upload-User", actor.toString())
              .contentType(MediaType.MULTIPART_FORM_DATA)
              .body(body)
              .retrieve()
              .onStatus(
                  s -> s.isError(),
                  (q, s) -> {
                    throw error(s.getStatusCode().value());
                  })
              .body(ArchivoRemoto.class);
      if (resultado == null
          || !id.equals(resultado.id())
          || !actor.equals(resultado.responsableId()))
        throw new ServicioArchivosException(502, "Respuesta de archivo incompatible");
      return resultado;
    } catch (ServicioArchivosException e) {
      throw e;
    } catch (RestClientException | IllegalArgumentException e) {
      throw fallo();
    }
  }

  public ArchivoRemoto metadata(UUID id) {
    try {
      return http.get()
          .uri("/api/files/{id}/metadata", id)
          .retrieve()
          .onStatus(
              s -> s.isError(),
              (q, s) -> {
                throw error(s.getStatusCode().value());
              })
          .body(ArchivoRemoto.class);
    } catch (ServicioArchivosException e) {
      throw e;
    } catch (RestClientException e) {
      throw fallo();
    }
  }

  public void eliminar(UUID id) {
    try {
      http.delete()
          .uri("/api/files/{id}", id)
          .retrieve()
          .onStatus(
              s -> s.isError(),
              (q, s) -> {
                throw error(s.getStatusCode().value());
              })
          .toBodilessEntity();
    } catch (ServicioArchivosException e) {
      throw e;
    } catch (RestClientException e) {
      throw fallo();
    }
  }

  public void contenido(
      UUID id,
      String range,
      boolean descargar,
      Consumer<CabecerasContenido> receptor,
      OutputStream destino) {
    if (range != null
        && (range.length() > 128 || !range.matches("bytes=(?:[0-9]+-[0-9]*|-[0-9]+)")))
      throw new ServicioArchivosException(416, "Rango no soportado");
    try {
      var req = http.get().uri("/api/files/{id}/" + (descargar ? "download" : "content"), id);
      if (range != null) req.header(HttpHeaders.RANGE, range);
      req.exchange(
          (request, response) -> {
            int status = response.getStatusCode().value();
            if (status != 200 && status != 206 && status != 416) throw error(status);
            var headers = new LinkedHashMap<String, String>();
            for (String h :
                List.of(
                    "Content-Type",
                    "Content-Length",
                    "Content-Range",
                    "Accept-Ranges",
                    "Content-Disposition")) {
              String v = response.getHeaders().getFirst(h);
              if (v != null) headers.put(h, v);
            }
            headers.put("Cache-Control", "no-store");
            headers.put("X-Content-Type-Options", "nosniff");
            receptor.accept(new CabecerasContenido(status, headers));
            response.getBody().transferTo(destino);
            return null;
          });
    } catch (ServicioArchivosException e) {
      throw e;
    } catch (RestClientException e) {
      throw fallo();
    }
  }
}
