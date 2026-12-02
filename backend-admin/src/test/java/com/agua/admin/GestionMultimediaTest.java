package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.agua.admin.archivos.application.service.GestionarMultimediaService;
import com.agua.admin.archivos.domain.exception.ServicioArchivosException;
import com.agua.admin.archivos.domain.model.*;
import com.agua.admin.archivos.domain.model.OperacionArchivo.*;
import com.agua.admin.archivos.domain.port.*;
import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.muestreos.domain.model.Muestreo;
import com.agua.admin.muestreos.domain.port.MuestreoRepository;
import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.io.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.transaction.*;
import org.springframework.transaction.support.SimpleTransactionStatus;

class GestionMultimediaTest {
  ArchivoRepository archivos;
  OperacionArchivoRepository operaciones;
  ImagenPrincipalRepository principales;
  ServicioArchivosPort remoto;
  UsuarioRepository usuarios;
  CuerpoAguaRepository cuerpos;
  MuestreoRepository muestras;
  SalidaCampoRepository salidas;
  GestionarMultimediaService servicio;
  Map<UUID, OperacionArchivo> pendientes;
  final UUID external = UUID.randomUUID();
  final LocalDateTime ahora = LocalDateTime.of(2026, 11, 29, 15, 0);

  Archivo ref(Long muestra) {
    return new Archivo(
        99L,
        external.toString(),
        "rio.png",
        "image/png",
        100,
        "files:" + external,
        ahora,
        muestra,
        muestra == null ? 10L : null,
        true);
  }

  void muestra(EstadoMuestreo estado) {
    var m = new Muestreo(50L, ahora, "Datos", 2L, 10L, 1L, estado, ahora, ahora);
    when(muestras.buscarPropio(50L, 2L)).thenReturn(Optional.of(m));
    when(muestras.buscarPorId(50L)).thenReturn(Optional.of(m));
    when(muestras.bloquearPorId(50L)).thenReturn(Optional.of(m));
  }

  @BeforeEach
  void init() {
    archivos = mock(ArchivoRepository.class);
    operaciones = mock(OperacionArchivoRepository.class);
    principales = mock(ImagenPrincipalRepository.class);
    remoto = mock(ServicioArchivosPort.class);
    usuarios = mock(UsuarioRepository.class);
    cuerpos = mock(CuerpoAguaRepository.class);
    muestras = mock(MuestreoRepository.class);
    salidas = mock(SalidaCampoRepository.class);
    pendientes = new HashMap<>();
    var manager = mock(PlatformTransactionManager.class);
    when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
    servicio =
        new GestionarMultimediaService(
            archivos,
            operaciones,
            principales,
            remoto,
            usuarios,
            cuerpos,
            muestras,
            salidas,
            Clock.fixed(Instant.parse("2026-11-29T15:00:00Z"), ZoneOffset.UTC),
            manager,
            300);
    when(usuarios.buscarPorId(1L)).thenReturn(Optional.of(usuario(1, Rol.ADMINISTRADOR)));
    when(usuarios.buscarPorId(2L)).thenReturn(Optional.of(usuario(2, Rol.TECNICO)));
    when(usuarios.buscarPorId(3L)).thenReturn(Optional.of(usuario(3, Rol.TECNICO)));
    var cuerpo =
        new CuerpoAgua(
            10L, "Rio", "Descripcion", TipoCuerpoAgua.RIO, new Coordenadas(n("1"), n("2")), 1L);
    when(cuerpos.bloquearPorId(anyLong())).thenReturn(Optional.of(cuerpo));
    when(cuerpos.buscarPorId(anyLong())).thenReturn(Optional.of(cuerpo));
    when(salidas.bloquearPorId(1L)).thenReturn(Optional.of(salida(1)));
    when(salidas.buscarPorId(1L)).thenReturn(Optional.of(salida(1)));
    muestra(EstadoMuestreo.BORRADOR);
    when(operaciones.guardar(any()))
        .thenAnswer(
            i -> {
              OperacionArchivo op = i.getArgument(0);
              pendientes.put(op.id(), op);
              return op;
            });
    when(operaciones.bloquear(any()))
        .thenAnswer(i -> Optional.ofNullable(pendientes.get(i.getArgument(0))));
    when(remoto.subir(any(), any(), any(), any(), anyLong(), any()))
        .thenAnswer(
            i ->
                new ArchivoRemoto(
                    i.getArgument(0),
                    i.getArgument(2),
                    i.getArgument(3),
                    i.getArgument(4),
                    i.getArgument(1),
                    Instant.parse("2026-11-29T15:00:00Z")));
    when(archivos.guardar(any()))
        .thenAnswer(
            i -> {
              Archivo a = i.getArgument(0);
              return new Archivo(
                  99L,
                  a.archivoExternoId(),
                  a.nombreOriginal(),
                  a.tipoMime(),
                  a.tamano(),
                  a.referenciaAlmacenamiento(),
                  a.registradoEn(),
                  a.muestreoId(),
                  a.cuerpoAguaId(),
                  a.gestionado());
            });
    when(archivos.buscarPorId(99L)).thenReturn(Optional.of(ref(null)));
  }

