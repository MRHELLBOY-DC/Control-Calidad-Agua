package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.muestreos.application.service.RegistrarMuestreoService;
import com.agua.admin.muestreos.application.usecase.*;
import com.agua.admin.muestreos.domain.model.*;
import com.agua.admin.muestreos.domain.port.*;
import com.agua.admin.muestreos.domain.valueobject.*;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;

class GestionMuestreosTest {
  MuestreoRepository repo;
  UsuarioRepository usuarios;
  SalidaCampoRepository salidas;
  AnalisisTurbidezRepository turbidez;
  AnalisisCaudalRepository caudal;
  ArchivoRepository archivos;
  RevisionMuestreoRepository revisiones;
  CuerpoAguaRepository cuerpos;
  RegistrarMuestreoService service;
  final LocalDateTime fecha = LocalDateTime.of(2026, 11, 29, 12, 0);
  Muestreo m;

  ComandoMuestreo comando(boolean completo) {
    return new ComandoMuestreo(
        1L,
        10L,
        fecha,
        "Datos",
        completo ? new MedicionTurbidez(n("12.5")) : null,
        completo ? new MedicionCaudal(n("5"), n("1.5"), n("0.8")) : null,
        null);
  }

  void estado(EstadoMuestreo e) {
    m = new Muestreo(50L, fecha, "Original", 2L, 10L, 1L, e, fecha.minusHours(1), fecha);
    when(repo.buscarPropio(50L, 2L)).thenReturn(Optional.of(m));
    when(repo.buscarPorId(50L)).thenReturn(Optional.of(m));
    when(repo.bloquearPorId(50L)).thenReturn(Optional.of(m));
  }

