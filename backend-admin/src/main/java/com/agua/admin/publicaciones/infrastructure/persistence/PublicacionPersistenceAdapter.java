package com.agua.admin.publicaciones.infrastructure.persistence;

import com.agua.admin.muestreos.domain.port.MuestreoRepository;
import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import com.agua.admin.muestreos.infrastructure.entity.MuestreoEntity;
import com.agua.admin.publicaciones.domain.model.*;
import com.agua.admin.publicaciones.domain.model.AccionPublicacion.Tipo;
import com.agua.admin.publicaciones.domain.port.PublicacionRepository;
import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.publicaciones.infrastructure.entity.PublicacionEntity;
import com.agua.admin.publicaciones.infrastructure.mapper.PublicacionMapper;
import com.agua.admin.publicaciones.infrastructure.repository.PublicacionJpaRepository;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class PublicacionPersistenceAdapter implements PublicacionRepository {
  private final PublicacionJpaRepository repo;
  private final MuestreoRepository muestreos;
  private final SalidaCampoRepository salidas;
  private final UsuarioRepository usuarios;
  private final EntityManager em;
  private final JdbcTemplate jdbc;
  private final Clock clock;

  public PublicacionPersistenceAdapter(
      PublicacionJpaRepository repo,
      MuestreoRepository muestreos,
      SalidaCampoRepository salidas,
      UsuarioRepository usuarios,
      EntityManager em,
      JdbcTemplate jdbc,
      Clock clock) {
    this.repo = repo;
    this.muestreos = muestreos;
    this.salidas = salidas;
    this.usuarios = usuarios;
    this.em = em;
    this.jdbc = jdbc;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Publicacion o muestreo no encontrado");
  }

  private Usuario admin(Long id) {
    var filas = jdbc.queryForList("SELECT rol,estado FROM usuarios WHERE id=? FOR SHARE", id);
    if (filas.isEmpty()
        || !filas.getFirst().get("rol").equals("ADMINISTRADOR")
        || !filas.getFirst().get("estado").equals("ACTIVO"))
      throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
    return usuarios.buscarPorId(id).orElseThrow(this::ausente);
  }

  private MuestreoEntity bloquearMuestreo(Long id) {
    var m = muestreos.buscarPorId(id).orElseThrow(this::ausente);
    salidas.bloquearPorId(m.salidaCampoId()).orElseThrow(this::ausente);
    muestreos.bloquearPorId(id).orElseThrow(this::ausente);
    return em.find(MuestreoEntity.class, id);
  }

  private boolean completos(Long id) {
    Long n =
        jdbc.queryForObject(
            "SELECT (SELECT COUNT(*) FROM analisis_turbidez WHERE muestreo_id=?)+(SELECT COUNT(*)"
                + " FROM analisis_caudal WHERE muestreo_id=?)",
            Long.class,
            id,
            id);
    return n != null && n == 2;
  }

  private void accion(Publicacion p, Long actor, Tipo tipo) {
    jdbc.update(
        "INSERT INTO"
            + " acciones_publicacion(publicacion_id,administrador_id,accion,fecha,estado,titulo,articulo)"
            + " VALUES(?,?,?,?,?,?,?)",
        p.id(),
        actor,
        tipo.name(),
        ahora(),
        p.estado().name(),
        p.titulo(),
        p.articulo());
  }

  public Publicacion guardar(Publicacion p) {
    if (p.id() != null) throw new ConflictoRecursoException("Utilizar edicion de publicaciones");
    var m = bloquearMuestreo(p.muestreoId());
    admin(p.administradorId());
    if (repo.existsByMuestreoId(p.muestreoId()))
      throw new ConflictoRecursoException(
          "El muestreo ya tiene publicacion; utilizar republicar si esta retirada");
    Publicacion.exigirPublicable(m.getEstado(), completos(p.muestreoId()));
    var e = new PublicacionEntity();
    PublicacionMapper.copiar(p, e, em);
    repo.saveAndFlush(e);
    m.setEstado(EstadoMuestreo.PUBLICADO);
    m.setActualizadoEn(ahora());
    em.flush();
    var guardada = PublicacionMapper.aDominio(e);
    accion(guardada, p.administradorId(), Tipo.PUBLICAR);
    return guardada;
  }

  public Publicacion actualizar(Publicacion p, Long actor, Tipo tipo) {
    var m = bloquearMuestreo(p.muestreoId());
    var u = admin(actor);
    var old = em.find(PublicacionEntity.class, p.id());
    if (old != null) em.detach(old);
    var e = repo.bloquear(p.id()).orElseThrow(this::ausente);
    var actual = PublicacionMapper.aDominio(e);
    actual.exigirMuestreoConsistente(m.getEstado());
    if (!actual.muestreoId().equals(p.muestreoId())
        || !actual.administradorId().equals(p.administradorId()))
      throw new ConflictoRecursoException("Identidad de publicacion inmutable");
    Publicacion nueva;
    switch (tipo) {
      case EDITAR -> {
        if (p.estado() != actual.estado())
          throw new ConflictoRecursoException("La publicacion cambio de estado");
        nueva = actual.editar(p.titulo(), p.articulo(), u, ahora());
      }
      case RETIRAR -> {
        if (m.getEstado() != EstadoMuestreo.PUBLICADO)
          throw new ConflictoRecursoException("Muestreo no publicado");
        nueva = actual.retirar(u, ahora());
      }
      case REPUBLICAR -> {
        if (m.getEstado() != EstadoMuestreo.APROBADO)
          throw new ConflictoRecursoException("Muestreo no aprobado");
        Publicacion.exigirPublicable(m.getEstado(), completos(m.getId()));
        nueva = actual.republicar(u, ahora());
      }
      default -> throw new ConflictoRecursoException("Accion no permitida");
    }
    PublicacionMapper.copiar(nueva, e, em);
    repo.saveAndFlush(e);
    if (tipo == Tipo.RETIRAR || tipo == Tipo.REPUBLICAR) {
      m.setEstado(tipo == Tipo.RETIRAR ? EstadoMuestreo.APROBADO : EstadoMuestreo.PUBLICADO);
      m.setActualizadoEn(ahora());
      em.flush();
    }
    var resultado = PublicacionMapper.aDominio(e);
    accion(resultado, actor, tipo);
    return resultado;
  }

  @Transactional(readOnly = true)
  public Optional<Publicacion> buscarPorId(Long id) {
    return repo.findById(id).map(PublicacionMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public List<AccionPublicacion> acciones(Long id) {
    return jdbc.query(
        "SELECT * FROM acciones_publicacion WHERE publicacion_id=? ORDER BY id",
        (rs, n) ->
            new AccionPublicacion(
                rs.getLong("id"),
                rs.getLong("publicacion_id"),
                rs.getLong("administrador_id"),
                Tipo.valueOf(rs.getString("accion")),
                rs.getObject("fecha", LocalDateTime.class),
                EstadoPublicacion.valueOf(rs.getString("estado")),
                rs.getString("titulo"),
                rs.getString("articulo")),
        id);
  }

  @Transactional(readOnly = true)
  public Pagina<Publicacion> listar(FiltroPublicaciones f, Paginacion p) {
    Specification<PublicacionEntity> spec =
        (root, q, cb) -> {
          var filtros = new ArrayList<jakarta.persistence.criteria.Predicate>();
          if (f.cuerpoAguaId() != null)
            filtros.add(
                cb.equal(root.get("muestreo").get("cuerpoAgua").get("id"), f.cuerpoAguaId()));
          if (f.estado() != null) filtros.add(cb.equal(root.get("estado"), f.estado()));
          if (f.fechaInicio() != null)
            filtros.add(
                cb.greaterThanOrEqualTo(root.get("publicadoEn"), f.fechaInicio().atStartOfDay()));
          if (f.fechaFin() != null)
            filtros.add(
                cb.lessThanOrEqualTo(
                    root.get("publicadoEn"), f.fechaFin().atTime(23, 59, 59, 999999000)));
          return cb.and(filtros.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
    var page =
        repo.findAll(
            spec,
            PageRequest.of(
                p.pagina(), p.tamano(), Sort.by(Sort.Direction.DESC, "publicadoEn", "id")));
    return new Pagina<>(
        page.getContent().stream().map(PublicacionMapper::aDominio).toList(),
        p.pagina(),
        p.tamano(),
        page.getTotalElements());
  }

  @Transactional(readOnly = true)
  public Pagina<MuestreoPendiente> pendientes(Paginacion p) {
    String base =
        " FROM muestreos m JOIN cuerpos_agua c ON c.id=m.cuerpo_agua_id JOIN analisis_turbidez t ON"
            + " t.muestreo_id=m.id JOIN analisis_caudal q ON q.muestreo_id=m.id WHERE"
            + " m.estado='APROBADO' AND NOT EXISTS(SELECT 1 FROM publicaciones p WHERE"
            + " p.muestreo_id=m.id)";
    long total = jdbc.queryForObject("SELECT COUNT(*)" + base, Long.class);
    var rows =
        jdbc.query(
            "SELECT m.id,m.cuerpo_agua_id,c.nombre,m.fecha_hora,t.ntu,t.clasificacion,q.caudal_m3s"
                + base
                + " ORDER BY m.fecha_hora DESC,m.id DESC LIMIT ? OFFSET ?",
            (rs, n) ->
                new MuestreoPendiente(
                    rs.getLong(1),
                    rs.getLong(2),
                    rs.getString(3),
                    rs.getObject(4, LocalDateTime.class),
                    rs.getBigDecimal(5),
                    rs.getString(6),
                    rs.getBigDecimal(7)),
            p.tamano(),
            (long) p.pagina() * p.tamano());
    return new Pagina<>(rows, p.pagina(), p.tamano(), total);
  }
}
