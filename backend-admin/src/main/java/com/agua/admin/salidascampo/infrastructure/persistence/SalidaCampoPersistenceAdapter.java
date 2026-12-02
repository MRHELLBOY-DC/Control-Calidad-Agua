package com.agua.admin.salidascampo.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.infrastructure.repository.MuestreoJpaRepository;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.salidascampo.infrastructure.entity.SalidaCampoEntity;
import com.agua.admin.salidascampo.infrastructure.mapper.SalidaCampoMapper;
import com.agua.admin.salidascampo.infrastructure.repository.SalidaCampoJpaRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import com.agua.admin.usuarios.infrastructure.mapper.UsuarioMapper;
import jakarta.persistence.*;
import jakarta.persistence.criteria.Predicate;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class SalidaCampoPersistenceAdapter implements SalidaCampoRepository {
  private final SalidaCampoJpaRepository repository;
  private final MuestreoJpaRepository muestreos;
  private final EntityManager em;
  private final Clock clock;

  public SalidaCampoPersistenceAdapter(
      SalidaCampoJpaRepository repository,
      MuestreoJpaRepository muestreos,
      EntityManager em,
      Clock clock) {
    this.repository = repository;
    this.muestreos = muestreos;
    this.em = em;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Salida de campo no encontrada");
  }

  private SalidaCampo map(SalidaCampoEntity e) {
    return SalidaCampoMapper.aDominio(e, muestreos.countBySalidaCampoId(e.getId()));
  }

  private SalidaCampo mapBloqueado(SalidaCampoEntity e) {
    return SalidaCampoMapper.aDominio(e, muestreos.contarActual(e.getId()));
  }

  private UsuarioEntity usuarioActual(Long id) {
    var e = em.find(UsuarioEntity.class, id, LockModeType.PESSIMISTIC_READ);
    if (e == null) throw new RecursoNoEncontradoException("Usuario no encontrado");
    em.refresh(e, LockModeType.PESSIMISTIC_READ);
    return e;
  }

  public SalidaCampo guardar(SalidaCampo modelo) {
    var e =
        modelo.id() == null
            ? new SalidaCampoEntity()
            : repository.bloquearPorId(modelo.id()).orElseThrow(this::ausente);
    if (e.getId() == null) {
      exigir(
          modelo.estado() == EstadoSalida.PROGRAMADA && modelo.muestreosRegistrados() == 0,
          "Una salida nueva debe estar PROGRAMADA y sin muestreos");
      UsuarioMapper.aDominio(usuarioActual(modelo.administrador().id()))
          .exigirAdministradorActivo();
      e.setCreadoEn(ahora());
    } else {
      var anterior = mapBloqueado(e);
      anterior.exigirEditable();
      anterior.estado().exigirTransicion(modelo.estado());
      exigir(
          anterior.administrador().id().equals(modelo.administrador().id()),
          "No se permite cambiar el administrador programador");
    }
    modelo.tecnicos().stream()
        .sorted(Comparator.comparingLong(t -> t.id()))
        .forEach(t -> UsuarioMapper.aDominio(usuarioActual(t.id())).exigirTecnicoActivo());
    SalidaCampoMapper.copiar(modelo, e, em);
    e.setActualizadoEn(ahora());
    try {
      return mapBloqueado(repository.saveAndFlush(e));
    } catch (DataIntegrityViolationException ex) {
      throw new ConflictoRecursoException(
          "Asignaciones o referencias incompatibles en salida de campo");
    }
  }

  @Transactional(readOnly = true)
  public Optional<SalidaCampo> buscarPorId(Long id) {
    return repository.findById(id).map(this::map);
  }

  public Optional<SalidaCampo> bloquearPorId(Long id) {
    return repository.bloquearPorId(id).map(this::mapBloqueado);
  }

  @Transactional(readOnly = true)
  public Optional<SalidaCampo> buscarAsignadaPorId(Long id, Long tecnicoId) {
    return repository.buscarAsignada(id, tecnicoId).map(this::map);
  }

  public void eliminar(Long id) {
    var e = repository.bloquearPorId(id).orElseThrow(this::ausente);
    mapBloqueado(e).exigirEliminable();
    repository.delete(e);
    repository.flush();
  }

  public SalidaCampo cambiarEstado(Long id, EstadoSalida estado) {
    var e = repository.bloquearPorId(id).orElseThrow(this::ausente);
    var anterior = mapBloqueado(e);
    var nuevo = anterior.cambiarEstado(estado, ahora());
    if (anterior.estado() == nuevo.estado()) return anterior;
    e.setEstado(nuevo.estado());
    e.setActualizadoEn(nuevo.actualizadoEn());
    return mapBloqueado(repository.saveAndFlush(e));
  }

  private Sort ordenar(OrdenSalidas orden) {
    var campo =
        switch (orden.campo()) {
          case ID -> "id";
          case FECHA_INICIO -> "fechaInicio";
          case FECHA_FIN -> "fechaFin";
          case CREADO_EN -> "creadoEn";
          case ACTUALIZADO_EN -> "actualizadoEn";
          case ESTADO -> "estado";
        };
    var direccion =
        orden.direccion() == OrdenSalidas.Direccion.ASC ? Sort.Direction.ASC : Sort.Direction.DESC;
    var sort = Sort.by(direccion, campo);
    return campo.equals("id") ? sort : sort.and(Sort.by(direccion, "id"));
  }

  @Transactional(readOnly = true)
  public Pagina<SalidaCampo> listar(FiltroSalidasCampo f, Paginacion p, OrdenSalidas orden) {
    Specification<SalidaCampoEntity> spec =
        (root, query, cb) -> {
          var criterios = new ArrayList<Predicate>();
          if (f.estado() != null) criterios.add(cb.equal(root.get("estado"), f.estado()));
          if (f.fechaDesde() != null)
            criterios.add(cb.greaterThanOrEqualTo(root.get("fechaFin"), f.fechaDesde()));
          if (f.fechaHasta() != null)
            criterios.add(cb.lessThanOrEqualTo(root.get("fechaInicio"), f.fechaHasta()));
          if (f.tecnicoId() != null) {
            var sub = query.subquery(Long.class);
            var s = sub.from(SalidaCampoEntity.class);
            var t = s.join("tecnicos");
            sub.select(s.get("id"))
                .where(cb.equal(s.get("id"), root.get("id")), cb.equal(t.get("id"), f.tecnicoId()));
            criterios.add(cb.exists(sub));
          }
          if (f.departamentoId() != null
              || f.municipioId() != null
              || f.comunidadId() != null
              || f.cuerpoAguaId() != null) {
            var sub = query.subquery(Long.class);
            var s = sub.from(SalidaCampoEntity.class);
            var c = s.join("cuerposAgua");
            var geo = new ArrayList<Predicate>();
            geo.add(cb.equal(s.get("id"), root.get("id")));
            if (f.departamentoId() != null)
              geo.add(
                  cb.equal(
                      c.get("comunidad").get("municipio").get("departamento").get("id"),
                      f.departamentoId()));
            if (f.municipioId() != null)
              geo.add(cb.equal(c.get("comunidad").get("municipio").get("id"), f.municipioId()));
            if (f.comunidadId() != null)
              geo.add(cb.equal(c.get("comunidad").get("id"), f.comunidadId()));
            if (f.cuerpoAguaId() != null) geo.add(cb.equal(c.get("id"), f.cuerpoAguaId()));
            sub.select(s.get("id")).where(geo.toArray(Predicate[]::new));
            criterios.add(cb.exists(sub));
          }
          return cb.and(criterios.toArray(Predicate[]::new));
        };
    var page = repository.findAll(spec, PageRequest.of(p.pagina(), p.tamano(), ordenar(orden)));
    var ids = page.getContent().stream().map(SalidaCampoEntity::getId).collect(Collectors.toSet());
    var conteos = new HashMap<Long, Long>();
    if (!ids.isEmpty()) {
      repository.cargarTecnicos(ids);
      repository.cargarCuerpos(ids);
      muestreos
          .contarPorSalidas(ids)
          .forEach(r -> conteos.put(((Number) r[0]).longValue(), ((Number) r[1]).longValue()));
    }
    return new Pagina<>(
        page.getContent().stream()
            .map(e -> SalidaCampoMapper.aDominio(e, conteos.getOrDefault(e.getId(), 0L)))
            .toList(),
        p.pagina(),
        p.tamano(),
        page.getTotalElements());
  }

  @Transactional(readOnly = true)
  public Pagina<SalidaCampo> listarAsignadas(
      Long tecnicoId, FiltroSalidasTecnico filtro, Paginacion p, OrdenSalidas orden) {
    return listar(filtro.paraTecnico(tecnicoId), p, orden);
  }
}
