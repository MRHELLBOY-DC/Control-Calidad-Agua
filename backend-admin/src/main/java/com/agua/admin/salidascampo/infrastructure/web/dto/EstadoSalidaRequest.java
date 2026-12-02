package com.agua.admin.salidascampo.infrastructure.web.dto;

import com.agua.admin.salidascampo.domain.valueobject.EstadoSalida;
import jakarta.validation.constraints.NotNull;

public record EstadoSalidaRequest(@NotNull EstadoSalida estado) {}
