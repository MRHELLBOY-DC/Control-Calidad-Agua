package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.salidascampo.application.service.ProgramacionSalidasService;
import com.agua.admin.salidascampo.domain.exception.*;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;

class ProgramacionSalidasTest {
  SalidaCampoRepository salidas;
  UsuarioRepository usuarios;
  CuerpoAguaRepository cuerpos;
  ProgramacionSalidasService servicio;
  Usuario admin, tecnico, otro;
  CuerpoAgua cuerpo;
  LocalDateTime fecha = LocalDateTime.of(2026, 11, 29, 12, 0);
  OrdenSalidas orden =
      new OrdenSalidas(OrdenSalidas.Campo.FECHA_INICIO, OrdenSalidas.Direccion.DESC);

  PlanSalida plan() {
    return new PlanSalida(
        "Monitoreo",
        LocalDate.of(2026, 12, 5),
        LocalDate.of(2026, 12, 8),
        List.of(2L),
        List.of(10L));
  }

  SalidaCampo existente(long muestras, EstadoSalida estado) {
    return new SalidaCampo(
        50L,
        "Monitoreo",
        plan().periodo(),
        estado,
        admin,
        Set.of(tecnico),
        Set.of(10L),
        muestras,
        fecha,
        fecha);
  }

  @BeforeEach
  void preparar() {
    salidas = mock(SalidaCampoRepository.class);
    usuarios = mock(UsuarioRepository.class);
    cuerpos = mock(CuerpoAguaRepository.class);
    admin = usuario(1, Rol.ADMINISTRADOR);
    tecnico = usuario(2, Rol.TECNICO);
    otro = usuario(3, Rol.TECNICO);
    cuerpo =
        new CuerpoAgua(
            10L, "Rio", "Descripcion", TipoCuerpoAgua.RIO, new Coordenadas(n("0"), n("0")), 7L);
    when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(admin));
    when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(tecnico));
    when(usuarios.buscarPorId(3L)).thenReturn(Optional.of(otro));
    when(usuarios.buscarPorIds(Set.of(2L))).thenReturn(List.of(tecnico));
    when(cuerpos.buscarPorIds(Set.of(10L))).thenReturn(List.of(cuerpo));
    when(salidas.bloquearPorId(50L)).thenReturn(Optional.of(existente(0, EstadoSalida.PROGRAMADA)));
    when(salidas.guardar(any()))
        .thenAnswer(
            i -> {
              SalidaCampo s = i.getArgument(0);
              return new SalidaCampo(
                  s.id() == null ? 50L : s.id(),
                  s.descripcion(),
                  s.periodo(),
                  s.estado(),
                  s.administrador(),
                  s.tecnicos(),
                  s.cuerposAguaIds(),
                  s.muestreosRegistrados(),
                  s.creadoEn(),
                  s.actualizadoEn());
            });
    servicio =
        new ProgramacionSalidasService(
            salidas,
            usuarios,
            cuerpos,
            Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
  }

  @Test
  void crearCorrectamenteObtieneAdministradorYEstadoInicial() {
    var detalle = servicio.crear(1L, plan());
    var s = detalle.salida();
    assertEquals(admin.id(), s.administrador().id());
    assertEquals(EstadoSalida.PROGRAMADA, s.estado());
    assertEquals(Set.of(10L), s.cuerposAguaIds());
    assertEquals(Set.of(tecnico), s.tecnicos());
    assertNotNull(s.creadoEn());
    assertEquals(1, detalle.cuerposAgua().size());
  }

  @Test
  void fechasYDescripcionInvalidas() {
    var p = plan();
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new PlanSalida("", p.fechaInicio(), p.fechaFin(), p.tecnicosIds(), p.cuerposAguaIds()));
    assertThrows(
        ReglaNegocioException.class,
        () -> new PlanSalida("Plan", null, p.fechaFin(), p.tecnicosIds(), p.cuerposAguaIds()));
    assertThrows(
        ReglaNegocioException.class,
        () -> new PlanSalida("Plan", p.fechaInicio(), null, p.tecnicosIds(), p.cuerposAguaIds()));
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new PlanSalida(
                "Plan", p.fechaFin(), p.fechaInicio(), p.tecnicosIds(), p.cuerposAguaIds()));
  }

  @Test
  void noAceptaAsignacionesVaciasNiDuplicadas() {
    var p = plan();
    assertThrows(
        ReglaNegocioException.class,
        () -> new PlanSalida("Plan", p.fechaInicio(), p.fechaFin(), List.of(), p.cuerposAguaIds()));
    assertThrows(
        ReglaNegocioException.class,
        () -> new PlanSalida("Plan", p.fechaInicio(), p.fechaFin(), p.tecnicosIds(), List.of()));
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new PlanSalida(
                "Plan", p.fechaInicio(), p.fechaFin(), List.of(2L, 2L), p.cuerposAguaIds()));
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new PlanSalida(
                "Plan", p.fechaInicio(), p.fechaFin(), p.tecnicosIds(), List.of(10L, 10L)));
  }

  @Test
  void tecnicoInexistente() {
    when(usuarios.buscarPorIds(Set.of(2L))).thenReturn(List.of());
    assertThrows(RecursoNoEncontradoException.class, () -> servicio.crear(1L, plan()));
    verify(salidas, never()).guardar(any());
  }

  @Test
  void tecnicoInactivo() {
    var u =
        new Usuario(
            tecnico.id(),
            tecnico.nombre(),
            tecnico.apellido(),
            tecnico.correo(),
            tecnico.passwordHash(),
            tecnico.rol(),
            EstadoUsuario.INACTIVO,
            tecnico.creadoEn(),
            tecnico.actualizadoEn());
    when(usuarios.buscarPorIds(Set.of(2L))).thenReturn(List.of(u));
    assertThrows(ReglaNegocioException.class, () -> servicio.crear(1L, plan()));
    verify(salidas, never()).guardar(any());
  }

  @Test
  void administradorNoPuedeAsignarseComoTecnico() {
    var p = plan();
    when(usuarios.buscarPorIds(Set.of(1L))).thenReturn(List.of(admin));
    assertThrows(
        ReglaNegocioException.class,
        () ->
            servicio.crear(
                1L,
                new PlanSalida(
                    p.descripcion(),
                    p.fechaInicio(),
                    p.fechaFin(),
                    List.of(1L),
                    p.cuerposAguaIds())));
  }

  @Test
  void cuerpoInexistente() {
    when(cuerpos.buscarPorIds(Set.of(10L))).thenReturn(List.of());
    assertThrows(RecursoNoEncontradoException.class, () -> servicio.crear(1L, plan()));
    verify(salidas, never()).guardar(any());
  }

  @Test
  void editaSinMuestrasYPreservaAdministradorYCreacion() {
    var d = servicio.editar(1L, 50L, plan());
    assertEquals(50L, d.salida().id());
    assertEquals(admin.id(), d.salida().administrador().id());
    assertEquals(fecha, d.salida().creadoEn());
    verify(salidas).guardar(any());
  }

  @Test
  void edicionConMuestrasRechazada() {
    when(salidas.bloquearPorId(50L)).thenReturn(Optional.of(existente(1, EstadoSalida.PROGRAMADA)));
    assertThrows(SalidaBloqueadaException.class, () -> servicio.editar(1L, 50L, plan()));
    verify(salidas, never()).guardar(any());
  }

  @Test
  void eliminaSinMuestras() {
    servicio.eliminar(1L, 50L);
    verify(salidas).eliminar(50L);
  }

  @Test
  void noEliminaConMuestras() {
    when(salidas.bloquearPorId(50L))
        .thenReturn(Optional.of(existente(1, EstadoSalida.EN_PROGRESO)));
    assertThrows(SalidaBloqueadaException.class, () -> servicio.eliminar(1L, 50L));
    verify(salidas, never()).eliminar(any());
  }

  @Test
  void obtieneAsignacionPropia() {
    when(salidas.buscarAsignadaPorId(50L, 2L))
        .thenReturn(Optional.of(existente(0, EstadoSalida.PROGRAMADA)));
    assertEquals(50L, servicio.obtenerAsignada(2L, 50L).salida().id());
    verify(salidas).buscarAsignadaPorId(50L, 2L);
  }

  @Test
  void noObtieneSalidaAjenaNiSiAdaptadorLaDevuelvePorError() {
    assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtenerAsignada(3L, 50L));
    when(salidas.buscarAsignadaPorId(50L, 3L))
        .thenReturn(Optional.of(existente(0, EstadoSalida.PROGRAMADA)));
    assertThrows(RecursoNoEncontradoException.class, () -> servicio.obtenerAsignada(3L, 50L));
  }

  @Test
  void listaTecnicoSiempreConSuIdentidad() {
    var filtro = new FiltroSalidasTecnico(EstadoSalida.PROGRAMADA, null, null);
    var paginacion = new Paginacion(0, 10);
    when(salidas.listarAsignadas(2L, filtro, paginacion, orden))
        .thenReturn(new Pagina<>(List.of(existente(0, EstadoSalida.PROGRAMADA)), 0, 10, 1));
    assertEquals(1, servicio.listarAsignadas(2L, filtro, paginacion, orden).total());
    verify(salidas).listarAsignadas(2L, filtro, paginacion, orden);
  }

  @Test
  void filtrosAdministrativosSeDeleganSinTiposJpa() {
    var f =
        new FiltroSalidasCampo(
            1L,
            2L,
            3L,
            10L,
            2L,
            EstadoSalida.PROGRAMADA,
            LocalDate.of(2026, 12, 5),
            LocalDate.of(2026, 12, 8));
    var p = new Paginacion(0, 10);
    when(salidas.listar(f, p, orden))
        .thenReturn(new Pagina<>(List.of(existente(0, EstadoSalida.PROGRAMADA)), 0, 10, 1));
    assertEquals(1, servicio.listar(1L, f, p, orden).total());
    verify(salidas).listar(f, p, orden);
  }

  @Test
  void permisosTambienSeValidanEnAplicacion() {
    assertThrows(AccesoSalidaDenegadoException.class, () -> servicio.crear(2L, plan()));
    assertThrows(AccesoSalidaDenegadoException.class, () -> servicio.obtenerAsignada(1L, 50L));
  }

  @Test
  void transicionValidaEInvalida() {
    var siguiente = existente(0, EstadoSalida.EN_PROGRESO);
    when(salidas.cambiarEstado(50L, EstadoSalida.EN_PROGRESO)).thenReturn(siguiente);
    assertEquals(
        EstadoSalida.EN_PROGRESO,
        servicio.cambiarEstado(1L, 50L, EstadoSalida.EN_PROGRESO).salida().estado());
    assertThrows(
        TransicionSalidaInvalidaException.class,
        () -> servicio.cambiarEstado(1L, 50L, EstadoSalida.FINALIZADA));
    verify(salidas, never()).cambiarEstado(50L, EstadoSalida.FINALIZADA);
  }

  @Test
  void filtrosConRangoInvertidoSeRechazan() {
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new FiltroSalidasCampo(
                null,
                null,
                null,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 5)));
  }
}
