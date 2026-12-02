package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.muestreos.domain.model.AnalisisTurbidez;
import com.agua.admin.muestreos.domain.valueobject.ClasificacionTurbidez;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AnalisisTurbidezTest {
  @ParameterizedTest
  @CsvSource({
    "0,MUY_CLARA",
    "0.9,MUY_CLARA",
    "4.9,CLARA",
    "9.9,LIGERAMENTE_TURBIA",
    "50.1,MUY_TURBIA",
    "0.999999,MUY_CLARA",
    "1,CLARA",
    "4.999999,CLARA",
    "5,LIGERAMENTE_TURBIA",
    "9.999999,LIGERAMENTE_TURBIA",
    "10,TURBIA",
    "49.999999,TURBIA",
    "50,TURBIA",
    "50.000001,MUY_TURBIA"
  })
  void clasificaFronteras(String ntu, String clase) {
    assertEquals(
        ClasificacionTurbidez.valueOf(clase),
        new AnalisisTurbidez(null, 1L, n(ntu)).clasificacion());
  }

  @Test
  void rechazaNegativos() {
    assertThrows(ReglaNegocioException.class, () -> new AnalisisTurbidez(null, 1L, n("-0.000001")));
  }

  @Test
  void rechazaNulos() {
    assertThrows(ReglaNegocioException.class, () -> new AnalisisTurbidez(null, 1L, null));
  }
}
