package com.agua.admin.portalpublico.infrastructure.web.dto;

import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import com.agua.admin.shared.domain.valueobject.*;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public record ConsultaPublicaRequest(
    @Positive Long departamentoId,
    @Positive Long municipioId,
    @Positive Long comunidadId,
    @Positive Long cuerpoAguaId,
    TipoCuerpoAgua tipo,
    String clasificacion,
    String nombre,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
    @Min(0) Integer page,
    @Min(1) @Max(100) Integer size,
    String sort) {
  public ConsultaPublicaRequest {
    page = page == null ? 0 : page;
    size = size == null ? 20 : size;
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