  Archivo subir(Long actor, TipoRecurso tipo, Long id) {
    return servicio.subir(
        actor, tipo, id, "rio.png", "image/png", 100, new ByteArrayInputStream(new byte[100]));
  }

  @Test
  void asociaConCuerpoYCompletaOperacion() {
    var a = subir(1L, TipoRecurso.CUERPO_AGUA, 10L);
    assertEquals(10L, a.cuerpoAguaId());
    assertTrue(a.gestionado());
    assertEquals(Estado.COMPLETADA, pendientes.values().iterator().next().estado());
    verify(remoto, never()).eliminar(any());
  }

  @Test
  void asociaMuestreoAutorizado() {
    assertEquals(50L, subir(2L, TipoRecurso.MUESTREO, 50L).muestreoId());
  }

  @Test
  void otroTecnicoNoCargaNiConsulta() {
    assertThrows(RecursoNoEncontradoException.class, () -> subir(3L, TipoRecurso.MUESTREO, 50L));
    assertThrows(
        RecursoNoEncontradoException.class, () -> servicio.listar(3L, TipoRecurso.MUESTREO, 50L));
    verifyNoInteractions(remoto);
  }

  @Test
  void aprobadoNoAdmiteNuevasEvidencias() {
    muestra(EstadoMuestreo.APROBADO);
    assertThrows(ConflictoRecursoException.class, () -> subir(2L, TipoRecurso.MUESTREO, 50L));
    verifyNoInteractions(remoto);
  }

  @Test
  void aprobadoNoEliminaEvidencias() {
    muestra(EstadoMuestreo.APROBADO);
    when(archivos.buscarPorId(99L)).thenReturn(Optional.of(ref(50L)));
    assertThrows(
        ConflictoRecursoException.class,
        () -> servicio.eliminar(2L, TipoRecurso.MUESTREO, 50L, 99L));
    verify(archivos, never()).eliminarReferenciaDeMuestreo(any(), any());
  }

  @Test
  void archivoDeOtroRecursoNoSeEntrega() {
    assertThrows(
        RecursoNoEncontradoException.class,
        () ->
            servicio.contenido(
                1L,
                TipoRecurso.CUERPO_AGUA,
                11L,
                99L,
                null,
                false,
                h -> {},
                new ByteArrayOutputStream()));
    verifyNoInteractions(remoto);
  }

  @Test
  void compensacionSiFallaAsociacion() {
    doThrow(new ConflictoRecursoException("Asociacion fallida")).when(archivos).guardar(any());
    assertThrows(ConflictoRecursoException.class, () -> subir(1L, TipoRecurso.CUERPO_AGUA, 10L));
    verify(remoto).eliminar(any());
    assertEquals(Estado.CANCELADA, pendientes.values().iterator().next().estado());
  }

