package com.agua.admin.muestreos.infrastructure.web.dto;

import com.agua.admin.muestreos.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.format.annotation.DateTimeFormat;

public record ConsultaMuestreosRequest(
    @Positive Long departamentoId,
    @Positive Long municipioId,
    @Positive Long comunidadId,
    @Positive Long cuerpoAguaId,
    @Positive Long tecnicoId,
    @Positive Long salidaCampoId,
    EstadoMuestreo estado,
    ClasificacionTurbidez clasificacion,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
    @Min(0) Integer page,
    @Min(1) @Max(100) Integer size,
    String sort) {
  public ConsultaMuestreosRequest {
    page = page == null ? 0 : page;
    size = size == null ? 20 : size;
    sort = sort == null ? "fechaMuestreo,desc" : sort;
  }

  public FiltroMuestreos filtro() {
    return new FiltroMuestreos(
        departamentoId,
        municipioId,
        comunidadId,
        cuerpoAguaId,
        tecnicoId,
        salidaCampoId,
        estado,
        clasificacion,
        fechaDesde,
        fechaHasta);
  }

  public Paginacion pagina() {
    return new Paginacion(page, size);
  }

  public OrdenMuestreos orden() {
    String[] p = sort.split(",", -1);
    if (p.length != 2)
      throw new ReglaNegocioException("Orden debe tener formato campo,asc o campo,desc");
    var campo =
        switch (p[0]) {
          case "id" -> OrdenMuestreos.Campo.ID;
          case "fechaMuestreo" -> OrdenMuestreos.Campo.FECHA_MUESTREO;
          case "creadoEn" -> OrdenMuestreos.Campo.CREADO_EN;
          case "actualizadoEn" -> OrdenMuestreos.Campo.ACTUALIZADO_EN;
          case "estado" -> OrdenMuestreos.Campo.ESTADO;
          default -> throw new ReglaNegocioException("Campo de orden no permitido");
        };
    try {
      return new OrdenMuestreos(
          campo, OrdenMuestreos.Direccion.valueOf(p[1].toUpperCase(Locale.ROOT)));
    } catch (IllegalArgumentException e) {
      throw new ReglaNegocioException("Direccion invalida");
    }
  }
}
