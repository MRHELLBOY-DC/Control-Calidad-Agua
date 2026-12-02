package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.agua.admin.archivos.domain.port.ServicioArchivosPort;
import com.agua.admin.dashboard.application.service.ConsultarDashboardService;
import com.agua.admin.dashboard.domain.port.DashboardRepository;
import com.agua.admin.portalpublico.application.service.ConsultarPortalPublicoService;
import com.agua.admin.portalpublico.domain.port.*;
import com.agua.admin.publicaciones.application.service.PublicarMuestreoService;
import com.agua.admin.publicaciones.domain.model.*;
import com.agua.admin.publicaciones.domain.port.PublicacionRepository;
import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.reportes.application.service.ConsultarReportesService;
import com.agua.admin.reportes.domain.port.ReportesRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.valueobject.*;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.io.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;

class ConsultasYPublicacionesTest {
  UsuarioRepository usuarios;
  PublicacionRepository pubs;
  PublicarMuestreoService servicio;
  Publicacion p;
  Clock clock = Clock.fixed(Instant.parse("2026-11-29T15:00:00Z"), ZoneOffset.UTC);

  @BeforeEach
  void init() {
    usuarios = mock(UsuarioRepository.class);
    pubs = mock(PublicacionRepository.class);
    when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(usuario(1, Rol.ADMINISTRADOR)));
    when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(usuario(2, Rol.TECNICO)));
    p =
        new Publicacion(
            77L,
            50L,
            "Titulo",
            null,
            1L,
            LocalDateTime.of(2026, 11, 29, 14, 0),
            10L,
            LocalDateTime.of(2026, 11, 29, 14, 0),
            EstadoPublicacion.PUBLICADA);
    when(pubs.buscarPorId(77L)).thenReturn(Optional.of(p));
    when(pubs.guardar(any())).thenAnswer(i -> i.getArgument(0));
    when(pubs.actualizar(any(), any(), any())).thenAnswer(i -> i.getArgument(0));
    servicio = new PublicarMuestreoService(pubs, usuarios, clock);
  }

  @Test
  void actorAutomaticoAlPublicar() {
    var p = servicio.publicar(1L, 50L, "Titulo", null);
    assertEquals(1L, p.administradorId());
    verify(pubs).guardar(any());
  }

  @Test
  void tecnicoNoPublicaNiEdita() {
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> servicio.publicar(2L, 50L, "Titulo", null));
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> servicio.editar(2L, 77L, "Nuevo", null));
    verify(pubs, never()).guardar(any());
  }

  @Test
  void edicionRegistraAccion() {
    servicio.editar(1L, 77L, "Nuevo", "Articulo");
    verify(pubs)
        .actualizar(
            argThat(v -> v.titulo().equals("Nuevo") && v.muestreoId() == 50L),
            eq(1L),
            eq(AccionPublicacion.Tipo.EDITAR));
  }

  @Test
  void retiroConservaPublicacion() {
    assertEquals(EstadoPublicacion.RETIRADA, servicio.retirar(1L, 77L).estado());
    verify(pubs).actualizar(any(), eq(1L), eq(AccionPublicacion.Tipo.RETIRAR));
  }

  @Test
  void republicaUsandoRegistroAnterior() {
    when(pubs.buscarPorId(77L))
        .thenReturn(Optional.of(p.retirar(usuario(1, Rol.ADMINISTRADOR), p.publicadoEn())));
    assertEquals(77L, servicio.republicar(1L, 77L).id());
    verify(pubs, never()).guardar(any());
  }

  @Test
  void recursoPublicoAusenteNoSeExpone() {
    var repo = mock(PortalPublicoRepository.class);
    var vis = mock(VisibilidadArchivoRepository.class);
    var remoto = mock(ServicioArchivosPort.class);
    var portal = new ConsultarPortalPublicoService(repo, vis, remoto);
    assertThrows(RecursoNoEncontradoException.class, () -> portal.publicacion(77L));
    assertThrows(RecursoNoEncontradoException.class, () -> portal.cuerpo(10L));
  }

  @Test
  void archivoPrivadoNoInvocaMicroservicio() {
    var remoto = mock(ServicioArchivosPort.class);
    var portal =
        new ConsultarPortalPublicoService(
            mock(PortalPublicoRepository.class), mock(VisibilidadArchivoRepository.class), remoto);
    assertThrows(
        RecursoNoEncontradoException.class,
        () -> portal.contenido(true, 77L, 5L, null, false, h -> {}, new ByteArrayOutputStream()));
    verifyNoInteractions(remoto);
  }

  @Test
  void archivoAutorizadoSeResuelvePorAsociacion() {
    var vis = mock(VisibilidadArchivoRepository.class);
    var remoto = mock(ServicioArchivosPort.class);
    var uuid = UUID.randomUUID();
    when(vis.contenidoPublicacion(77L, 5L)).thenReturn(Optional.of(uuid));
    var portal =
        new ConsultarPortalPublicoService(mock(PortalPublicoRepository.class), vis, remoto);
    var out = new ByteArrayOutputStream();
    portal.contenido(true, 77L, 5L, "bytes=0-10", false, h -> {}, out);
    verify(remoto).contenido(eq(uuid), eq("bytes=0-10"), eq(false), any(), eq(out));
  }

  @Test
  void tecnicoNoConsultaReportes() {
    var repo = mock(ReportesRepository.class);
    var casos = new ConsultarReportesService(repo, usuarios);
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> casos.territorios(2L, false, FiltroLectura.vacio(), new Paginacion(0, 10)));
    verifyNoInteractions(repo);
  }

  @Test
  void filtrosDeReporteLleganAlPuerto() {
    var repo = mock(ReportesRepository.class);
    var casos = new ConsultarReportesService(repo, usuarios);
    var f =
        new FiltroLectura(
            1L,
            2L,
            3L,
            10L,
            2L,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 31),
            null,
            null,
            null,
            null);
    var pagina = new Paginacion(0, 10);
    casos.territorios(1L, false, f, pagina);
    verify(repo).territorios(false, f, pagina);
  }

  @Test
  void dashboardTecnicoFijaIdentidadAutenticada() {
    var repo = mock(DashboardRepository.class);
    var casos = new ConsultarDashboardService(repo, usuarios, clock);
    casos.tecnico(2L);
    verify(repo).tecnico(eq(2L), eq(LocalDate.of(2026, 11, 29)));
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> casos.administrador(2L));
  }

  @Test
  void validacionesDeFiltroYOrden() {
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new FiltroLectura(
                null,
                null,
                null,
                null,
                null,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 1, 1),
                null,
                null,
                null,
                null));
    assertThrows(
        ReglaNegocioException.class,
        () -> OrdenLectura.parse("password,asc", "nombre,asc", Set.of("nombre")));
  }
}
