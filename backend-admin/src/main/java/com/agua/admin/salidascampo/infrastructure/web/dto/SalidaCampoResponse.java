package com.agua.admin.salidascampo.infrastructure.web.dto;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.valueobject.TipoCuerpoAgua;
import com.agua.admin.salidascampo.application.usecase.DetalleSalidaCampo;
import com.agua.admin.salidascampo.domain.valueobject.EstadoSalida;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.EstadoUsuario;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public record SalidaCampoResponse(
    Long id,
    String descripcion,
    LocalDate fechaInicio,
    LocalDate fechaFin,
    EstadoSalida estado,
    Persona administrador,
    List<Persona> tecnicos,
    List<CuerpoAsignado> cuerposAgua,
    long muestreosRegistrados,
    LocalDateTime creadoEn,
    LocalDateTime actualizadoEn) {
  public record Persona(Long id, String nombre, String apellido, EstadoUsuario estado) {
    static Persona de(Usuario u) {
      return new Persona(u.id(), u.nombre(), u.apellido(), u.estado());
    }
  }

  public record CuerpoAsignado(
      Long id,
      String nombre,
      String descripcion,
      TipoCuerpoAgua tipo,
      BigDecimal latitud,
      BigDecimal longitud,
      Long comunidadId) {
    static CuerpoAsignado de(CuerpoAgua c) {
      return new CuerpoAsignado(
          c.id(),
          c.nombre(),
          c.descripcion(),
          c.tipo(),
          c.coordenadas().latitud(),
          c.coordenadas().longitud(),
          c.comunidadId());
    }
  }

  public static SalidaCampoResponse de(DetalleSalidaCampo d) {
    var s = d.salida();
    return new SalidaCampoResponse(
        s.id(),
        s.descripcion(),
        s.periodo().inicio(),
        s.periodo().fin(),
        s.estado(),
        Persona.de(s.administrador()),
        s.tecnicos().stream()
            .sorted(Comparator.comparingLong(Usuario::id))
            .map(Persona::de)
            .toList(),
        d.cuerposAgua().stream().map(CuerpoAsignado::de).toList(),
        s.muestreosRegistrados(),
        s.creadoEn(),
        s.actualizadoEn());
  }
}
