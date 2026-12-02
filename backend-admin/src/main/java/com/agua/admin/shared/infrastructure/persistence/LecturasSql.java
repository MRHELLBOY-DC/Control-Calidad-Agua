package com.agua.admin.shared.infrastructure.persistence;

import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.util.*;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class LecturasSql {
  private final NamedParameterJdbcTemplate jdbc;

  public LecturasSql(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public <T> Pagina<T> pagina(
      String base, Map<String, Object> params, String orden, Paginacion p, RowMapper<T> mapper) {
    var args = new HashMap<>(params);
    Long total =
        jdbc.queryForObject("SELECT COUNT(*) FROM (" + base + ") conteo", args, Long.class);
    args.put("limite", p.tamano());
    args.put("offset", (long) p.pagina() * p.tamano());
    return new Pagina<>(
        jdbc.query(base + " ORDER BY " + orden + " LIMIT :limite OFFSET :offset", args, mapper),
        p.pagina(),
        p.tamano(),
        total == null ? 0 : total);
  }

  public static String geografia(
      FiltroLectura f,
      Map<String, Object> p,
      String cuerpo,
      String comunidad,
      String municipio,
      String departamento) {
    var s = new StringBuilder();
    if (f.departamentoId() != null) {
      s.append(" AND " + departamento + "=:departamento");
      p.put("departamento", f.departamentoId());
    }
    if (f.municipioId() != null) {
      s.append(" AND " + municipio + "=:municipio");
      p.put("municipio", f.municipioId());
    }
    if (f.comunidadId() != null) {
      s.append(" AND " + comunidad + "=:comunidad");
      p.put("comunidad", f.comunidadId());
    }
    if (f.cuerpoAguaId() != null) {
      s.append(" AND " + cuerpo + "=:cuerpo");
      p.put("cuerpo", f.cuerpoAguaId());
    }
    return s.toString();
  }

  public static String fechas(FiltroLectura f, Map<String, Object> p, String campo) {
    var s = new StringBuilder();
    if (f.fechaInicio() != null) {
      s.append(" AND " + campo + ">=:desde");
      p.put("desde", f.fechaInicio().atStartOfDay());
    }
    if (f.fechaFin() != null) {
      s.append(" AND " + campo + "<=:hasta");
      p.put("hasta", f.fechaFin().atTime(23, 59, 59, 999999000));
    }
    return s.toString();
  }

  public static String patron(String nombre) {
    return "%" + nombre.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
  }
}
