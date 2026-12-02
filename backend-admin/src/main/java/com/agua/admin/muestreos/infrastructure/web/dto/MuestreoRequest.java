package com.agua.admin.muestreos.infrastructure.web.dto;

import com.agua.admin.cuerposagua.infrastructure.web.dto.ReferenciaMultimediaRequest;
import com.agua.admin.muestreos.application.usecase.ComandoMuestreo;
import com.agua.admin.muestreos.domain.valueobject.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MuestreoRequest(
    @NotNull @Positive Long salidaCampoId,
    @NotNull @Positive Long cuerpoAguaId,
    @NotNull LocalDateTime fechaMuestreo,
    @Size(max = 2000) String observaciones,
    @Valid Turbidez turbidez,
    @Valid Caudal caudal,
    @Size(max = 100) List<@NotNull @Valid ReferenciaMultimediaRequest> archivos) {
  public record Turbidez(@NotNull BigDecimal ntu) {
    MedicionTurbidez medicion() {
      return new MedicionTurbidez(ntu);
    }
  }

  public record Caudal(
      @NotNull BigDecimal ancho,
      @NotNull BigDecimal profundidadMedia,
      @NotNull BigDecimal velocidadMedia) {
    MedicionCaudal medicion() {
      return new MedicionCaudal(ancho, profundidadMedia, velocidadMedia);
    }
  }

  public ComandoMuestreo comando() {
    return new ComandoMuestreo(
        salidaCampoId,
        cuerpoAguaId,
        fechaMuestreo,
        observaciones,
        turbidez == null ? null : turbidez.medicion(),
        caudal == null ? null : caudal.medicion(),
        archivos == null
            ? null
            : archivos.stream().map(ReferenciaMultimediaRequest::aDominio).toList());
  }
}
