package com.agua.admin.shared.infrastructure.web.dto;

import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import com.agua.admin.shared.domain.valueobject.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Contenedor de binding; cada caso de uso limita los filtros que realmente autoriza. */
public record ConsultaLecturaRequest(
    @Positive Long departamentoId,
    @Positive Long municipioId,
    @Positive Long comunidadId,
    @Positive Long cuerpoAguaId,
    @Positive Long tecnicoId,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
    EstadoMuestreo estado,
    TipoCuerpoAgua tipo,
    String clasificacion,
    String nombre,
    @Min(0) Integer page,
    @Min(1) @Max(100) Integer size,
    String sort) {
  public ConsultaLecturaRequest {
    page = page == null ? 0 : page;
    size = size == null ? 20 : size;
  }

  public FiltroLectura filtro() {
    return new FiltroLectura(
        departamentoId,
        municipioId,
        comunidadId,
        cuerpoAguaId,
        tecnicoId,
        fechaInicio,
        fechaFin,
        estado,
        tipo,
        clasificacion,
        nombre);
  }

  public FiltroLectura publico() {
    return new FiltroLectura(
        departamentoId,
        municipioId,
        comunidadId,
        cuerpoAguaId,
        null,
        fechaInicio,
        fechaFin,
        null,
        tipo,
        clasificacion,
        nombre);
  }

  public Paginacion pagina() {
    return new Paginacion(page, size);
  }
}
