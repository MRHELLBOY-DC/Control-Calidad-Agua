package com.agua.admin;

import static com.agua.admin.Fixtures.n;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.cuerposagua.application.service.GestionarCuerposAguaService;
import com.agua.admin.cuerposagua.application.usecase.*;
import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.localidades.domain.model.Comunidad;
import com.agua.admin.localidades.domain.port.ComunidadRepository;
import com.agua.admin.shared.domain.exception.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;

class GestionCuerposAguaTest {
  CuerpoAguaRepository cuerpos;
  ComunidadRepository comunidades;
  ArchivoRepository archivos;
  GestionarCuerposAguaService servicio;
  CuerpoAgua existente;
  Archivo ref;
  final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

  @BeforeEach
  void preparar() {
    cuerpos = mock(CuerpoAguaRepository.class);
    comunidades = mock(ComunidadRepository.class);
    archivos = mock(ArchivoRepository.class);
    var fecha = LocalDateTime.of(2026, 11, 29, 12, 0);
    existente =
        new CuerpoAgua(
            5L,
            "Rio",
            "Descripcion",
            TipoCuerpoAgua.RIO,
            new Coordenadas(n("0"), n("0")),
            3L,
            fecha,
            fecha);
    ref = new Archivo(8L, "externo", "rio.png", "image/png", 5, "files:externo", fecha, null, 5L);
    when(comunidades.buscarPorId(3L)).thenReturn(Optional.of(new Comunidad(3L, "Comunidad", 2L)));
    when(cuerpos.bloquearPorId(5L)).thenReturn(Optional.of(existente));
    when(cuerpos.guardar(any()))
        .thenAnswer(
            i -> {
              CuerpoAgua c = i.getArgument(0);
              return new CuerpoAgua(
                  c.id() == null ? 5L : c.id(),
                  c.nombre(),
                  c.descripcion(),
                  c.tipo(),
                  c.coordenadas(),
                  c.comunidadId(),
                  c.creadoEn(),
                  c.actualizadoEn());
            });
    when(archivos.buscarPorCuerpos(Set.of(5L))).thenReturn(List.of(ref));
    servicio = new GestionarCuerposAguaService(cuerpos, comunidades, archivos, clock);
  }

  ComandoCuerpoAgua comando(List<ReferenciaMultimedia> refs) {
    return new ComandoCuerpoAgua(
        "Rio editado", "Descripcion", TipoCuerpoAgua.RIO, n("1"), n("2"), 3L, refs);
  }

  @Test
  void omitirArchivosConservaReferenciasYFechaCreacion() {
    var actualizado = servicio.editar(5L, comando(null));
    assertEquals(existente.creadoEn(), actualizado.cuerpo().creadoEn());
    assertTrue(actualizado.cuerpo().actualizadoEn().isAfter(existente.actualizadoEn()));
    assertEquals(List.of(ref), actualizado.archivos());
    verify(archivos, never()).guardar(any());
    verify(archivos, never()).eliminarReferenciaDeCuerpo(any(), any());
  }

  @Test
  void listaVaciaDesvinculaSoloReferenciasDelCuerpo() {
    servicio.editar(5L, comando(List.of()));
    verify(archivos).eliminarReferenciaDeCuerpo(8L, 5L);
    verify(archivos, never()).guardar(any());
  }

  @Test
  void noApropiarseDeArchivoDeOtroCuerpoOMuestreo() {
    when(archivos.buscarPorIdentificadorExterno("ocupado"))
        .thenReturn(
            Optional.of(
                new Archivo(
                    10L,
                    "ocupado",
                    "a.png",
                    "image/png",
                    1,
                    "files:ocupado",
                    LocalDateTime.of(2026, 11, 29, 0, 0),
                    11L,
                    null)));
    assertThrows(
        ConflictoRecursoException.class,
        () ->
            servicio.editar(
                5L,
                comando(
                    List.of(
                        new ReferenciaMultimedia(
                            "ocupado", "a.png", "image/png", 1, "files:ocupado")))));
    verify(archivos, never()).guardar(any());
    verify(archivos, never()).eliminarReferenciaDeCuerpo(any(), any());
  }

  @Test
  void comunidadAusenteImpideGuardar() {
    when(comunidades.buscarPorId(3L)).thenReturn(Optional.empty());
    assertThrows(RecursoNoEncontradoException.class, () -> servicio.registrar(comando(null)));
    verify(cuerpos, never()).guardar(any());
  }
}
