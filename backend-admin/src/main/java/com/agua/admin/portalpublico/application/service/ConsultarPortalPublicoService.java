package com.agua.admin.portalpublico.application.service;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.archivos.domain.model.CabecerasContenido;
import com.agua.admin.archivos.domain.port.ServicioArchivosPort;
import com.agua.admin.portalpublico.application.usecase.ConsultarPortalPublico;
import com.agua.admin.portalpublico.domain.model.LecturasPublicas.*;
import com.agua.admin.portalpublico.domain.port.*;
import com.agua.admin.shared.domain.exception.RecursoNoEncontradoException;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.io.OutputStream;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarPortalPublicoService implements ConsultarPortalPublico {
  private final PortalPublicoRepository repo;
  private final VisibilidadArchivoRepository visibilidad;
  private final ServicioArchivosPort remoto;

  public ConsultarPortalPublicoService(
      PortalPublicoRepository repo,
      VisibilidadArchivoRepository visibilidad,
      ServicioArchivosPort remoto) {
    this.repo = repo;
    this.visibilidad = visibilidad;
    this.remoto = remoto;
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Recurso publico no encontrado");
  }

  public Pagina<Localidad> localidades(String t, FiltroLectura f, Paginacion p) {
    return repo.localidades(t, f, p);
  }

  public Pagina<Cuerpo> cuerpos(FiltroLectura f, Paginacion p, OrdenLectura o) {
    return repo.cuerpos(f, p, o);
  }

  public Cuerpo cuerpo(Long id) {
    return repo.cuerpo(referencia(id)).orElseThrow(this::ausente);
  }

  public Pagina<PublicacionVisible> publicaciones(FiltroLectura f, Paginacion p, OrdenLectura o) {
    return repo.publicaciones(f, p, o);
  }

  public PublicacionVisible publicacion(Long id) {
    return repo.publicacion(referencia(id)).orElseThrow(this::ausente);
  }

  public Pagina<Historico> historial(Long id, FiltroLectura f, Paginacion p, OrdenLectura o) {
    cuerpo(id);
    return repo.historial(id, f, p, o);
  }

  public List<ArchivoVisible> galeria(Long id) {
    cuerpo(id);
    return repo.galeriaCuerpo(id);
  }

  public List<ArchivoVisible> evidencias(Long id) {
    publicacion(id);
    return repo.evidencias(id);
  }

  public Estadisticas estadisticas() {
    return repo.estadisticas();
  }

  public void contenido(
      boolean evidencia,
      Long recurso,
      Long archivo,
      String range,
      boolean descargar,
      Consumer<CabecerasContenido> headers,
      OutputStream salida) {
    referencia(recurso);
    referencia(archivo);
    var id =
        (evidencia
                ? visibilidad.contenidoPublicacion(recurso, archivo)
                : visibilidad.contenidoCuerpo(recurso, archivo))
            .orElseThrow(this::ausente);
    remoto.contenido(id, range, descargar, headers, salida);
  }

  @Transactional(readOnly = true)
  public DetallePublicacion detallePublicacion(Long id) {
    return new DetallePublicacion(publicacion(id), repo.evidencias(id));
  }

  @Transactional(readOnly = true)
  public DetalleCuerpo detalleCuerpo(Long id) {
    var c = cuerpo(id);
    var p = c.ultimaPublicacionId() == null ? null : publicacion(c.ultimaPublicacionId());
    var fs = p == null ? List.<ArchivoVisible>of() : repo.evidencias(p.id());
    return new DetalleCuerpo(
        c,
        p,
        fs,
        repo.galeriaCuerpo(id),
        repo.historial(
            id,
            FiltroLectura.vacio(),
            new Paginacion(0, 20),
            new OrdenLectura("fechaMuestreo", true)));
  }
}
