package com.agua.admin.archivos.application.service;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.archivos.application.usecase.GestionarMultimedia;
import com.agua.admin.archivos.domain.exception.ServicioArchivosException;
import com.agua.admin.archivos.domain.model.*;
import com.agua.admin.archivos.domain.model.OperacionArchivo.*;
import com.agua.admin.archivos.domain.port.*;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.muestreos.domain.port.MuestreoRepository;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.io.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.*;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class GestionarMultimediaService implements GestionarMultimedia {
  private final ArchivoRepository archivos;
  private final OperacionArchivoRepository operaciones;
  private final ImagenPrincipalRepository principales;
  private final ServicioArchivosPort remoto;
  private final UsuarioRepository usuarios;
  private final CuerpoAguaRepository cuerpos;
  private final MuestreoRepository muestreos;
  private final SalidaCampoRepository salidas;
  private final Clock clock;
  private final TransactionTemplate tx;
  private final long abandono;

  public GestionarMultimediaService(
      ArchivoRepository archivos,
      OperacionArchivoRepository operaciones,
      ImagenPrincipalRepository principales,
      ServicioArchivosPort remoto,
      UsuarioRepository usuarios,
      CuerpoAguaRepository cuerpos,
      MuestreoRepository muestreos,
      SalidaCampoRepository salidas,
      Clock clock,
      PlatformTransactionManager manager,
      @Value("${app.files.abandoned-seconds:300}") long abandono) {
    this.archivos = archivos;
    this.operaciones = operaciones;
    this.principales = principales;
    this.remoto = remoto;
    this.usuarios = usuarios;
    this.cuerpos = cuerpos;
    this.muestreos = muestreos;
    this.salidas = salidas;
    this.clock = clock;
    this.abandono = abandono;
    tx = new TransactionTemplate(manager);
    tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Archivo o recurso no encontrado");
  }

  private void autorizar(Long actorId, TipoRecurso tipo, Long recurso, boolean modificar) {
    referencia(actorId);
    referencia(recurso);
    var u = usuarios.buscarPorId(actorId).orElseThrow(this::ausente);
    if (u.estado() != EstadoUsuario.ACTIVO)
      throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
    if (tipo == TipoRecurso.CUERPO_AGUA) {
      if (u.rol() != Rol.ADMINISTRADOR)
        throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
      (modificar ? cuerpos.bloquearPorId(recurso) : cuerpos.buscarPorId(recurso))
          .orElseThrow(this::ausente);
      return;
    }
    if (modificar && u.rol() != Rol.TECNICO)
      throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
    var m =
        (u.rol() == Rol.TECNICO
                ? muestreos.buscarPropio(recurso, actorId)
                : muestreos.buscarPorId(recurso))
            .orElseThrow(this::ausente);
    if (modificar) {
      salidas.bloquearPorId(m.salidaCampoId()).orElseThrow(this::ausente);
      m = muestreos.bloquearPorId(recurso).orElseThrow(this::ausente);
      m.exigirPropietario(u);
      m.estado().exigirEditable();
    }
    if (u.rol() == Rol.TECNICO) {
      m.exigirPropietario(u);
      var salida = salidas.buscarPorId(m.salidaCampoId()).orElseThrow(this::ausente);
      salida.exigirAsignado(u);
      exigir(salida.cuerposAguaIds().contains(m.cuerpoAguaId()), "Cuerpo no asignado");
    }
  }

  private Archivo asociado(TipoRecurso tipo, Long recurso, Long id) {
    var a = archivos.buscarPorId(referencia(id)).orElseThrow(this::ausente);
    if (!(tipo == TipoRecurso.CUERPO_AGUA
        ? recurso.equals(a.cuerpoAguaId())
        : recurso.equals(a.muestreoId()))) throw ausente();
    return a;
  }

  public Archivo subir(
      Long actor,
      TipoRecurso tipo,
      Long recurso,
      String nombre,
      String mime,
      long tamano,
      InputStream in) {
    var id = UUID.randomUUID();
    var inicio = ahora();
    tx.executeWithoutResult(
        s -> {
          autorizar(actor, tipo, recurso, true);
          operaciones.guardar(
              new OperacionArchivo(
                  id, tipo, recurso, actor, Estado.CARGANDO, 0, inicio, inicio, inicio));
        });
    try {
      var file = remoto.subir(id, actor, nombre, mime, tamano, in);
      return tx.execute(
          s -> {
            autorizar(actor, tipo, recurso, true);
            var op = operaciones.bloquear(id).orElseThrow();
            if (op.estado() != Estado.CARGANDO)
              throw new ConflictoRecursoException("Carga cancelada o compensada");
            var a =
                archivos.guardar(
                    new Archivo(
                        null,
                        file.id().toString(),
                        file.nombreOriginal(),
                        file.tipoMime(),
                        file.tamano(),
                        "files:" + file.id(),
                        ahora(),
                        tipo == TipoRecurso.MUESTREO ? recurso : null,
                        tipo == TipoRecurso.CUERPO_AGUA ? recurso : null,
                        true));
            operaciones.guardar(op.cambiar(Estado.COMPLETADA, ahora(), op.intentos(), ahora()));
            return a;
          });
    } catch (RuntimeException e) {
      tx.executeWithoutResult(
          s -> {
            var op = operaciones.bloquear(id).orElseThrow();
            if (op.estado() == Estado.CARGANDO)
              operaciones.guardar(op.cambiar(Estado.COMPENSAR, ahora(), op.intentos(), ahora()));
          });
      procesar(id);
      throw e;
    }
  }

  public List<Archivo> listar(Long actor, TipoRecurso tipo, Long recurso) {
    return tx.execute(
        s -> {
          autorizar(actor, tipo, recurso, false);
          return tipo == TipoRecurso.CUERPO_AGUA
              ? archivos.buscarPorCuerpos(Set.of(recurso))
              : archivos.buscarPorMuestreos(Set.of(recurso));
        });
  }

  public void contenido(
      Long actor,
      TipoRecurso tipo,
      Long recurso,
      Long archivo,
      String range,
      boolean descargar,
      Consumer<CabecerasContenido> cabeceras,
      OutputStream destino) {
    var id =
        tx.execute(
            s -> {
              autorizar(actor, tipo, recurso, false);
              var a = asociado(tipo, recurso, archivo);
              if (!a.gestionado())
                throw new ServicioArchivosException(
                    404, "Referencia historica sin binario gestionado");
              return UUID.fromString(a.archivoExternoId());
            });
    remoto.contenido(id, range, descargar, cabeceras, destino);
  }

  public boolean eliminar(Long actor, TipoRecurso tipo, Long recurso, Long archivo) {
    UUID id =
        tx.execute(
            s -> {
              autorizar(actor, tipo, recurso, true);
              var a = asociado(tipo, recurso, archivo);
              if (tipo == TipoRecurso.CUERPO_AGUA)
                archivos.eliminarReferenciaDeCuerpo(a.id(), recurso);
              else archivos.eliminarReferenciaDeMuestreo(a.id(), recurso);
              if (!a.gestionado()) return null;
              var uuid = UUID.fromString(a.archivoExternoId());
              var inicio = ahora();
              var previo = operaciones.bloquear(uuid);
              operaciones.guardar(
                  new OperacionArchivo(
                      uuid,
                      tipo,
                      recurso,
                      actor,
                      Estado.BORRADO_PENDIENTE,
                      0,
                      previo.map(OperacionArchivo::creadoEn).orElse(inicio),
                      inicio,
                      inicio));
              return uuid;
            });
    return id == null || procesar(id);
  }

  public Optional<Long> imagenPrincipal(Long actor, Long cuerpo) {
    return tx.execute(
        s -> {
          autorizar(actor, TipoRecurso.CUERPO_AGUA, cuerpo, false);
          return principales.buscar(cuerpo);
        });
  }

  public void seleccionarPrincipal(Long actor, Long cuerpo, Long archivo) {
    tx.executeWithoutResult(
        s -> {
          autorizar(actor, TipoRecurso.CUERPO_AGUA, cuerpo, true);
          if (archivo != null) {
            var a = asociado(TipoRecurso.CUERPO_AGUA, cuerpo, archivo);
            exigir(
                a.gestionado() && a.tipoMime().startsWith("image/"),
                "La imagen principal requiere una imagen gestionada del cuerpo");
          }
          principales.seleccionar(cuerpo, archivo);
        });
  }

  public void recuperarPendientes() {
    for (var id : operaciones.pendientes(ahora(), ahora().minusSeconds(abandono))) procesar(id);
  }

  private boolean procesar(UUID id) {
    var op =
        tx.execute(
            s -> {
              var actual = operaciones.bloquear(id).orElseThrow();
              if (actual.estado() == Estado.COMPLETADA || actual.estado() == Estado.CANCELADA)
                return null;
              if (actual.estado() == Estado.CARGANDO) {
                if (actual.creadoEn().isAfter(ahora().minusSeconds(abandono))) return null;
                actual = actual.cambiar(Estado.COMPENSAR, ahora(), actual.intentos(), ahora());
              }
              return operaciones.guardar(
                  actual.cambiar(
                      actual.estado(), ahora(), actual.intentos() + 1, ahora().plusSeconds(60)));
            });
    if (op == null) return true;
    try {
      remoto.eliminar(id);
      tx.executeWithoutResult(
          s -> {
            var actual = operaciones.bloquear(id).orElseThrow();
            if (actual.estado() == Estado.COMPLETADA || actual.estado() == Estado.CANCELADA) return;
            operaciones.guardar(
                actual.cambiar(
                    actual.estado() == Estado.BORRADO_PENDIENTE
                        ? Estado.COMPLETADA
                        : Estado.CANCELADA,
                    ahora(),
                    actual.intentos(),
                    ahora()));
          });
      return true;
    } catch (ServicioArchivosException e) {
      return false;
    }
  }
}
