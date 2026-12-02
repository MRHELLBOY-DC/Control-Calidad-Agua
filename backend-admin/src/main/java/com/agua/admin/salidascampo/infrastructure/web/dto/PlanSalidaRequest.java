package com.agua.admin.salidascampo.infrastructure.web.dto;

import com.agua.admin.salidascampo.domain.valueobject.PlanSalida;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record PlanSalidaRequest(
    @NotBlank @Size(max = 2000) String descripcion,
    @NotNull LocalDate fechaInicio,
    @NotNull LocalDate fechaFin,
    @NotEmpty @Size(max = 100) List<@NotNull @Positive Long> tecnicosIds,
    @NotEmpty @Size(max = 100) List<@NotNull @Positive Long> cuerposAguaIds) {
  public PlanSalida plan() {
    return new PlanSalida(descripcion, fechaInicio, fechaFin, tecnicosIds, cuerposAguaIds);
  }
}