  @Test
  void timeoutDeCargaNoSeReintentaYSeCompensaIdConocido() {
    when(remoto.subir(any(), any(), any(), any(), anyLong(), any()))
        .thenThrow(new ServicioArchivosException(503, "Timeout"));
    assertThrows(ServicioArchivosException.class, () -> subir(1L, TipoRecurso.CUERPO_AGUA, 10L));
    verify(remoto, times(1)).subir(any(), any(), any(), any(), anyLong(), any());
    verify(remoto).eliminar(any());
  }

  @Test
  void compensacionFallidaQuedaPersistidaParaRecuperacion() {
    doThrow(new ConflictoRecursoException("Fallo")).when(archivos).guardar(any());
    doThrow(new ServicioArchivosException(503, "Sin servicio")).when(remoto).eliminar(any());
    assertThrows(ConflictoRecursoException.class, () -> subir(1L, TipoRecurso.CUERPO_AGUA, 10L));
    assertEquals(Estado.COMPENSAR, pendientes.values().iterator().next().estado());
  }

  @Test
  void borrarRetiraAsociacionAntesDelBinario() {
    assertTrue(servicio.eliminar(1L, TipoRecurso.CUERPO_AGUA, 10L, 99L));
    var order = inOrder(archivos, remoto);
    order.verify(archivos).eliminarReferenciaDeCuerpo(99L, 10L);
    order.verify(remoto).eliminar(external);
  }

  @Test
  void borradoNoDisponibleSeEncolaSinRestaurarReferencia() {
    doThrow(new ServicioArchivosException(503, "Sin servicio")).when(remoto).eliminar(any());
    assertFalse(servicio.eliminar(1L, TipoRecurso.CUERPO_AGUA, 10L, 99L));
    verify(archivos).eliminarReferenciaDeCuerpo(99L, 10L);
    assertEquals(Estado.BORRADO_PENDIENTE, pendientes.get(external).estado());
  }

  @Test
  void workerCompletaBorradosPersistidos() {
    pendientes.put(
        external,
        new OperacionArchivo(
            external,
            TipoRecurso.CUERPO_AGUA,
            10L,
            1L,
            Estado.BORRADO_PENDIENTE,
            1,
            ahora,
            ahora,
            ahora));
    when(operaciones.pendientes(any(), any())).thenReturn(List.of(external));
    servicio.recuperarPendientes();
    assertEquals(Estado.COMPLETADA, pendientes.get(external).estado());
  }

  @Test
  void workerCompensaCargaAbandonada() {
    pendientes.put(
        external,
        new OperacionArchivo(
            external,
            TipoRecurso.CUERPO_AGUA,
            10L,
            1L,
            Estado.CARGANDO,
            0,
            ahora.minusHours(1),
            ahora,
            ahora));
    when(operaciones.pendientes(any(), any())).thenReturn(List.of(external));
    servicio.recuperarPendientes();
    assertEquals(Estado.CANCELADA, pendientes.get(external).estado());
  }

  @Test
  void seleccionaImagenPrincipalSoloDelCuerpo() {
    servicio.seleccionarPrincipal(1L, 10L, 99L);
    verify(principales).seleccionar(10L, 99L);
    assertThrows(
        RecursoNoEncontradoException.class, () -> servicio.seleccionarPrincipal(1L, 11L, 99L));
  }

  @Test
  void videoNoPuedeSerPrincipal() {
    var a = ref(null);
    when(archivos.buscarPorId(99L))
        .thenReturn(
            Optional.of(
                new Archivo(
                    a.id(),
                    a.archivoExternoId(),
                    "rio.mp4",
                    "video/mp4",
                    100,
                    a.referenciaAlmacenamiento(),
                    ahora,
                    null,
                    10L,
                    true)));
    assertThrows(ReglaNegocioException.class, () -> servicio.seleccionarPrincipal(1L, 10L, 99L));
  }

  @Test
  void administradorConsultaEvidenciasSinModificarlas() {
    when(archivos.buscarPorMuestreos(Set.of(50L))).thenReturn(List.of(ref(50L)));
    assertEquals(1, servicio.listar(1L, TipoRecurso.MUESTREO, 50L).size());
    assertThrows(
        com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException.class,
        () -> subir(1L, TipoRecurso.MUESTREO, 50L));
  }
}