  @BeforeEach
  void preparar() {
    repo = mock(MuestreoRepository.class);
    usuarios = mock(UsuarioRepository.class);
    salidas = mock(SalidaCampoRepository.class);
    turbidez = mock(AnalisisTurbidezRepository.class);
    caudal = mock(AnalisisCaudalRepository.class);
    archivos = mock(ArchivoRepository.class);
    revisiones = mock(RevisionMuestreoRepository.class);
    cuerpos = mock(CuerpoAguaRepository.class);
    service =
        new RegistrarMuestreoService(
            salidas,
            usuarios,
            repo,
            turbidez,
            caudal,
            archivos,
            revisiones,
            cuerpos,
            Clock.fixed(Instant.parse("2026-11-29T15:00:00Z"), ZoneOffset.UTC));
    when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(usuario(1, Rol.ADMINISTRADOR)));
    when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(usuario(2, Rol.TECNICO)));
    when(usuarios.buscarPorId(3L)).thenReturn(Optional.of(usuario(3, Rol.TECNICO)));
    when(salidas.bloquearPorId(1L)).thenReturn(Optional.of(salida(1)));
    when(salidas.buscarPorId(1L)).thenReturn(Optional.of(salida(1)));
    when(repo.guardar(any()))
        .thenAnswer(
            i -> {
              Muestreo v = i.getArgument(0);
              return new Muestreo(
                  v.id() == null ? 50L : v.id(),
                  v.fechaHora(),
                  v.observaciones(),
                  v.tecnicoId(),
                  v.cuerpoAguaId(),
                  v.salidaCampoId(),
                  v.estado(),
                  v.creadoEn() == null ? fecha : v.creadoEn(),
                  fecha.plusHours(3));
            });
    when(turbidez.buscarPorMuestreo(50L))
        .thenReturn(Optional.of(new AnalisisTurbidez(5L, 50L, n("12.5"))));
    when(caudal.buscarPorMuestreo(50L))
        .thenReturn(Optional.of(new AnalisisCaudal(6L, 50L, n("5"), n("1.5"), n("0.8"))));
    estado(EstadoMuestreo.BORRADOR);
  }

  @Test
  void registroCompletoUsaTecnicoAutenticadoYCalculosDominio() {
    var d = service.registrar(2L, comando(true));
    assertEquals(2L, d.muestreo().tecnicoId());
    assertEquals(EstadoMuestreo.BORRADOR, d.muestreo().estado());
    verify(turbidez).guardar(any(AnalisisTurbidez.class));
    verify(caudal).guardar(any(AnalisisCaudal.class));
    assertEquals(0, n("6").compareTo(d.caudal().caudal()));
  }

  @Test
  void borradorIncompletoNoExigeAnalisis() {
    service.registrar(2L, comando(false));
    verify(turbidez).eliminarPorMuestreo(50L);
    verify(caudal).eliminarPorMuestreo(50L);
  }

  @Test
  void salidaInexistente() {
    when(salidas.bloquearPorId(1L)).thenReturn(Optional.empty());
    assertThrows(RecursoNoEncontradoException.class, () -> service.registrar(2L, comando(true)));
    verify(repo, never()).guardar(any());
  }

  @Test
  void tecnicoNoAsignado() {
    assertThrows(RecursoNoEncontradoException.class, () -> service.registrar(3L, comando(true)));
    verify(repo, never()).guardar(any());
  }

  @Test
  void tecnicoInactivo() {
    var u = usuario(2, Rol.TECNICO);
    when(usuarios.buscarPorId(2L))
        .thenReturn(
            Optional.of(
                new com.agua.admin.usuarios.domain.model.Usuario(
                    u.id(),
                    u.nombre(),
                    u.apellido(),
                    u.correo(),
                    u.passwordHash(),
                    u.rol(),
                    EstadoUsuario.INACTIVO,
                    u.creadoEn(),
                    u.actualizadoEn())));
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> service.registrar(2L, comando(true)));
  }

  @Test
  void cuerpoNoAsignado() {
    var c = comando(true);
    assertThrows(
        ReglaNegocioException.class,
        () ->
            service.registrar(
                2L, new ComandoMuestreo(1L, 11L, fecha, null, c.turbidez(), c.caudal(), null)));
  }

  @Test
  void fechaFueraDePeriodo() {
    var c = comando(true);
    assertThrows(
        ReglaNegocioException.class,
        () ->
            service.registrar(
                2L,
                new ComandoMuestreo(
                    1L, 10L, fecha.minusDays(1), null, c.turbidez(), c.caudal(), null)));
  }

  @Test
  void editaBorradorConservandoIdentidades() {
    var d = service.editar(2L, 50L, comando(true));
    assertEquals(m.id(), d.muestreo().id());
    assertEquals(m.creadoEn(), d.muestreo().creadoEn());
    assertEquals("Datos", d.muestreo().observaciones());
  }

  @Test
  void noReasignaCuerpo() {
    var c = comando(true);
    assertThrows(
        ReglaNegocioException.class,
        () ->
            service.editar(
                2L,
                50L,
                new ComandoMuestreo(1L, 11L, fecha, null, c.turbidez(), c.caudal(), null)));
    verify(repo, never()).guardar(any());
  }

  @Test
  void pendienteNoEditable() {
    estado(EstadoMuestreo.PENDIENTE_REVISION);
    assertThrows(ReglaNegocioException.class, () -> service.editar(2L, 50L, comando(true)));
    verify(turbidez, never()).guardar(any());
  }

  @Test
  void aprobadoNoEditable() {
    estado(EstadoMuestreo.APROBADO);
    assertThrows(ReglaNegocioException.class, () -> service.editar(2L, 50L, comando(true)));
  }

  @Test
  void enviaRevisionYRegistraActor() {
    var d = service.enviarRevision(2L, 50L);
    assertEquals(EstadoMuestreo.PENDIENTE_REVISION, d.muestreo().estado());
    verify(revisiones)
        .guardar(
            argThat(
                r ->
                    r.responsableId() == 2L
                        && r.estadoAnterior() == EstadoMuestreo.BORRADOR
                        && r.estadoNuevo() == EstadoMuestreo.PENDIENTE_REVISION));
  }

  @Test
  void noEnviaAnalisisIncompletos() {
    when(caudal.buscarPorMuestreo(50L)).thenReturn(Optional.empty());
    assertThrows(ReglaNegocioException.class, () -> service.enviarRevision(2L, 50L));
    verify(revisiones, never()).guardar(any());
  }

  @Test
  void apruebaPendienteComoAdministrador() {
    estado(EstadoMuestreo.PENDIENTE_REVISION);
    assertEquals(EstadoMuestreo.APROBADO, service.aprobar(1L, 50L).muestreo().estado());
    verify(revisiones)
        .guardar(
            argThat(r -> r.responsableId() == 1L && r.estadoNuevo() == EstadoMuestreo.APROBADO));
    verify(archivos, never()).guardar(any());
  }

  @Test
  void observaConMotivoSinCambiarDatos() {
    estado(EstadoMuestreo.PENDIENTE_REVISION);
    var d = service.observar(1L, 50L, " Revisar profundidad ");
    assertEquals(m.observaciones(), d.muestreo().observaciones());
    verify(revisiones).guardar(argThat(r -> r.motivo().equals("Revisar profundidad")));
    verify(turbidez, never()).guardar(any());
    verify(caudal, never()).guardar(any());
  }

  @Test
  void motivoObligatorio() {
    estado(EstadoMuestreo.PENDIENTE_REVISION);
    assertThrows(ReglaNegocioException.class, () -> service.observar(1L, 50L, " "));
    verify(repo, never()).guardar(any());
  }

  @Test
  void corrigeObservadoYPermiteNuevoEnvio() {
    estado(EstadoMuestreo.OBSERVADO);
    assertEquals(
        EstadoMuestreo.OBSERVADO, service.editar(2L, 50L, comando(true)).muestreo().estado());
    assertEquals(
        EstadoMuestreo.PENDIENTE_REVISION, service.enviarRevision(2L, 50L).muestreo().estado());
  }

  @Test
  void rechazaTransicionSinEnvio() {
    assertThrows(ReglaNegocioException.class, () -> service.aprobar(1L, 50L));
    verify(revisiones, never()).guardar(any());
  }

  @Test
  void tecnicoNoApruebaYAdministradorNoRegistra() {
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> service.aprobar(2L, 50L));
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> service.registrar(1L, comando(true)));
  }

  @Test
  void recursoAjenoNoSeConsultaNiEdita() {
    assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(3L, 50L));
    assertThrows(RecursoNoEncontradoException.class, () -> service.editar(3L, 50L, comando(true)));
  }

  @Test
  void listaPropiosIgnoraTecnicoEnviado() {
    var f = new FiltroMuestreos(null, null, null, null, 3L, null, null, null, null, null);
    var p = new Paginacion(0, 10);
    var o = new OrdenMuestreos(OrdenMuestreos.Campo.ID, OrdenMuestreos.Direccion.ASC);
    when(repo.listar(any(), eq(p), eq(o))).thenReturn(new Pagina<>(List.of(), 0, 10, 0));
    service.listarPropios(2L, f, p, o);
    verify(repo).listar(eq(f.paraTecnico(2L)), eq(p), eq(o));
  }

  @Test
  void filtrosAdministrativosSePreservan() {
    var f =
        new FiltroMuestreos(
            1L,
            2L,
            3L,
            10L,
            2L,
            1L,
            EstadoMuestreo.BORRADOR,
            ClasificacionTurbidez.TURBIA,
            fecha.toLocalDate(),
            fecha.toLocalDate());
    var p = new Paginacion(0, 10);
    var o = new OrdenMuestreos(OrdenMuestreos.Campo.ID, OrdenMuestreos.Direccion.ASC);
    when(repo.listar(f, p, o)).thenReturn(new Pagina<>(List.of(), 0, 10, 0));
    service.listar(1L, f, p, o);
    verify(repo).listar(f, p, o);
  }
}
