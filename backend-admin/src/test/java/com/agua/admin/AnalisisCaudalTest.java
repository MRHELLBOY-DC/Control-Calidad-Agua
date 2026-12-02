package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.muestreos.domain.model.AnalisisCaudal;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AnalisisCaudalTest {
  @Test
  void calculaSinRedondeoNiDatosDerivadosDelCliente() {
    var a = new AnalisisCaudal(null, 1L, n("5"), n("1.5"), n("0.8"));
    assertEquals(0, n("7.5").compareTo(a.areaTransversal()));
    assertEquals(0, n("6").compareTo(a.caudal()));
  }

  @Test
  void aceptaAguaSinMovimiento() {
    assertEquals(0, new AnalisisCaudal(null, 1L, n("2"), n("3"), n("0")).caudal().signum());
  }

  @ParameterizedTest
  @CsvSource({"0,1,1", "-1,1,1", "1,0,1", "1,-1,1", "1,1,-0.000001"})
  void rechazaDimensionesInvalidas(String a, String p, String v) {
    assertThrows(ReglaNegocioException.class, () -> new AnalisisCaudal(null, 1L, n(a), n(p), n(v)));
  }

  @Test
  void rechazaPrecisionQueMySqlRedondearia() {
    assertThrows(
        ReglaNegocioException.class,
        () -> new AnalisisCaudal(null, 1L, n("0.0000001"), n("1"), n("1")));
  }

  @Test
  void conservaPrecisionDecimalExacta() {
    var a = new AnalisisCaudal(null, 1L, n("0.123456"), n("0.654321"), n("0.111111"));
    assertEquals(0, n("0.080779853376").compareTo(a.areaTransversal()));
    assertEquals(0, n("0.008975530288460736").compareTo(a.caudal()));
  }

  @Test
  void entradasCompletasObligatorias() {
    assertThrows(
        ReglaNegocioException.class, () -> new AnalisisCaudal(null, 1L, null, n("1"), n("1")));
    assertThrows(
        ReglaNegocioException.class, () -> new AnalisisCaudal(null, 1L, n("1"), null, n("1")));
    assertThrows(
        ReglaNegocioException.class, () -> new AnalisisCaudal(null, 1L, n("1"), n("1"), null));
  }
}
