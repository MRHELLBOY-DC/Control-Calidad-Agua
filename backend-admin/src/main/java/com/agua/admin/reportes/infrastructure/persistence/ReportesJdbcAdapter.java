package com.agua.admin.reportes.infrastructure.persistence;

import com.agua.admin.reportes.domain.model.LecturasReportes.*;
import com.agua.admin.reportes.domain.port.ReportesRepository;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import com.agua.admin.shared.infrastructure.persistence.LecturasSql;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class ReportesJdbcAdapter implements ReportesRepository {
  private final NamedParameterJdbcTemplate jdbc;
  private final LecturasSql lecturas;

  public ReportesJdbcAdapter(NamedParameterJdbcTemplate jdbc, LecturasSql lecturas) {
    this.jdbc = jdbc;
    this.lecturas = lecturas;
  }

  private static final List<String> CLASES =
      List.of("MUY_CLARA", "CLARA", "LIGERAMENTE_TURBIA", "TURBIA", "MUY_TURBIA");

  private String ctes(FiltroLectura f, Map<String, Object> p) {
    String where = LecturasSql.geografia(f, p, "c.id", "co.id", "mu.id", "d.id");
    if (f.nombre() != null) {
      where += " AND c.nombre LIKE :nombre ESCAPE '!'";
      p.put("nombre", LecturasSql.patron(f.nombre()));
    }
    if (f.tipo() != null) {
      where += " AND c.tipo=:tipo";
      p.put("tipo", f.tipo().name());
    }
    String mw = LecturasSql.fechas(f, p, "m.fecha_hora");
    String sw = "";
    if (f.tecnicoId() != null) {
      p.put("tecnico", f.tecnicoId());
      mw += " AND m.tecnico_id=:tecnico";
      sw +=
          " AND EXISTS(SELECT 1 FROM salida_tecnicos st WHERE st.salida_id=s.id AND"
              + " st.tecnico_id=:tecnico)";
    }
    if (f.estado() != null) {
      p.put("estado", f.estado().name());
      mw += " AND m.estado=:estado";
    }
    if (f.clasificacion() != null) {
      p.put("clase", f.clasificacion());
      mw += " AND t.clasificacion=:clase";
    }
    if (f.fechaInicio() != null) {
      p.put("sDesde", f.fechaInicio());
      sw += " AND s.fecha_fin>=:sDesde";
    }
    if (f.fechaFin() != null) {
      p.put("sHasta", f.fechaFin());
      sw += " AND s.fecha_inicio<=:sHasta";
    }
    return "WITH b AS (SELECT c.id,c.nombre,c.comunidad_id,co.nombre comunidad,mu.id"
        + " municipio_id,mu.nombre municipio,d.id departamento_id,d.nombre departamento FROM"
        + " cuerpos_agua c JOIN comunidades co ON co.id=c.comunidad_id JOIN municipios mu ON"
        + " mu.id=co.municipio_id JOIN departamentos d ON d.id=mu.departamento_id WHERE 1=1"
        + where
        + "), m AS (SELECT"
        + " m.*,t.ntu,t.clasificacion,q.ancho_m,q.profundidad_media_m,q.velocidad_media_ms,q.area_transversal,q.caudal_m3s,(p.estado='PUBLICADA'"
        + " AND m.estado='PUBLICADO') vigente FROM muestreos m JOIN b ON b.id=m.cuerpo_agua_id LEFT"
        + " JOIN analisis_turbidez t ON t.muestreo_id=m.id LEFT JOIN analisis_caudal q ON"
        + " q.muestreo_id=m.id LEFT JOIN publicaciones p ON p.muestreo_id=m.id WHERE 1=1"
        + mw
        + "), sc AS (SELECT DISTINCT s.id salida_id,b.comunidad_id,b.id cuerpo_id FROM"
        + " salidas_campo s JOIN salida_cuerpos_agua x ON x.salida_id=s.id JOIN b ON"
        + " b.id=x.cuerpo_agua_id WHERE 1=1"
        + sw
        + ") ";
  }

  private String agregado(String key) {
    StringBuilder s =
        new StringBuilder(
            "SELECT "
                + key
                + " grupo,COUNT(*) muestras,SUM(ntu IS NOT NULL AND caudal_m3s IS NOT NULL)"
                + " completos,SUM(estado='APROBADO') aprobados,SUM(COALESCE(vigente,0))"
                + " publicados,SUM(estado='PENDIENTE_REVISION') pendientes,SUM(estado='OBSERVADO')"
                + " observados,SUM(estado='BORRADOR') borradores,COUNT(ntu)"
                + " n_turbidez,COUNT(caudal_m3s) n_caudal,AVG(ntu)"
                + " promedio_turbidez,AVG(caudal_m3s) promedio_caudal,MAX(fecha_hora) ultimo");
    for (int i = 0; i < CLASES.size(); i++)
      s.append(",SUM(clasificacion='").append(CLASES.get(i)).append("') clase").append(i);
    return s + " FROM m GROUP BY " + key;
  }

  private String columnasIndicadores() {
    var s =
        new StringBuilder(
            "COALESCE(bc.cantidad,0) cuerpos,COALESCE(scantidad.cantidad,0)"
                + " salidas,COALESCE(a.muestras,0) muestras,COALESCE(a.completos,0)"
                + " completos,COALESCE(a.aprobados,0) aprobados,COALESCE(a.publicados,0)"
                + " publicados,COALESCE(a.pendientes,0) pendientes,COALESCE(a.observados,0)"
                + " observados,COALESCE(a.borradores,0) borradores,COALESCE(a.n_turbidez,0)"
                + " n_turbidez,COALESCE(a.n_caudal,0)"
                + " n_caudal,a.promedio_turbidez,a.promedio_caudal,a.ultimo");
    for (int i = 0; i < CLASES.size(); i++)
      s.append(",COALESCE(a.clase").append(i).append(",0) clase").append(i);
    return s.toString();
  }

  private Indicadores indicadores(ResultSet rs) throws SQLException {
    var dist = new LinkedHashMap<String, Long>();
    for (int i = 0; i < CLASES.size(); i++) dist.put(CLASES.get(i), rs.getLong("clase" + i));
    return new Indicadores(
        rs.getLong("cuerpos"),
        rs.getLong("salidas"),
        rs.getLong("muestras"),
        rs.getLong("completos"),
        rs.getLong("aprobados"),
        rs.getLong("publicados"),
        rs.getLong("pendientes"),
        rs.getLong("observados"),
        rs.getLong("borradores"),
        rs.getLong("n_turbidez"),
        rs.getLong("n_caudal"),
        rs.getBigDecimal("promedio_turbidez"),
        rs.getBigDecimal("promedio_caudal"),
        rs.getObject("ultimo", LocalDateTime.class),
        dist);
  }

  private Territorial territorial(ResultSet rs, int n) throws SQLException {
    return new Territorial(
        rs.getLong("id"),
        rs.getLong("departamento_id"),
        rs.getString("departamento"),
        rs.getLong("municipio_id"),
        rs.getString("municipio"),
        rs.getLong("comunidad_id"),
        rs.getString("comunidad"),
        rs.getObject("cuerpo_id", Long.class),
        rs.getString("cuerpo"),
        indicadores(rs));
  }

  public Pagina<Territorial> territorios(boolean porCuerpo, FiltroLectura f, Paginacion p) {
    var args = new HashMap<String, Object>();
    String cte = ctes(f, args);
    String sql;
    if (porCuerpo) {
      sql =
          cte
              + ", a AS ("
              + agregado("cuerpo_agua_id")
              + "),bc AS (SELECT id grupo,1 cantidad FROM b),scantidad AS (SELECT cuerpo_id"
              + " grupo,COUNT(DISTINCT salida_id) cantidad FROM sc GROUP BY cuerpo_id) SELECT"
              + " b.id,b.departamento_id,b.departamento,b.municipio_id,b.municipio,b.comunidad_id,b.comunidad,b.id"
              + " cuerpo_id,b.nombre cuerpo,"
              + columnasIndicadores()
              + " FROM b LEFT JOIN a ON a.grupo=b.id LEFT JOIN bc ON bc.grupo=b.id LEFT JOIN"
              + " scantidad ON scantidad.grupo=b.id";
    } else {
      String root = LecturasSql.geografia(f, args, "cuerpo.id", "co.id", "mu.id", "d.id");
      if (f.cuerpoAguaId() != null)
        root =
            root.replace(
                " AND cuerpo.id=:cuerpo",
                " AND EXISTS(SELECT 1 FROM b WHERE b.comunidad_id=co.id)");
      sql =
          cte
              + ", a AS (SELECT z.* FROM ("
              + agregado("b.comunidad_id")
                  .replace(
                      " FROM m GROUP BY b.comunidad_id",
                      " FROM m JOIN b ON b.id=m.cuerpo_agua_id GROUP BY b.comunidad_id")
              + ") z),bc AS (SELECT comunidad_id grupo,COUNT(*) cantidad FROM b GROUP BY"
              + " comunidad_id),scantidad AS (SELECT comunidad_id grupo,COUNT(DISTINCT salida_id)"
              + " cantidad FROM sc GROUP BY comunidad_id) SELECT co.id,d.id"
              + " departamento_id,d.nombre departamento,mu.id municipio_id,mu.nombre"
              + " municipio,co.id comunidad_id,co.nombre comunidad,NULL cuerpo_id,NULL cuerpo,"
              + columnasIndicadores()
              + " FROM comunidades co JOIN municipios mu ON mu.id=co.municipio_id JOIN"
              + " departamentos d ON d.id=mu.departamento_id LEFT JOIN a ON a.grupo=co.id LEFT JOIN"
              + " bc ON bc.grupo=co.id LEFT JOIN scantidad ON scantidad.grupo=co.id WHERE 1=1"
              + root;
    }
    return lecturas.pagina(sql, args, "comunidad_id,id", p, this::territorial);
  }

  public Optional<Territorial> comunidad(Long id, FiltroLectura f) {
    return territorios(false, f.comunidad(id), new Paginacion(0, 1)).contenido().stream()
        .findFirst();
  }

  public Pagina<Medicion> mediciones(boolean caudal, FiltroLectura f, Paginacion p) {
    var args = new HashMap<String, Object>();
    String sql =
        ctes(f, args)
            + "SELECT m.*,b.nombre cuerpo,b.comunidad,b.comunidad_id,u.nombre"
            + " tecnico_nombre,u.apellido tecnico_apellido FROM m JOIN b ON b.id=m.cuerpo_agua_id"
            + " JOIN usuarios u ON u.id=m.tecnico_id WHERE "
            + (caudal ? "m.caudal_m3s" : "m.ntu")
            + " IS NOT NULL";
    return lecturas.pagina(
        sql,
        args,
        "m.fecha_hora DESC,m.id DESC",
        p,
        (rs, n) ->
            new Medicion(
                rs.getLong("id"),
                rs.getLong("cuerpo_agua_id"),
                rs.getString("cuerpo"),
                rs.getLong("comunidad_id"),
                rs.getString("comunidad"),
                rs.getLong("tecnico_id"),
                rs.getString("tecnico_nombre") + " " + rs.getString("tecnico_apellido"),
                rs.getObject("fecha_hora", LocalDateTime.class),
                rs.getString("estado"),
                rs.getBigDecimal("ntu"),
                rs.getString("clasificacion"),
                rs.getBigDecimal("ancho_m"),
                rs.getBigDecimal("profundidad_media_m"),
                rs.getBigDecimal("velocidad_media_ms"),
                rs.getBigDecimal("area_transversal"),
                rs.getBigDecimal("caudal_m3s"),
                rs.getBoolean("vigente")));
  }

  public Pagina<Salida> salidas(FiltroLectura f, Paginacion p) {
    var args = new HashMap<String, Object>();
    String sql =
        ctes(f, args)
            + ", sg AS (SELECT salida_id,COUNT(*) muestras,SUM(estado='APROBADO')"
            + " aprobados,SUM(COALESCE(vigente,0)) publicados FROM m GROUP BY salida_id),sx AS"
            + " (SELECT DISTINCT salida_id FROM sc) SELECT"
            + " s.id,s.descripcion,s.fecha_inicio,s.fecha_fin,s.estado,(SELECT COUNT(*) FROM"
            + " salida_tecnicos t WHERE t.salida_id=s.id) tecnicos,(SELECT COUNT(*) FROM"
            + " salida_cuerpos_agua c WHERE c.salida_id=s.id) cuerpos,COALESCE(sg.muestras,0)"
            + " muestras,COALESCE(sg.aprobados,0) aprobados,COALESCE(sg.publicados,0) publicados"
            + " FROM salidas_campo s JOIN sx ON sx.salida_id=s.id LEFT JOIN sg ON"
            + " sg.salida_id=s.id";
    return lecturas.pagina(
        sql,
        args,
        "s.fecha_inicio DESC,s.id DESC",
        p,
        (rs, n) ->
            new Salida(
                rs.getLong("id"),
                rs.getString("descripcion"),
                rs.getObject("fecha_inicio", LocalDate.class),
                rs.getObject("fecha_fin", LocalDate.class),
                rs.getString("estado"),
                rs.getLong("tecnicos"),
                rs.getLong("cuerpos"),
                rs.getLong("muestras"),
                rs.getLong("aprobados"),
                rs.getLong("publicados")));
  }

  public Pagina<Tecnico> tecnicos(FiltroLectura f, Paginacion p) {
    var args = new HashMap<String, Object>();
    String sql =
        ctes(f, args)
            + ", ma AS (SELECT tecnico_id,COUNT(*) muestras,SUM(estado='BORRADOR')"
            + " borradores,SUM(estado='PENDIENTE_REVISION') pendientes,SUM(estado='OBSERVADO')"
            + " observados,SUM(estado='APROBADO') aprobados,SUM(COALESCE(vigente,0)) publicados"
            + " FROM m GROUP BY tecnico_id),sa AS (SELECT st.tecnico_id,COUNT(DISTINCT"
            + " sc.salida_id) cantidad FROM sc JOIN salida_tecnicos st ON st.salida_id=sc.salida_id"
            + " GROUP BY st.tecnico_id) SELECT"
            + " u.id,u.nombre,u.apellido,u.estado,COALESCE(sa.cantidad,0)"
            + " salidas,COALESCE(ma.muestras,0) muestras,COALESCE(ma.borradores,0)"
            + " borradores,COALESCE(ma.pendientes,0) pendientes,COALESCE(ma.observados,0)"
            + " observados,COALESCE(ma.aprobados,0) aprobados,COALESCE(ma.publicados,0) publicados"
            + " FROM usuarios u LEFT JOIN ma ON ma.tecnico_id=u.id LEFT JOIN sa ON"
            + " sa.tecnico_id=u.id WHERE u.rol='TECNICO'";
    if (f.tecnicoId() != null) sql += " AND u.id=:tecnico";
    return lecturas.pagina(
        sql,
        args,
        "u.id",
        p,
        (rs, n) ->
            new Tecnico(
                rs.getLong("id"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("estado"),
                rs.getLong("salidas"),
                rs.getLong("muestras"),
                rs.getLong("borradores"),
                rs.getLong("pendientes"),
                rs.getLong("observados"),
                rs.getLong("aprobados"),
                rs.getLong("publicados")));
  }
}
