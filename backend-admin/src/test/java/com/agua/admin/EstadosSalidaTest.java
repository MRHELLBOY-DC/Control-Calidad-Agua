package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.salidascampo.domain.exception.*;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EstadosSalidaTest {
  @ParameterizedTest
  @CsvSource({
    "PROGRAMADA,PROGRAMADA,true", "PROGRAMADA,EN_PROGRESO,true", "PROGRAMADA,FINALIZADA,false",
        "PROGRAMADA,CANCELADA,true",
    "EN_PROGRESO,PROGRAMADA,false", "EN_PROGRESO,EN_PROGRESO,true", "EN_PROGRESO,FINALIZADA,true",
        "EN_PROGRESO,CANCELADA,true",
    "FINALIZADA,PROGRAMADA,false", "FINALIZADA,EN_PROGRESO,false", "FINALIZADA,FINALIZADA,true",
        "FINALIZADA,CANCELADA,false",
    "CANCELADA,PROGRAMADA,false", "CANCELADA,EN_PROGRESO,false", "CANCELADA,FINALIZADA,false",
        "CANCELADA,CANCELADA,true"
  })
  void matrizDeTransiciones(EstadoSalida origen, EstadoSalida destino, boolean permitida) {
    if (permitida) assertDoesNotThrow(() -> origen.exigirTransicion(destino));
    else
      assertThrows(TransicionSalidaInvalidaException.class, () -> origen.exigirTransicion(destino));
  }

  @Test
  void aliasInternoNoAgregaQuintoValor() {
    assertEquals(4, EstadoSalida.values().length);
    assertSame(EstadoSalida.EN_PROGRESO, EstadoSalida.EN_CURSO);
  }

  @Test
  void finalizadasYCanceladasNoAdmitenMuestreos() {
    var base = salida(0);
    for (var estado : List.of(EstadoSalida.FINALIZADA, EstadoSalida.CANCELADA)) {
      var cerrada =
          new SalidaCampo(
              base.id(),
              base.descripcion(),
              base.periodo(),
              estado,
              base.administrador(),
              base.tecnicos(),
              base.cuerposAguaIds(),
              0);
      assertThrows(
          ReglaNegocioException.class,
          () ->
              cerrada.validarMuestreo(
                  usuario(2, com.agua.admin.usuarios.domain.valueobject.Rol.TECNICO), 10L));
      assertThrows(SalidaBloqueadaException.class, cerrada::exigirEditable);
      assertDoesNotThrow(cerrada::exigirEliminable);
    }
  }

  @Test
  void estadoPuedeAvanzarConMuestreosSinCambiarProgramacion() {
    var base = salida(1);
    var siguiente =
        base.cambiarEstado(EstadoSalida.EN_PROGRESO, LocalDateTime.of(2026, 12, 1, 0, 0));
    var finalizada =
        siguiente.cambiarEstado(EstadoSalida.FINALIZADA, LocalDateTime.of(2026, 12, 2, 0, 0));
    assertEquals(base.descripcion(), finalizada.descripcion());
    assertEquals(base.tecnicos(), finalizada.tecnicos());
    assertEquals(base.cuerposAguaIds(), finalizada.cuerposAguaIds());
    assertThrows(SalidaBloqueadaException.class, finalizada::exigirEliminable);
    assertThrows(
        TransicionSalidaInvalidaException.class,
        () ->
            finalizada.cambiarEstado(EstadoSalida.PROGRAMADA, LocalDateTime.of(2026, 12, 3, 0, 0)));
  }
}
