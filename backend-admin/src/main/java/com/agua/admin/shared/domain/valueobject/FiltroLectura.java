package com.agua.admin.shared.domain.valueobject;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import java.time.LocalDate;

public record FiltroLectura(
    Long departamentoId,
    Long municipioId,
    Long comunidadId,
    Long cuerpoAguaId,
    Long tecnicoId,
    LocalDate fechaInicio,
    LocalDate fechaFin,
    EstadoMuestreo estado,
    TipoCuerpoAgua tipo,
    String clasificacion,
    String nombre) {
  public FiltroLectura {
    for (var id : new Long[] {departamentoId, municipioId, comunidadId, cuerpoAguaId, tecnicoId})
      if (id != null) referencia(id);
    exigir(
        fechaInicio == null || fechaFin == null || !fechaFin.isBefore(fechaInicio),
        "Rango de fechas invalido");
    for (var f : new LocalDate[] {fechaInicio, fechaFin})
      if (f != null) exigir(f.getYear() >= 1000 && f.getYear() <= 9999, "Fecha fuera de rango");
    if (nombre != null) {
      nombre = nombre.strip();
      exigir(nombre.length() <= 180, "Nombre demasiado largo");
      if (nombre.isEmpty()) nombre = null;
    }
    exigir(
        clasificacion == null
            || java.util.Set.of(
                    "MUY_CLARA",
                    "CLARA",
                    "LIGERAMENTE_TURBIA",
                    "TURBIA",
                    "MUY_TURBIA",
                    "SIN_MUESTREOS")
                .contains(clasificacion),
        "Clasificacion invalida");
  }

  public static FiltroLectura vacio() {
    return new FiltroLectura(null, null, null, null, null, null, null, null, null, null, null);
  }

  public FiltroLectura comunidad(Long id) {
    return new FiltroLectura(
        departamentoId,
        municipioId,
        id,
        cuerpoAguaId,
        tecnicoId,
        fechaInicio,
        fechaFin,
        estado,
        tipo,
        clasificacion,
        nombre);
  }

  public FiltroLectura cuerpo(Long id) {
    return new FiltroLectura(
        departamentoId,
        municipioId,
        comunidadId,
        id,
        tecnicoId,
        fechaInicio,
        fechaFin,
        estado,
        tipo,
        clasificacion,
        nombre);
  }
}
