package com.agua.admin.muestreos.domain.model;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import java.time.LocalDateTime;

public record RevisionMuestreo(
    Long id,
    Long muestreoId,
    Long responsableId,
    EstadoMuestreo estadoAnterior,
    EstadoMuestreo estadoNuevo,
    String motivo,
    LocalDateTime fecha) {
  public RevisionMuestreo {
    identidad(id);
    referencia(muestreoId);
    referencia(responsableId);
    requerido(fecha);
    requerido(estadoAnterior).exigirTransicion(estadoNuevo);
    exigir(estadoNuevo != EstadoMuestreo.PUBLICADO, "Publicacion reservada para otra etapa");
    if (estadoNuevo == EstadoMuestreo.OBSERVADO) motivo = texto(motivo, 2000, "Motivo");
    exigir(motivo == null || motivo.length() <= 2000, "Motivo demasiado extenso");
  }
}
