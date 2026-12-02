package com.agua.admin.cuerposagua.application.service;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.cuerposagua.application.usecase.*;
import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.localidades.domain.port.ComunidadRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarCuerposAguaService implements GestionarCuerposAgua {
  private final CuerpoAguaRepository cuerpos;
  private final ComunidadRepository comunidades;
  private final ArchivoRepository archivos;
  private final Clock clock;

  public GestionarCuerposAguaService(
      CuerpoAguaRepository cuerpos,
      ComunidadRepository comunidades,
      ArchivoRepository archivos,
      Clock clock) {
    this.cuerpos = cuerpos;
    this.comunidades = comunidades;
    this.archivos = archivos;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private void validarComunidad(Long id) {
    comunidades
        .buscarPorId(id)
        .orElseThrow(() -> new RecursoNoEncontradoException("Comunidad no encontrada"));
  }

  public DetalleCuerpoAgua registrar(ComandoCuerpoAgua c) {
    validarComunidad(c.comunidadId());
    var ahora = ahora();
    var cuerpo =
        cuerpos.guardar(
            new CuerpoAgua(
                null,
                c.nombre(),
                c.descripcion(),
                c.tipo(),
                new Coordenadas(c.latitud(), c.longitud()),
                c.comunidadId(),
                ahora,
                ahora));
    sincronizar(cuerpo.id(), c.archivos());
    return detalle(cuerpo);
  }

  public DetalleCuerpoAgua editar(Long id, ComandoCuerpoAgua c) {
    Validaciones.referencia(id);
    var previo =
        cuerpos
            .bloquearPorId(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Cuerpo de agua no encontrado"));
    validarComunidad(c.comunidadId());
    var cuerpo =
        cuerpos.guardar(
            new CuerpoAgua(
                id,
                c.nombre(),
                c.descripcion(),
                c.tipo(),
                new Coordenadas(c.latitud(), c.longitud()),
                c.comunidadId(),
                previo.creadoEn(),
                ahora()));
    sincronizar(id, c.archivos());
    return detalle(cuerpo);
  }

  private void sincronizar(Long cuerpoId, List<ReferenciaMultimedia> referencias) {
    if (referencias == null) return;
    var existentes =
        archivos.buscarPorCuerpos(Set.of(cuerpoId)).stream()
            .collect(Collectors.toMap(Archivo::archivoExternoId, a -> a));
    for (var actual : existentes.values())
      if (actual.gestionado()) {
        var enviada =
            referencias.stream()
                .filter(v -> v.archivoExternoId().equals(actual.archivoExternoId()))
                .findFirst()
                .orElseThrow(
                    () ->
                        new ConflictoRecursoException(
                            "Utilizar el endpoint de archivos para retirar binarios gestionados"));
        if (!actual.nombreOriginal().equals(enviada.nombreOriginal())
            || !actual.tipoMime().equals(enviada.tipoMime())
            || actual.tamano() != enviada.tamano()
            || !actual.referenciaAlmacenamiento().equals(enviada.referenciaAlmacenamiento()))
          throw new ConflictoRecursoException("Metadatos gestionados por file-service");
      }
    var seleccionadas =
        referencias.stream()
            .map(ReferenciaMultimedia::archivoExternoId)
            .collect(Collectors.toSet());
    for (var ref : referencias) {
      if (!existentes.containsKey(ref.archivoExternoId())
          && archivos.buscarPorIdentificadorExterno(ref.archivoExternoId()).isPresent())
        throw new ConflictoRecursoException(
            "El archivo ya pertenece a otro cuerpo de agua o muestreo");
    }
    existentes.values().stream()
        .filter(a -> !seleccionadas.contains(a.archivoExternoId()))
        .forEach(a -> archivos.eliminarReferenciaDeCuerpo(a.id(), cuerpoId));
    for (var r : referencias) {
      var previa = existentes.get(r.archivoExternoId());
      if (previa != null && previa.gestionado()) continue;
      archivos.guardar(
          new Archivo(
              previa == null ? null : previa.id(),
              r.archivoExternoId(),
              r.nombreOriginal(),
              r.tipoMime(),
              r.tamano(),
              r.referenciaAlmacenamiento(),
              previa == null ? ahora() : previa.registradoEn(),
              null,
              cuerpoId));
    }
  }

  private DetalleCuerpoAgua detalle(CuerpoAgua cuerpo) {
    return new DetalleCuerpoAgua(cuerpo, archivos.buscarPorCuerpos(Set.of(cuerpo.id())));
  }

  @Transactional(readOnly = true)
  public DetalleCuerpoAgua consultar(Long id) {
    Validaciones.referencia(id);
    return detalle(
        cuerpos
            .buscarPorId(id)
            .orElseThrow(() -> new RecursoNoEncontradoException("Cuerpo de agua no encontrado")));
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleCuerpoAgua> listar(FiltroCuerposAgua filtro, Paginacion paginacion) {
    var pagina = cuerpos.listar(filtro, paginacion);
    var ids = pagina.contenido().stream().map(CuerpoAgua::id).collect(Collectors.toSet());
    var porCuerpo =
        archivos.buscarPorCuerpos(ids).stream()
            .collect(Collectors.groupingBy(Archivo::cuerpoAguaId));
    return new Pagina<>(
        pagina.contenido().stream()
            .map(c -> new DetalleCuerpoAgua(c, porCuerpo.getOrDefault(c.id(), List.of())))
            .toList(),
        pagina.pagina(),
        pagina.tamano(),
        pagina.total());
  }
}
