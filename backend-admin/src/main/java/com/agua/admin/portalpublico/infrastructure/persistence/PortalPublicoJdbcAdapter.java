package com.agua.admin.portalpublico.infrastructure.persistence;

import com.agua.admin.portalpublico.domain.model.LecturasPublicas.*;
import com.agua.admin.portalpublico.domain.port.PortalPublicoRepository;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import com.agua.admin.shared.infrastructure.persistence.LecturasSql;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class PortalPublicoJdbcAdapter implements PortalPublicoRepository {
  public static final String RANKING =
      "WITH ranking AS (SELECT"
          + " v.cuerpo_agua_id,v.fecha_muestreo,v.muestreo_id,v.publicacion_id,v.clasificacion,ROW_NUMBER()"
          + " OVER(PARTITION BY cuerpo_agua_id ORDER BY fecha_muestreo DESC,muestreo_id DESC) rn"
          + " FROM analisis_publicados_vigentes v) ";
  private static final String CUERPOS =
      "SELECT c.id,c.nombre,c.tipo,c.descripcion,c.latitud,c.longitud,co.id comunidad_id,co.nombre"
          + " comunidad,mu.id municipio_id,mu.nombre municipio,d.id departamento_id,d.nombre"
          + " departamento,COALESCE(r.clasificacion,'SIN_MUESTREOS')"
          + " estado_publico,r.fecha_muestreo fecha_ultimo,r.publicacion_id ultimo_id,a.id"
          + " imagen_id,a.nombre_original imagen_nombre,a.tipo_mime imagen_mime,a.tamano"
          + " imagen_tamano FROM cuerpos_agua c JOIN comunidades co ON co.id=c.comunidad_id JOIN"
          + " municipios mu ON mu.id=co.municipio_id JOIN departamentos d ON"
          + " d.id=mu.departamento_id LEFT JOIN ranking r ON r.cuerpo_agua_id=c.id AND r.rn=1 LEFT"
          + " JOIN imagenes_principales_cuerpo ip ON ip.cuerpo_id=c.id LEFT JOIN archivos a ON"
          + " a.id=ip.archivo_id AND a.publico=b'1' AND a.gestionado=b'1' WHERE 1=1";
  private final NamedParameterJdbcTemplate jdbc;
  private final LecturasSql lecturas;

  public PortalPublicoJdbcAdapter(NamedParameterJdbcTemplate jdbc, LecturasSql lecturas) {
    this.jdbc = jdbc;
    this.lecturas = lecturas;
  }

  private String filtrosCuerpo(FiltroLectura f, Map<String, Object> p) {
    String s = LecturasSql.geografia(f, p, "c.id", "co.id", "mu.id", "d.id");
    if (f.nombre() != null) {
      s += " AND c.nombre LIKE :nombre ESCAPE '!'";
      p.put("nombre", LecturasSql.patron(f.nombre()));
    }
    if (f.tipo() != null) {
      s += " AND c.tipo=:tipo";
      p.put("tipo", f.tipo().name());
    }
    if (f.clasificacion() != null) {
      s += " AND COALESCE(r.clasificacion,'SIN_MUESTREOS')=:clase";
      p.put("clase", f.clasificacion());
    }
    return s;
  }

  private Cuerpo mapCuerpo(ResultSet rs, int n) throws SQLException {
    Long image = rs.getObject("imagen_id", Long.class);
    var a =
        image == null
            ? null
            : new ArchivoVisible(
                image,
                rs.getString("imagen_nombre"),
                rs.getString("imagen_mime"),
                rs.getLong("imagen_tamano"));
    return new Cuerpo(
        rs.getLong("id"),
        rs.getString("nombre"),
        rs.getString("tipo"),
        rs.getString("descripcion"),
        new Localidad(rs.getLong("departamento_id"), rs.getString("departamento"), null),
        new Localidad(
            rs.getLong("municipio_id"), rs.getString("municipio"), rs.getLong("departamento_id")),
        new Localidad(
            rs.getLong("comunidad_id"), rs.getString("comunidad"), rs.getLong("municipio_id")),
        rs.getBigDecimal("latitud"),
        rs.getBigDecimal("longitud"),
        a,
        rs.getString("estado_publico"),
        rs.getObject("fecha_ultimo", LocalDateTime.class),
        rs.getObject("ultimo_id", Long.class));
  }

  private PublicacionVisible mapPublicacion(ResultSet rs, int n) throws SQLException {
    return new PublicacionVisible(
        rs.getLong("publicacion_id"),
        rs.getLong("muestreo_id"),
        rs.getLong("cuerpo_agua_id"),
        rs.getString("titulo"),
        rs.getString("articulo"),
        rs.getObject("publicado_en", LocalDateTime.class),
        rs.getObject("actualizado_en", LocalDateTime.class),
        rs.getObject("fecha_muestreo", LocalDateTime.class),
        rs.getBigDecimal("ntu"),
        rs.getString("clasificacion"),
        rs.getBigDecimal("ancho_m"),
        rs.getBigDecimal("profundidad_media_m"),
        rs.getBigDecimal("velocidad_media_ms"),
        rs.getBigDecimal("area_transversal"),
        rs.getBigDecimal("caudal_m3s"));
  }

  public Pagina<Cuerpo> cuerpos(FiltroLectura f, Paginacion p, OrdenLectura o) {
    var args = new HashMap<String, Object>();
    String campo =
        switch (o.campo()) {
          case "id" -> "c.id";
          case "tipo" -> "c.tipo";
          case "fechaUltimoMuestreo" -> "r.fecha_muestreo";
          default -> "c.nombre";
        };
    return lecturas.pagina(
        RANKING + CUERPOS + filtrosCuerpo(f, args),
        args,
        campo + (o.ascendente() ? " ASC" : " DESC") + ",c.id " + (o.ascendente() ? "ASC" : "DESC"),
        p,
        this::mapCuerpo);
  }

  public Optional<Cuerpo> cuerpo(Long id) {
    return jdbc
        .query(RANKING + CUERPOS + " AND c.id=:id", Map.of("id", id), this::mapCuerpo)
        .stream()
        .findFirst();
  }

  private String filtroPublicaciones(FiltroLectura f, Map<String, Object> p) {
    String s =
        LecturasSql.geografia(f, p, "c.id", "co.id", "mu.id", "d.id")
            + LecturasSql.fechas(f, p, "v.fecha_muestreo");
    if (f.clasificacion() != null) {
      s += " AND v.clasificacion=:clase";
      p.put("clase", f.clasificacion());
    }
    if (f.nombre() != null) {
      s += " AND c.nombre LIKE :nombre ESCAPE '!'";
      p.put("nombre", LecturasSql.patron(f.nombre()));
    }
    if (f.tipo() != null) {
      s += " AND c.tipo=:tipo";
      p.put("tipo", f.tipo().name());
    }
    return s;
  }

  private static final String PUBLICACIONES =
      "SELECT v.* FROM analisis_publicados_vigentes v JOIN cuerpos_agua c ON c.id=v.cuerpo_agua_id"
          + " JOIN comunidades co ON co.id=c.comunidad_id JOIN municipios mu ON"
          + " mu.id=co.municipio_id JOIN departamentos d ON d.id=mu.departamento_id WHERE 1=1";

  public Pagina<PublicacionVisible> publicaciones(FiltroLectura f, Paginacion p, OrdenLectura o) {
    var args = new HashMap<String, Object>();
    String campo =
        switch (o.campo()) {
          case "id" -> "v.publicacion_id";
          case "publicadoEn" -> "v.publicado_en";
          default -> "v.fecha_muestreo";
        };
    return lecturas.pagina(
        PUBLICACIONES + filtroPublicaciones(f, args),
        args,
        campo
            + (o.ascendente() ? " ASC" : " DESC")
            + ",v.muestreo_id "
            + (o.ascendente() ? "ASC" : "DESC"),
        p,
        this::mapPublicacion);
  }

  public Optional<PublicacionVisible> publicacion(Long id) {
    return jdbc
        .query(
            "SELECT * FROM analisis_publicados_vigentes WHERE publicacion_id=:id",
            Map.of("id", id),
            this::mapPublicacion)
        .stream()
        .findFirst();
  }

  public Pagina<Historico> historial(Long id, FiltroLectura f, Paginacion p, OrdenLectura o) {
    var args = new HashMap<String, Object>();
    args.put("id", id);
    String base =
        "SELECT v.publicacion_id,v.titulo,v.fecha_muestreo,v.ntu,v.clasificacion,v.caudal_m3s FROM"
            + " analisis_publicados_vigentes v WHERE v.cuerpo_agua_id=:id"
            + LecturasSql.fechas(f, args, "v.fecha_muestreo");
    return lecturas.pagina(
        base,
        args,
        "v.fecha_muestreo "
            + (o.ascendente() ? "ASC" : "DESC")
            + ",v.muestreo_id "
            + (o.ascendente() ? "ASC" : "DESC"),
        p,
        (rs, n) ->
            new Historico(
                rs.getLong("publicacion_id"),
                rs.getString("titulo"),
                rs.getObject("fecha_muestreo", LocalDateTime.class),
                rs.getBigDecimal("ntu"),
                rs.getString("clasificacion"),
                rs.getBigDecimal("caudal_m3s")));
  }

  private ArchivoVisible mapArchivo(ResultSet rs, int n) throws SQLException {
    return new ArchivoVisible(
        rs.getLong("id"),
        rs.getString("nombre_original"),
        rs.getString("tipo_mime"),
        rs.getLong("tamano"));
  }

  public List<ArchivoVisible> galeriaCuerpo(Long id) {
    return jdbc.query(
        "SELECT id,nombre_original,tipo_mime,tamano FROM archivos WHERE cuerpo_agua_id=:id AND"
            + " gestionado=b'1' AND publico=b'1' ORDER BY id",
        Map.of("id", id),
        this::mapArchivo);
  }

  public List<ArchivoVisible> evidencias(Long id) {
    return jdbc.query(
        "SELECT a.id,a.nombre_original,a.tipo_mime,a.tamano FROM archivos a JOIN"
            + " analisis_publicados_vigentes v ON v.muestreo_id=a.muestreo_id WHERE"
            + " v.publicacion_id=:id AND a.gestionado=b'1' ORDER BY a.id",
        Map.of("id", id),
        this::mapArchivo);
  }

  public Pagina<Localidad> localidades(String tipo, FiltroLectura f, Paginacion p) {
    var args = new HashMap<String, Object>();
    String base;
    switch (tipo) {
      case "departamentos" -> {
        base = "SELECT d.id,d.nombre,NULL padre_id FROM departamentos d WHERE 1=1";
        if (f.departamentoId() != null) {
          base += " AND d.id=:d";
          args.put("d", f.departamentoId());
        }
      }
      case "municipios" -> {
        base = "SELECT mu.id,mu.nombre,mu.departamento_id padre_id FROM municipios mu WHERE 1=1";
        if (f.departamentoId() != null) {
          base += " AND mu.departamento_id=:d";
          args.put("d", f.departamentoId());
        }
        if (f.municipioId() != null) {
          base += " AND mu.id=:m";
          args.put("m", f.municipioId());
        }
      }
      case "comunidades" -> {
        base =
            "SELECT co.id,co.nombre,co.municipio_id padre_id FROM comunidades co JOIN municipios mu"
                + " ON mu.id=co.municipio_id WHERE 1=1";
        if (f.departamentoId() != null) {
          base += " AND mu.departamento_id=:d";
          args.put("d", f.departamentoId());
        }
        if (f.municipioId() != null) {
          base += " AND co.municipio_id=:m";
          args.put("m", f.municipioId());
        }
        if (f.comunidadId() != null) {
          base += " AND co.id=:c";
          args.put("c", f.comunidadId());
        }
      }
      default -> throw new IllegalArgumentException("Catalogo no permitido");
    }
    return lecturas.pagina(
        base,
        args,
        "nombre,id",
        p,
        (rs, n) ->
            new Localidad(
                rs.getLong("id"), rs.getString("nombre"), rs.getObject("padre_id", Long.class)));
  }

  public Estadisticas estadisticas() {
    Map<String, Long> distribucion = new LinkedHashMap<>();
    for (var clave :
        List.of(
            "MUY_CLARA", "CLARA", "LIGERAMENTE_TURBIA", "TURBIA", "MUY_TURBIA", "SIN_MUESTREOS"))
      distribucion.put(clave, 0L);
    jdbc.query(
        RANKING
            + "SELECT COALESCE(r.clasificacion,'SIN_MUESTREOS') estado,COUNT(*) cantidad FROM"
            + " cuerpos_agua c LEFT JOIN ranking r ON r.cuerpo_agua_id=c.id AND r.rn=1 GROUP BY"
            + " COALESCE(r.clasificacion,'SIN_MUESTREOS')",
        Map.of(),
        rs -> {
          distribucion.put(rs.getString("estado"), rs.getLong("cantidad"));
        });
    var counts =
        jdbc.queryForMap(
            "SELECT (SELECT COUNT(*) FROM departamentos) departamentos,(SELECT COUNT(*) FROM"
                + " municipios) municipios,(SELECT COUNT(*) FROM comunidades) comunidades,(SELECT"
                + " COUNT(*) FROM cuerpos_agua) cuerpos,(SELECT COUNT(*) FROM"
                + " analisis_publicados_vigentes) publicaciones",
            Map.of());
    long cuerpos = ((Number) counts.get("cuerpos")).longValue();
    return new Estadisticas(
        ((Number) counts.get("departamentos")).longValue(),
        ((Number) counts.get("municipios")).longValue(),
        ((Number) counts.get("comunidades")).longValue(),
        cuerpos,
        ((Number) counts.get("publicaciones")).longValue(),
        cuerpos - distribucion.get("SIN_MUESTREOS"),
        distribucion);
  }
}
