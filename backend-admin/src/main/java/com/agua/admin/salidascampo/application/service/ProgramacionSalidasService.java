package com.agua.admin.salidascampo.application.service;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.salidascampo.application.usecase.*;
import com.agua.admin.salidascampo.domain.exception.AccesoSalidaDenegadoException;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.RecursoNoEncontradoException;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProgramacionSalidasService
    implements CrearSalidaCampoUseCase,
        EditarSalidaCampoUseCase,
        EliminarSalidaCampoUseCase,
        ObtenerSalidaCampoUseCase,
        ListarSalidasCampoUseCase,
        CambiarEstadoSalidaCampoUseCase,
        ListarSalidasTecnicoUseCase,
        ObtenerSalidaTecnicoUseCase {
  private final SalidaCampoRepository salidas;
  private final UsuarioRepository usuarios;
  private final CuerpoAguaRepository cuerpos;
  private final Clock clock;

  public ProgramacionSalidasService(
      SalidaCampoRepository salidas,
      UsuarioRepository usuarios,
      CuerpoAguaRepository cuerpos,
      Clock clock) {
    this.salidas = salidas;
    this.usuarios = usuarios;
    this.cuerpos = cuerpos;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private Usuario actor(Long id, Rol rol) {
    Validaciones.referencia(id);
    var u =
        usuarios
            .buscarPorId(id)
            .orElseThrow(() -> new AccesoSalidaDenegadoException("Acceso denegado"));
    if (u.rol() != rol || u.estado() != EstadoUsuario.ACTIVO)
      throw new AccesoSalidaDenegadoException("Acceso denegado");
    return u;
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Salida de campo no encontrada");
  }

  private List<Usuario> tecnicos(PlanSalida plan) {
    var lista = usuarios.buscarPorIds(Set.copyOf(plan.tecnicosIds()));
    if (lista.size() != plan.tecnicosIds().size())
      throw new RecursoNoEncontradoException("Tecnico no encontrado");
    lista.forEach(Usuario::exigirTecnicoActivo);
    return lista;
  }

  private void validarCuerpos(PlanSalida plan) {
    if (cuerpos.buscarPorIds(Set.copyOf(plan.cuerposAguaIds())).size()
        != plan.cuerposAguaIds().size())
      throw new RecursoNoEncontradoException("Cuerpo de agua no encontrado");
  }

  private DetalleSalidaCampo detalle(SalidaCampo salida) {
    var lista =
        cuerpos.buscarPorIds(salida.cuerposAguaIds()).stream()
            .sorted(Comparator.comparingLong(CuerpoAgua::id))
            .toList();
    return new DetalleSalidaCampo(salida, lista);
  }

  private Pagina<DetalleSalidaCampo> detalles(Pagina<SalidaCampo> pagina) {
    var ids =
        pagina.contenido().stream()
            .flatMap(s -> s.cuerposAguaIds().stream())
            .collect(Collectors.toSet());
    var porId =
        cuerpos.buscarPorIds(ids).stream().collect(Collectors.toMap(CuerpoAgua::id, c -> c));
    var resultado =
        pagina.contenido().stream()
            .map(
                s ->
                    new DetalleSalidaCampo(
                        s, s.cuerposAguaIds().stream().sorted().map(porId::get).toList()))
            .toList();
    return new Pagina<>(resultado, pagina.pagina(), pagina.tamano(), pagina.total());
  }

  public DetalleSalidaCampo crear(Long actorId, PlanSalida plan) {
    var admin = actor(actorId, Rol.ADMINISTRADOR);
    var tecnicos = tecnicos(plan);
    validarCuerpos(plan);
    return detalle(salidas.guardar(SalidaCampo.programar(plan, admin, tecnicos, ahora())));
  }

  public DetalleSalidaCampo editar(Long actorId, Long id, PlanSalida plan) {
    actor(actorId, Rol.ADMINISTRADOR);
    Validaciones.referencia(id);
    var anterior = salidas.bloquearPorId(id).orElseThrow(this::ausente);
    anterior.exigirEditable();
    var tecnicos = tecnicos(plan);
    validarCuerpos(plan);
    return detalle(salidas.guardar(anterior.editarPlan(plan, tecnicos, ahora())));
  }

  public void eliminar(Long actorId, Long id) {
    actor(actorId, Rol.ADMINISTRADOR);
    Validaciones.referencia(id);
    salidas.bloquearPorId(id).orElseThrow(this::ausente).exigirEliminable();
    salidas.eliminar(id);
  }

  @Transactional(readOnly = true)
  public DetalleSalidaCampo obtener(Long actorId, Long id) {
    actor(actorId, Rol.ADMINISTRADOR);
    Validaciones.referencia(id);
    return detalle(salidas.buscarPorId(id).orElseThrow(this::ausente));
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleSalidaCampo> listar(
      Long actorId, FiltroSalidasCampo filtro, Paginacion paginacion, OrdenSalidas orden) {
    actor(actorId, Rol.ADMINISTRADOR);
    return detalles(salidas.listar(filtro, paginacion, orden));
  }

  public DetalleSalidaCampo cambiarEstado(Long actorId, Long id, EstadoSalida nuevo) {
    actor(actorId, Rol.ADMINISTRADOR);
    Validaciones.referencia(id);
    salidas.bloquearPorId(id).orElseThrow(this::ausente).cambiarEstado(nuevo, ahora());
    return detalle(salidas.cambiarEstado(id, nuevo));
  }

  @Transactional(readOnly = true)
  public Pagina<DetalleSalidaCampo> listarAsignadas(
      Long actorId, FiltroSalidasTecnico filtro, Paginacion paginacion, OrdenSalidas orden) {
    var tecnico = actor(actorId, Rol.TECNICO);
    var pagina = salidas.listarAsignadas(tecnico.id(), filtro, paginacion, orden);
    pagina.contenido().forEach(s -> s.exigirAsignado(tecnico));
    return detalles(pagina);
  }

  @Transactional(readOnly = true)
  public DetalleSalidaCampo obtenerAsignada(Long actorId, Long id) {
    var tecnico = actor(actorId, Rol.TECNICO);
    Validaciones.referencia(id);
    var salida = salidas.buscarAsignadaPorId(id, tecnico.id()).orElseThrow(this::ausente);
    salida.exigirAsignado(tecnico);
    return detalle(salida);
  }
}
