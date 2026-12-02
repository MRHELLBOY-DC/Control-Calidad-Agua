package com.agua.admin.muestreos.infrastructure.web.dto;

import jakarta.validation.constraints.*;

public record ObservarMuestreoRequest(@NotBlank @Size(max = 2000) String motivo) {}
