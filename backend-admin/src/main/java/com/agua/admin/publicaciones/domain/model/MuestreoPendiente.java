package com.agua.admin.publicaciones.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MuestreoPendiente(
    Long id,
    Long cuerpoAguaId,
    String cuerpoAgua,
    LocalDateTime fechaMuestreo,
    BigDecimal ntu,
    String clasificacion,
    BigDecimal caudal) {}
