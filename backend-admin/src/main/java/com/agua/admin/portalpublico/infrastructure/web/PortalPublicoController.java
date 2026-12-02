package com.agua.admin.portalpublico.infrastructure.web;

import com.agua.admin.portalpublico.application.usecase.ConsultarPortalPublico;
import com.agua.admin.portalpublico.infrastructure.web.dto.RespuestasPublicas.*;
import com.agua.admin.shared.domain.valueobject.*;
import com.agua.admin.shared.infrastructure.web.dto.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public")
public class PortalPublicoController {
  private final ConsultarPortalPublico casos;

  public PortalPublicoController(ConsultarPortalPublico casos) {
    this.casos = casos;
  }

  @GetMapping({"/departamentos", "/municipios", "/comunidades"})
  public PaginaResponse<LocalidadPublica> localidades(
      jakarta.servlet.http.HttpServletRequest req,
      @Valid @ModelAttribute
          com.agua.admin.portalpublico.infrastructure.web.dto.ConsultaPublicaRequest q) {
    String tipo = req.getRequestURI().substring(req.getRequestURI().lastIndexOf('/') + 1);
    return PaginaResponse.de(
        casos.localidades(tipo, q.publico(), q.pagina()), LocalidadPublica::de);
  }

  @GetMapping("/cuerpos-agua")
  public PaginaResponse<CuerpoPublico> cuerpos(
      @Valid @ModelAttribute
          com.agua.admin.portalpublico.infrastructure.web.dto.ConsultaPublicaRequest q) {
    var o =
        OrdenLectura.parse(
            q.sort(), "nombre,asc", Set.of("id", "nombre", "tipo", "fechaUltimoMuestreo"));
    return PaginaResponse.de(casos.cuerpos(q.publico(), q.pagina(), o), CuerpoPublico::de);
  }

  @GetMapping("/cuerpos-agua/{id}")
  public DetalleCuerpoPublico cuerpo(@PathVariable @Positive Long id) {
    var d = casos.detalleCuerpo(id);
    return new DetalleCuerpoPublico(
        CuerpoPublico.de(d.cuerpo()),
        d.ultimoAnalisis() == null
            ? null
            : PublicacionPublica.de(d.ultimoAnalisis(), d.evidencias()),
        d.galeria().stream()
            .map(a -> ArchivoPublico.de(a, "/api/public/cuerpos-agua/" + id))
            .toList(),
        PaginaResponse.de(d.historial(), PuntoHistorico::de));
  }

  @GetMapping("/cuerpos-agua/{id}/historial")
  public PaginaResponse<PuntoHistorico> historial(
      @PathVariable @Positive Long id,
      @Valid @ModelAttribute
          com.agua.admin.portalpublico.infrastructure.web.dto.ConsultaPublicaRequest q) {
    return PaginaResponse.de(
        casos.historial(
            id,
            q.publico(),
            q.pagina(),
            OrdenLectura.parse(q.sort(), "fechaMuestreo,asc", Set.of("fechaMuestreo"))),
        PuntoHistorico::de);
  }

  @GetMapping("/cuerpos-agua/{id}/galeria")
  public List<ArchivoPublico> galeria(@PathVariable @Positive Long id) {
    return casos.galeria(id).stream()
        .map(a -> ArchivoPublico.de(a, "/api/public/cuerpos-agua/" + id))
        .toList();
  }

  @GetMapping("/publicaciones")
  public PaginaResponse<PublicacionPublica> publicaciones(
      @Valid @ModelAttribute
          com.agua.admin.portalpublico.infrastructure.web.dto.ConsultaPublicaRequest q) {
    return PaginaResponse.de(
        casos.publicaciones(
            q.publico(),
            q.pagina(),
            OrdenLectura.parse(
                q.sort(), "fechaMuestreo,desc", Set.of("id", "fechaMuestreo", "publicadoEn"))),
        p -> PublicacionPublica.de(p, List.of()));
  }

  @GetMapping("/publicaciones/{id}")
  public PublicacionPublica publicacion(@PathVariable @Positive Long id) {
    var d = casos.detallePublicacion(id);
    return PublicacionPublica.de(d.publicacion(), d.evidencias());
  }

  @GetMapping("/estadisticas")
  public EstadisticasPublicas estadisticas() {
    return EstadisticasPublicas.de(casos.estadisticas());
  }

  @GetMapping({
    "/cuerpos-agua/{id}/archivos/{archivoId}/contenido",
    "/publicaciones/{id}/archivos/{archivoId}/contenido"
  })
  public void contenido(
      jakarta.servlet.http.HttpServletRequest req,
      @PathVariable @Positive Long id,
      @PathVariable @Positive Long archivoId,
      @RequestHeader(value = "Range", required = false) String range,
      @RequestParam(defaultValue = "false") boolean descargar,
      HttpServletResponse res)
      throws IOException {
    boolean pub = req.getRequestURI().startsWith("/api/public/publicaciones/");
    casos.contenido(
        pub,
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
