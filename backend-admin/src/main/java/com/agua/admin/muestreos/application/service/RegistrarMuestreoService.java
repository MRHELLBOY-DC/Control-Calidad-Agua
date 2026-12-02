package com.agua.admin.muestreos.application.service;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.ReferenciaMultimedia;
import com.agua.admin.muestreos.application.usecase.*;
import com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException;
import com.agua.admin.muestreos.domain.model.*;
import com.agua.admin.muestreos.domain.port.*;
import com.agua.admin.muestreos.domain.valueobject.*;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Amplia el registrador existente, sin un segundo servicio que duplique sus reglas. */
@Service
@Transactional
public class RegistrarMuestreoService
    implements RegistrarMuestreo,
        RegistrarMuestreoUseCase,
        EditarMuestreoUseCase,
        ObtenerMuestreoUseCase,
        ListarMuestreosUseCase,
        ListarMuestreosTecnicoUseCase,
        EnviarMuestreoRevisionUseCase,
        AprobarMuestreoUseCase,
        ObservarMuestreoUseCase {
  private final SalidaCampoRepository salidas;
  private final UsuarioRepository usuarios;
  private final MuestreoRepository muestreos;
  private final AnalisisTurbidezRepository turbidez;
  private final AnalisisCaudalRepository caudal;
  private final ArchivoRepository archivos;
  private final RevisionMuestreoRepository revisiones;
  private final CuerpoAguaRepository cuerpos;
  private final Clock clock;

  public RegistrarMuestreoService(
      SalidaCampoRepository salidas,
      UsuarioRepository usuarios,
      MuestreoRepository muestreos,
      AnalisisTurbidezRepository turbidez,
      AnalisisCaudalRepository caudal,
      ArchivoRepository archivos,
      RevisionMuestreoRepository revisiones,
      CuerpoAguaRepository cuerpos,
      Clock clock) {
    this.salidas = salidas;
    this.usuarios = usuarios;
    this.muestreos = muestreos;
    this.turbidez = turbidez;
    this.caudal = caudal;
    this.archivos = archivos;
    this.revisiones = revisiones;
    this.cuerpos = cuerpos;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Muestreo no encontrado");
  }

  private Usuario actor(Long id, Rol rol) {
    referencia(id);
    var u = usuarios.buscarPorId(id).orElseThrow(AccesoMuestreoDenegadoException::new);
    if (u.estado() != EstadoUsuario.ACTIVO || (rol != null && u.rol() != rol))
      throw new AccesoMuestreoDenegadoException();
    return u;
  }

  private Muestreo visible(Usuario u, Long id) {
    referencia(id);
    var m =
        (u.rol() == Rol.TECNICO ? muestreos.buscarPropio(id, u.id()) : muestreos.buscarPorId(id))
            .orElseThrow(this::ausente);
    if (u.rol() == Rol.TECNICO) m.exigirPropietario(u);
    return m;
  }

  private Muestreo bloquear(Usuario u, Long id) {
    var m = visible(u, id);
    salidas.bloquearPorId(m.salidaCampoId()).orElseThrow();
    var actual = muestreos.bloquearPorId(id).orElseThrow(this::ausente);
    if (u.rol() == Rol.TECNICO) actual.exigirPropietario(u);
    return actual;
  }

  public Muestreo ejecutar(
      Long salidaId, Long tecnicoId, Long cuerpoId, LocalDateTime fecha, String obs) {
    return registrar(
            tecnicoId, new ComandoMuestreo(salidaId, cuerpoId, fecha, obs, null, null, null))
        .muestreo();
  }

  public DetalleMuestreo registrar(Long actorId, ComandoMuestreo c) {
    var tecnico = actor(actorId, Rol.TECNICO);
    var salida =
        salidas
            .bloquearPorId(c.salidaCampoId())
            .orElseThrow(() -> new RecursoNoEncontradoException("Salida de campo no encontrada"));
    salida.exigirAsignado(tecnico);
    var m =
        muestreos.guardar(
            Muestreo.registrar(
                salida, tecnico, c.cuerpoAguaId(), c.fechaMuestreo(), c.observaciones()));
    sincronizarAnalisis(m.id(), c);
    sincronizarArchivos(m.id(), c.archivos());
    return detalle(m);
  }

  public DetalleMuestreo editar(Long actorId, Long id, ComandoMuestreo c) {
    var tecnico = actor(actorId, Rol.TECNICO);
    var m = bloquear(tecnico, id);
    m.estado().exigirEditable();
    exigir(
        m.salidaCampoId().equals(c.salidaCampoId()) && m.cuerpoAguaId().equals(c.cuerpoAguaId()),
        "No se permite reasignar un muestreo");
    var salida = salidas.bloquearPorId(m.salidaCampoId()).orElseThrow();
    m = muestreos.guardar(m.editar(c.fechaMuestreo(), c.observaciones(), salida, tecnico, ahora()));
    sincronizarAnalisis(id, c);
    sincronizarArchivos(id, c.archivos());
    return detalle(m);
  }

  private void sincronizarAnalisis(Long id, ComandoMuestreo c) {
    if (c.turbidez() == null) turbidez.eliminarPorMuestreo(id);
    else {
      var previo = turbidez.buscarPorMuestreo(id);
      turbidez.guardar(
          new AnalisisTurbidez(
              previo.map(AnalisisTurbidez::id).orElse(null), id, c.turbidez().ntu()));
    }
    if (c.caudal() == null) caudal.eliminarPorMuestreo(id);
    else {
      var previo = caudal.buscarPorMuestreo(id);
      var v = c.caudal();
      caudal.guardar(
          new AnalisisCaudal(
              previo.map(AnalisisCaudal::id).orElse(null),
              id,
              v.ancho(),
              v.profundidadMedia(),
              v.velocidadMedia()));
    }
  }

  private void sincronizarArchivos(Long id, List<ReferenciaMultimedia> refs) {
    if (refs == null) return;
    var previos =
        archivos.buscarPorMuestreos(Set.of(id)).stream()
            .collect(Collectors.toMap(Archivo::archivoExternoId, a -> a));
    for (var actual : previos.values())
      if (actual.gestionado()) {
        var enviada =
            refs.stream()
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
    var elegidos =
        refs.stream().map(ReferenciaMultimedia::archivoExternoId).collect(Collectors.toSet());
    for (var ref : refs)
      if (!previos.containsKey(ref.archivoExternoId())
          && archivos.buscarPorIdentificadorExterno(ref.archivoExternoId()).isPresent())
        throw new ConflictoRecursoException("Archivo asociado a otro propietario");
    previos.values().stream()
        .filter(a -> !elegidos.contains(a.archivoExternoId()))
        .forEach(a -> archivos.eliminarReferenciaDeMuestreo(a.id(), id));
    for (var ref : refs) {
      var p = previos.get(ref.archivoExternoId());
      if (p != null && p.gestionado()) continue;
      archivos.guardar(
          new Archivo(
              p == null ? null : p.id(),
              ref.archivoExternoId(),
              ref.nombreOriginal(),
              ref.tipoMime(),
              ref.tamano(),
              ref.referenciaAlmacenamiento(),
              p == null ? ahora() : p.registradoEn(),
              id,
              null));
    }
  }

  private DetalleMuestreo detalle(Muestreo m) {
    return new DetalleMuestreo(
        m,
        turbidez.buscarPorMuestreo(m.id()).orElse(null),
        caudal.buscarPorMuestreo(m.id()).orElse(null),
        archivos.buscarPorMuestreos(Set.of(m.id())),
        revisiones.buscarPorMuestreos(Set.of(m.id())));
  }

  private Pagina<DetalleMuestreo> detalles(Pagina<Muestreo> p) {
    var ids = p.contenido().stream().map(Muestreo::id).collect(Collectors.toSet());
    var ts =
        turbidez.buscarPorMuestreos(ids).stream()
            .collect(Collectors.toMap(AnalisisTurbidez::muestreoId, t -> t));
    var cs =
        caudal.buscarPorMuestreos(ids).stream()
            .collect(Collectors.toMap(AnalisisCaudal::muestreoId, c -> c));
    var fs =
        archivos.buscarPorMuestreos(ids).stream()
            .collect(Collectors.groupingBy(Archivo::muestreoId));
    var rs =
        revisiones.buscarPorMuestreos(ids).stream()
            .collect(Collectors.groupingBy(RevisionMuestreo::muestreoId));
    return new Pagina<>(
        p.contenido().stream()
            .map(
                m ->
                    new DetalleMuestreo(
                        m,
                        ts.get(m.id()),
                        cs.get(m.id()),
                        fs.getOrDefault(m.id(), List.of()),
                        rs.getOrDefault(m.id(), List.of())))
            .toList(),
        p.pagina(),
        p.tamano(),
        p.total());
  }

  @Transactional(readOnly = true)
  public DetalleMuestreo obtener(Long actorId, Long id) {
    return detalle(visible(actor(actorId, null), id));
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleMuestreo> listar(
      Long actorId, FiltroMuestreos f, Paginacion p, OrdenMuestreos o) {
    actor(actorId, Rol.ADMINISTRADOR);
    return detalles(muestreos.listar(f, p, o));
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleMuestreo> listarPropios(
      Long actorId, FiltroMuestreos f, Paginacion p, OrdenMuestreos o) {
    var u = actor(actorId, Rol.TECNICO);
    var page = muestreos.listar(f.paraTecnico(u.id()), p, o);
    page.contenido().forEach(m -> m.exigirPropietario(u));
    return detalles(page);
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleMuestreo> listarPorSalida(
      Long actorId, Long id, FiltroMuestreos f, Paginacion p, OrdenMuestreos o) {
    actor(actorId, Rol.ADMINISTRADOR);
    salidas
        .buscarPorId(referencia(id))
        .orElseThrow(() -> new RecursoNoEncontradoException("Salida no encontrada"));
    return listar(actorId, f.porSalida(id), p, o);
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleMuestreo> listarPorCuerpo(
      Long actorId, Long id, FiltroMuestreos f, Paginacion p, OrdenMuestreos o) {
    actor(actorId, Rol.ADMINISTRADOR);
    cuerpos
        .buscarPorId(referencia(id))
        .orElseThrow(() -> new RecursoNoEncontradoException("Cuerpo no encontrado"));
    return listar(actorId, f.porCuerpo(id), p, o);
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleMuestreo> listarPropiosPorSalida(
      Long actorId, Long id, FiltroMuestreos f, Paginacion p, OrdenMuestreos o) {
    var u = actor(actorId, Rol.TECNICO);
    salidas
        .buscarPorId(referencia(id))
        .orElseThrow(() -> new RecursoNoEncontradoException("Salida de campo no encontrada"))
        .exigirAsignado(u);
    return listarPropios(actorId, f.porSalida(id), p, o);
  }

  public DetalleMuestreo enviarRevision(Long actorId, Long id) {
    var u = actor(actorId, Rol.TECNICO);
    var m = bloquear(u, id);
    var siguiente =
        m.enviarRevision(
            turbidez.buscarPorMuestreo(id).orElse(null),
            caudal.buscarPorMuestreo(id).orElse(null),
            ahora());
    return registrarTransicion(m, siguiente, u.id(), null);
  }

  public DetalleMuestreo aprobar(Long actorId, Long id) {
    return revisar(actorId, id, EstadoMuestreo.APROBADO, null);
  }

  public DetalleMuestreo observar(Long actorId, Long id, String motivo) {
    return revisar(actorId, id, EstadoMuestreo.OBSERVADO, motivo);
  }

  private DetalleMuestreo revisar(Long actorId, Long id, EstadoMuestreo estado, String motivo) {
    var u = actor(actorId, Rol.ADMINISTRADOR);
    var m = bloquear(u, id);
    var siguiente = m.revisar(u, estado, motivo, ahora());
    return registrarTransicion(
        m, siguiente, u.id(), estado == EstadoMuestreo.OBSERVADO ? motivo.strip() : null);
  }

  private DetalleMuestreo registrarTransicion(
      Muestreo antes, Muestreo despues, Long actorId, String motivo) {
    var m = muestreos.guardar(despues);
    revisiones.guardar(
        new RevisionMuestreo(null, m.id(), actorId, antes.estado(), m.estado(), motivo, ahora()));
    return detalle(m);
  }
}
