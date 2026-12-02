package com.agua.admin.salidascampo.infrastructure.web.dto;

import com.agua.admin.salidascampo.domain.valueobject.OrdenSalidas;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import java.util.Locale;

public final class OrdenSalidaRequest {
  private OrdenSalidaRequest() {}

  public static OrdenSalidas parse(String sort) {
    String[] partes = sort.split(",", -1);
    if (partes.length != 2)
      throw new ReglaNegocioException("sort debe tener formato campo,asc o campo,desc");
    var campo =
        switch (partes[0]) {
          case "id" -> OrdenSalidas.Campo.ID;
          case "fechaInicio" -> OrdenSalidas.Campo.FECHA_INICIO;
          case "fechaFin" -> OrdenSalidas.Campo.FECHA_FIN;
          case "creadoEn" -> OrdenSalidas.Campo.CREADO_EN;
          case "actualizadoEn" -> OrdenSalidas.Campo.ACTUALIZADO_EN;
          case "estado" -> OrdenSalidas.Campo.ESTADO;
          default -> throw new ReglaNegocioException("Campo de ordenamiento no permitido");
        };
    try {
      return new OrdenSalidas(
          campo, OrdenSalidas.Direccion.valueOf(partes[1].toUpperCase(Locale.ROOT)));
    } catch (IllegalArgumentException ex) {
      throw new ReglaNegocioException("Direccion de ordenamiento invalida");
    }
  }
}
