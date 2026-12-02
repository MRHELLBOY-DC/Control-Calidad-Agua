package com.agua.admin;

import static com.agua.admin.Fixtures.n;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.cuerposagua.application.usecase.ComandoCuerpoAgua;
import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.localidades.domain.model.*;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.shared.domain.valueobject.*;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NombresGeograficosTest {
  @Test
  void compactaEspaciosAsciiYUnicodeSinPerderAcentos() {
    assertEquals("Santa Cruz", NombreGeografico.normalizar("  Santa \t\n Cruz  "));
    assertEquals("La Paz", NombreGeografico.normalizar("\u00a0La\u2003\u202fPaz\u00a0"));
    assertEquals("Café", NombreGeografico.normalizar("Cafe\u0301"));
  }

  @Test
  void todosLosModelosTerritorialesNormalizan() {
    assertEquals("Santa Cruz", new Departamento(null, " Santa  Cruz ").nombre());
    assertEquals("Santa Cruz", new Municipio(null, " Santa  Cruz ", 1L).nombre());
    assertEquals("Santa Cruz", new Comunidad(null, " Santa  Cruz ", 1L).nombre());
  }

  @ParameterizedTest
  @ValueSource(strings = {"", " ", "\t\n", "\u00a0\u2003", "a\u0000b"})
  void rechazaNombresVaciosOConControl(String valor) {
    assertThrows(ReglaNegocioException.class, () -> NombreGeografico.normalizar(valor));
  }

  @Test
  void limitaLongitudDespuesDeCompactar() {
    assertEquals(150, NombreGeografico.normalizar(" " + "a".repeat(150) + " ").length());
    assertThrows(ReglaNegocioException.class, () -> NombreGeografico.normalizar("a".repeat(151)));
  }

  @Test
  void busquedaVaciaNoAplicaFiltro() {
    assertNull(NombreGeografico.filtro("\u00a0  "));
  }

  @Test
  void paginacionYFiltrosInvalidosSeRechazan() {
    assertThrows(ReglaNegocioException.class, () -> new Paginacion(-1, 20));
    assertThrows(ReglaNegocioException.class, () -> new Paginacion(0, 0));
    assertThrows(ReglaNegocioException.class, () -> new Paginacion(0, 101));
    assertThrows(
        ReglaNegocioException.class, () -> new FiltroCuerposAgua(-1L, null, null, null, null));
  }

  @Test
  void validaMultimediaYDuplicadosEnSolicitud() {
    assertThrows(
        ReglaNegocioException.class,
        () -> new ReferenciaMultimedia("id", "a.pdf", "application/pdf", 1, "files:a"));
    assertThrows(
        ReglaNegocioException.class,
        () -> new ReferenciaMultimedia("id", "a.png", "image/png", -1, "files:a"));
    var ref = new ReferenciaMultimedia("id", "a.png", "IMAGE/PNG", 1, "files:a");
    assertEquals("image/png", ref.tipoMime());
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new ComandoCuerpoAgua(
                "Rio", "Descripcion", TipoCuerpoAgua.RIO, n("0"), n("0"), 1L, List.of(ref, ref)));
  }

  @Test
  void auditaFechasCoherentesYConservaConstructorAnterior() {
    var fecha = LocalDateTime.of(2026, 11, 29, 0, 0);
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new CuerpoAgua(
                null,
                "Rio",
                "Descripcion",
                TipoCuerpoAgua.RIO,
                new Coordenadas(n("0"), n("0")),
                1L,
                fecha,
                fecha.minusSeconds(1)));
    assertNull(
        new CuerpoAgua(
                null, "Rio", "Descripcion", TipoCuerpoAgua.RIO, new Coordenadas(n("0"), n("0")), 1L)
            .creadoEn());
  }
}
