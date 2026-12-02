package com.agua.admin.usuarios.infrastructure.web.dto;

import com.agua.admin.usuarios.domain.valueobject.EstadoUsuario;
import jakarta.validation.constraints.NotNull;

public record EstadoUsuarioRequest(@NotNull EstadoUsuario estado) {}
