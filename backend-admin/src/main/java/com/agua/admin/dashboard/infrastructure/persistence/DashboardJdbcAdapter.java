package com.agua.admin.dashboard.infrastructure.persistence;

import com.agua.admin.dashboard.domain.model.ResumenesDashboard.*;
import com.agua.admin.dashboard.domain.port.DashboardRepository;
import com.agua.admin.portalpublico.domain.port.PortalPublicoRepository;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class DashboardJdbcAdapter implements DashboardRepository {
  private final JdbcTemplate jdbc;
  private final PortalPublicoRepository portal;

  public DashboardJdbcAdapter(JdbcTemplate jdbc, PortalPublicoRepository portal) {
    this.jdbc = jdbc;
    this.portal = portal;
  }

  private static final String VIGENTE =
      "EXISTS(SELECT 1 FROM publicaciones p WHERE p.muestreo_id=m.id AND p.estado='PUBLICADA' AND"
          + " m.estado='PUBLICADO')";

  private long n(Map<String, Object> r, String key) {
    Object v = r.get(key);
    return v == null ? 0 : ((Number) v).longValue();
  }

  private List<ProximaSalida> proximas(Long id, LocalDate hoy) {
    String extra =
        id == null
            ? ""
            : " AND EXISTS(SELECT 1 FROM salida_tecnicos st WHERE st.salida_id=s.id AND"
                + " st.tecnico_id=?)";
    var params = new ArrayList<Object>();
    params.add(hoy);
    if (id != null) params.add(id);
    return jdbc.query(
        "SELECT s.id,s.descripcion,s.fecha_inicio,s.fecha_fin,s.estado FROM salidas_campo s WHERE"
            + " s.estado='PROGRAMADA' AND s.fecha_inicio>=?"
            + extra
            + " ORDER BY s.fecha_inicio,s.id LIMIT 5",
        (rs, n) ->
            new ProximaSalida(
                rs.getLong(1),
                rs.getString(2),
                rs.getObject(3, LocalDate.class),
                rs.getObject(4, LocalDate.class),
                rs.getString(5)),
        params.toArray());
  }

  public Administrador administrador(LocalDate hoy) {
    var e = portal.estadisticas();
    var s =
        jdbc.queryForMap(
            "SELECT (SELECT COUNT(*) FROM usuarios WHERE rol='TECNICO' AND estado='ACTIVO')"
                + " tecnicos,(SELECT COUNT(*) FROM salidas_campo WHERE estado='PROGRAMADA')"
                + " programadas,(SELECT COUNT(*) FROM salidas_campo WHERE estado='EN_PROGRESO')"
                + " progreso,(SELECT COUNT(*) FROM salidas_campo WHERE estado='FINALIZADA')"
                + " finalizadas,(SELECT COUNT(*) FROM muestreos WHERE estado='PENDIENTE_REVISION')"
                + " pendientes,(SELECT COUNT(*) FROM muestreos WHERE estado='APROBADO')"
                + " aprobados,(SELECT COUNT(*) FROM muestreos m WHERE "
                + VIGENTE
                + ") publicados");
    var ultimos =
        jdbc.query(
            "SELECT m.id,m.cuerpo_agua_id,c.nombre,m.tecnico_id,m.fecha_hora,m.estado FROM"
                + " muestreos m JOIN cuerpos_agua c ON c.id=m.cuerpo_agua_id ORDER BY m.fecha_hora"
                + " DESC,m.id DESC LIMIT 5",
            (rs, n) ->
                new MuestreoReciente(
                    rs.getLong(1),
                    rs.getLong(2),
                    rs.getString(3),
                    rs.getLong(4),
                    rs.getObject(5, LocalDateTime.class),
                    rs.getString(6)));
    return new Administrador(
        e.departamentos(),
        e.municipios(),
        e.comunidades(),
        e.cuerposAgua(),
        n(s, "tecnicos"),
        n(s, "programadas"),
        n(s, "progreso"),
        n(s, "finalizadas"),
        n(s, "pendientes"),
        n(s, "aprobados"),
        n(s, "publicados"),
        e.distribucion(),
        ultimos,
        proximas(null, hoy));
  }

  public Tecnico tecnico(Long id, LocalDate hoy) {
    var s =
        jdbc.queryForMap(
            "SELECT COUNT(*) total,SUM(s.estado='EN_PROGRESO') progreso FROM salidas_campo s WHERE"
                + " EXISTS(SELECT 1 FROM salida_tecnicos st WHERE st.salida_id=s.id AND"
                + " st.tecnico_id=?)",
            id);
    var m =
        jdbc.queryForMap(
            "SELECT COUNT(*) total,SUM(estado='BORRADOR')"
                + " borradores,SUM(estado='PENDIENTE_REVISION') pendientes,SUM(estado='OBSERVADO')"
                + " observados,SUM(estado='APROBADO') aprobados,SUM("
                + VIGENTE
                + ") publicados FROM muestreos m WHERE m.tecnico_id=?",
            id);
    return new Tecnico(
        n(s, "total"),
        n(s, "progreso"),
        n(m, "total"),
        n(m, "borradores"),
        n(m, "pendientes"),
        n(m, "observados"),
        n(m, "aprobados"),
        n(m, "publicados"),
        proximas(id, hoy));
  }
}
