package com.agua.admin.portalpublico.infrastructure.persistence;

import com.agua.admin.portalpublico.domain.port.VisibilidadArchivoRepository;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class VisibilidadArchivoJdbcAdapter implements VisibilidadArchivoRepository {
  private final JdbcTemplate jdbc;

  public VisibilidadArchivoJdbcAdapter(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public void configurar(Long actor, Long cuerpo, Long archivo, boolean publico) {
    if (jdbc.update(
            "UPDATE archivos SET publico=? WHERE id=? AND cuerpo_agua_id=? AND gestionado=b'1'",
            publico,
            archivo,
            cuerpo)
        != 1)
      throw new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
          "Archivo gestionado no encontrado en el cuerpo");
    jdbc.update(
        "INSERT INTO"
            + " acciones_visibilidad_archivo(archivo_id,cuerpo_id,administrador_id,publico,fecha)"
            + " VALUES(?,?,?,?,?)",
        archivo,
        cuerpo,
        actor,
        publico,
        java.time.LocalDateTime.now(java.time.Clock.systemUTC()));
  }

  @Transactional(readOnly = true)
  public boolean esPublico(Long cuerpo, Long archivo) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "SELECT EXISTS(SELECT 1 FROM archivos WHERE id=? AND cuerpo_agua_id=? AND"
                + " gestionado=b'1' AND publico=b'1')",
            Boolean.class,
            archivo,
            cuerpo));
  }

  @Transactional(readOnly = true)
  public Optional<UUID> contenidoCuerpo(Long cuerpo, Long archivo) {
    return jdbc
        .query(
            "SELECT archivo_externo_id FROM archivos WHERE id=? AND cuerpo_agua_id=? AND"
                + " gestionado=b'1' AND publico=b'1'",
            (rs, n) -> UUID.fromString(rs.getString(1)),
            archivo,
            cuerpo)
        .stream()
        .findFirst();
  }

  @Transactional(readOnly = true)
  public Optional<UUID> contenidoPublicacion(Long pub, Long archivo) {
    return jdbc
        .query(
            "SELECT a.archivo_externo_id FROM archivos a JOIN muestreos m ON m.id=a.muestreo_id"
                + " JOIN publicaciones p ON p.muestreo_id=m.id WHERE p.id=? AND a.id=? AND"
                + " a.gestionado=b'1' AND p.estado='PUBLICADA' AND m.estado='PUBLICADO'",
            (rs, n) -> UUID.fromString(rs.getString(1)),
            pub,
            archivo)
        .stream()
        .findFirst();
  }

  @Transactional(readOnly = true)
  public Set<Long> publicos(Long cuerpo) {
    return new HashSet<>(
        jdbc.queryForList(
            "SELECT id FROM archivos WHERE cuerpo_agua_id=? AND gestionado=b'1' AND publico=b'1'",
            Long.class,
            cuerpo));
  }
}
