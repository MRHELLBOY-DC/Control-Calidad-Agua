package com.agua.admin.archivos.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ArchivoRemoto(
    UUID id,
    String nombreOriginal,
    String tipoMime,
    long tamano,
    Long responsableId,
    Instant fechaCreacion) {}
