package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agua.admin.localidades.application.service.*;
import com.agua.admin.localidades.domain.model.*;
import com.agua.admin.localidades.domain.port.*;
import com.agua.admin.shared.domain.exception.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GestionLocalidadesTest {
  @Test
  void creaDepartamentoNormalizadoYDetectaDuplicadoAntesDePersistir() {
    var repo = mock(DepartamentoRepository.class);
    var servicio = new GestionarDepartamentosService(repo);
    when(repo.guardar(any())).thenAnswer(i -> i.getArgument(0));
    assertEquals("Santa Cruz", servicio.registrar(" Santa  Cruz ").nombre());
    verify(repo).existeNombre("Santa Cruz", null);
    when(repo.existeNombre("Santa Cruz", null)).thenReturn(true);
    assertThrows(ConflictoRecursoException.class, () -> servicio.registrar("Santa Cruz"));
    verify(repo, times(1)).guardar(any());
  }

  @Test
  void municipioRequiereDepartamentoExistente() {
    var repo = mock(MunicipioRepository.class);
    var padres = mock(DepartamentoRepository.class);
    assertThrows(
        RecursoNoEncontradoException.class,
        () -> new GestionarMunicipiosService(repo, padres).registrar("Municipio", 9L));
    verify(repo, never()).guardar(any());
  }

  @Test
  void duplicadoMunicipalSeConsultaEnSuDepartamento() {
    var repo = mock(MunicipioRepository.class);
    var padres = mock(DepartamentoRepository.class);
    when(padres.buscarPorId(1L)).thenReturn(Optional.of(new Departamento(1L, "Uno")));
    when(padres.buscarPorId(2L)).thenReturn(Optional.of(new Departamento(2L, "Dos")));
    when(repo.existeNombre("Municipio", 1L, null)).thenReturn(true);
    when(repo.guardar(any())).thenAnswer(i -> i.getArgument(0));
    var s = new GestionarMunicipiosService(repo, padres);
    assertThrows(ConflictoRecursoException.class, () -> s.registrar("Municipio", 1L));
    assertEquals(2L, s.registrar("Municipio", 2L).departamentoId());
  }

  @Test
  void editarComunidadValidaMunicipioYExcluyePropioId() {
    var repo = mock(ComunidadRepository.class);
    var padres = mock(MunicipioRepository.class);
    when(repo.buscarPorId(7L)).thenReturn(Optional.of(new Comunidad(7L, "Nombre", 3L)));
    when(padres.buscarPorId(3L)).thenReturn(Optional.of(new Municipio(3L, "Municipio", 1L)));
    when(repo.guardar(any())).thenAnswer(i -> i.getArgument(0));
    assertEquals(
        "Nombre",
        new GestionarComunidadesService(repo, padres).editar(7L, " Nombre ", 3L).nombre());
    verify(repo).existeNombre("Nombre", 3L, 7L);
  }

  @Test
  void editarUnRecursoAusenteNoLoCrea() {
    var repo = mock(DepartamentoRepository.class);
    assertThrows(
        RecursoNoEncontradoException.class,
        () -> new GestionarDepartamentosService(repo).editar(7L, "Nuevo"));
    verify(repo, never()).guardar(any());
  }
}
