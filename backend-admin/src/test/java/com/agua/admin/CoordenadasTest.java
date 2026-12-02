package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.cuerposagua.domain.valueobject.Coordenadas;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CoordenadasTest {
  @ParameterizedTest
  @CsvSource({"-90,-180", "90,180", "0,0", "-17.7833000,-63.1821000"})
  void aceptaLimitesInclusivos(String lat, String lon) {
    assertDoesNotThrow(() -> new Coordenadas(n(lat), n(lon)));
  }

  @ParameterizedTest
  @CsvSource({"-90.0000001,0", "90.0000001,0", "0,-180.0000001", "0,180.0000001"})
  void rechazaFueraDeRango(String lat, String lon) {
    assertThrows(ReglaNegocioException.class, () -> new Coordenadas(n(lat), n(lon)));
  }
}
