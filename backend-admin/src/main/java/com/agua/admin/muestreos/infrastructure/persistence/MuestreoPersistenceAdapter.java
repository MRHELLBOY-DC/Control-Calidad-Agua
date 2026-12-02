package com.agua.admin.muestreos.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.domain.model.Muestreo;
import com.agua.admin.muestreos.domain.port.*;
import com.agua.admin.muestreos.domain.valueobject.*;
import com.agua.admin.muestreos.infrastructure.entity.*;
import com.agua.admin.muestreos.infrastructure.mapper.MuestreoMapper;
import com.agua.admin.muestreos.infrastructure.repository.*;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import com.agua.admin.usuarios.infrastructure.mapper.UsuarioMapper;
import jakarta.persistence.*;
import jakarta.persistence.criteria.Predicate;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class MuestreoPersistenceAdapter implements MuestreoRepository, MuestreoPublicoRepository {
  private final MuestreoJpaRepository repository;
  private final SalidaCampoRepository salidas;
  private final UsuarioRepository usuarios;
  private final EntityManager em;
  private final Clock clock;

  public MuestreoPersistenceAdapter(
      MuestreoJpaRepository repository,
      SalidaCampoRepository salidas,
      UsuarioRepository usuarios,
      EntityManager em,
      Clock clock) {
    this.repository = repository;
    this.salidas = salidas;
    this.usuarios = usuarios;
    this.em = em;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private RecursoNoEncontradoException ausente() {
    return new RecursoNoEncontradoException("Muestreo no encontrado");
  }

  public Muestreo guardar(Muestreo modelo) {
    exigir(modelo.estado() != EstadoMuestreo.PUBLICADO, "Utilizar el caso de uso de publicacion");
    var salida =
        salidas
            .bloquearPorId(modelo.salidaCampoId())
            .orElseThrow(() -> new RecursoNoEncontradoException("Salida no encontrada"));
    var e =
        modelo.id() == null
            ? new MuestreoEntity()
            : bloquearActual(modelo.id()).orElseThrow(this::ausente);
    if (e.getId() == null) {
      exigir(modelo.estado() == EstadoMuestreo.BORRADOR, "Un muestreo nuevo debe ser BORRADOR");
      var usuario = em.find(UsuarioEntity.class, modelo.tecnicoId(), LockModeType.PESSIMISTIC_READ);
      if (usuario == null) throw new RecursoNoEncontradoException("Tecnico no encontrado");
      em.refresh(usuario, LockModeType.PESSIMISTIC_READ);
      salida.validarMuestreo(UsuarioMapper.aDominio(usuario), modelo.cuerpoAguaId());
      Muestreo.validarFecha(salida, modelo.fechaHora());
      e.setCreadoEn(ahora());
    } else {
      var previo = MuestreoMapper.aDominio(e);
      exigir(
          previo.estado() != EstadoMuestreo.PUBLICADO,
          "Utilizar gestion de publicaciones para retirar");
      exigir(
          previo.salidaCampoId().equals(modelo.salidaCampoId())
              && previo.tecnicoId().equals(modelo.tecnicoId())
              && previo.cuerpoAguaId().equals(modelo.cuerpoAguaId()),
          "No se permite reasignar un muestreo");
      if (previo.estado() == modelo.estado()) {
        previo.estado().exigirEditable();
        Muestreo.validarFecha(salida, modelo.fechaHora());
        usuarios.buscarPorId(modelo.tecnicoId()).orElseThrow().exigirTecnicoActivo();
      } else {
        previo.estado().exigirTransicion(modelo.estado());
        exigir(
            previo.fechaHora().equals(modelo.fechaHora())
                && Objects.equals(previo.observaciones(), modelo.observaciones()),
            "La revision no puede modificar los datos originales");
      }
    }
    if (modelo.estado() == EstadoMuestreo.PENDIENTE_REVISION
        || modelo.estado() == EstadoMuestreo.APROBADO) {
      exigir(
          em.createQuery(
                          "select count(t) from AnalisisTurbidezEntity t where t.muestreo.id=:id",
                          Long.class)
                      .setParameter("id", modelo.id())
                      .getSingleResult()
                  == 1
              && em.createQuery(
                          "select count(c) from AnalisisCaudalEntity c where c.muestreo.id=:id",
                          Long.class)
                      .setParameter("id", modelo.id())
                      .getSingleResult()
                  == 1,
          "Ambos analisis son obligatorios");
    }
    MuestreoMapper.copiar(modelo, e, em);
    e.setActualizadoEn(ahora());
    return MuestreoMapper.aDominio(repository.saveAndFlush(e));
  }

  @Transactional(readOnly = true)
  public Optional<Muestreo> buscarPorId(Long id) {
    return repository.findById(id).map(MuestreoMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public Optional<Muestreo> buscarPropio(Long id, Long tecnicoId) {
    return repository.findByIdAndTecnicoId(id, tecnicoId).map(MuestreoMapper::aDominio);
  }

  private Optional<MuestreoEntity> bloquearActual(Long id) {
    // Una consulta nativa FOR UPDATE lee el estado actual aun con snapshot previo.
    // Se descarta la instancia previamente cargada para no reutilizar su estado en el primer nivel
    // JPA.
    var anterior = em.find(MuestreoEntity.class, id);
    if (anterior != null) em.detach(anterior);
    return repository.bloquearPorId(id);
  }

  public Optional<Muestreo> bloquearPorId(Long id) {
    return bloquearActual(id).map(MuestreoMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public List<Muestreo> buscarPublicados() {
    return repository.buscarPublicados(EstadoMuestreo.PUBLICADO).stream()
        .map(MuestreoMapper::aDominio)
        .toList();
  }

  @Transactional(readOnly = true)
  public Pagina<Muestreo> listar(FiltroMuestreos f, Paginacion p, OrdenMuestreos orden) {
    Specification<MuestreoEntity> spec =
        (root, query, cb) -> {
          var ps = new ArrayList<Predicate>();
          if (f.tecnicoId() != null) ps.add(cb.equal(root.get("tecnico").get("id"), f.tecnicoId()));
          if (f.salidaCampoId() != null)
            ps.add(cb.equal(root.get("salidaCampo").get("id"), f.salidaCampoId()));
          if (f.cuerpoAguaId() != null)
            ps.add(cb.equal(root.get("cuerpoAgua").get("id"), f.cuerpoAguaId()));
          if (f.comunidadId() != null)
            ps.add(cb.equal(root.get("cuerpoAgua").get("comunidad").get("id"), f.comunidadId()));
          if (f.municipioId() != null)
            ps.add(
                cb.equal(
                    root.get("cuerpoAgua").get("comunidad").get("municipio").get("id"),
                    f.municipioId()));
          if (f.departamentoId() != null)
            ps.add(
                cb.equal(
                    root.get("cuerpoAgua")
                        .get("comunidad")
                        .get("municipio")
                        .get("departamento")
                        .get("id"),
                    f.departamentoId()));
          if (f.estado() != null) ps.add(cb.equal(root.get("estado"), f.estado()));
          if (f.fechaDesde() != null)
            ps.add(cb.greaterThanOrEqualTo(root.get("fechaHora"), f.fechaDesde().atStartOfDay()));
          if (f.fechaHasta() != null)
            ps.add(
                cb.lessThanOrEqualTo(
                    root.get("fechaHora"), f.fechaHasta().atTime(23, 59, 59, 999999000)));
          if (f.clasificacion() != null) {
            var sub = query.subquery(Long.class);
            var t = sub.from(AnalisisTurbidezEntity.class);
            sub.select(t.get("id"))
                .where(
                    cb.equal(t.get("muestreo").get("id"), root.get("id")),
                    cb.equal(t.get("clasificacion"), f.clasificacion()));
            ps.add(cb.exists(sub));
          }
          return cb.and(ps.toArray(Predicate[]::new));
        };
    String campo =
        switch (orden.campo()) {
          case ID -> "id";
          case FECHA_MUESTREO -> "fechaHora";
          case CREADO_EN -> "creadoEn";
          case ACTUALIZADO_EN -> "actualizadoEn";
          case ESTADO -> "estado";
        };
    var dir =
        orden.direccion() == OrdenMuestreos.Direccion.ASC
            ? Sort.Direction.ASC
            : Sort.Direction.DESC;
    var sort = Sort.by(dir, campo);
    if (!campo.equals("id")) sort = sort.and(Sort.by(dir, "id"));
    var page = repository.findAll(spec, PageRequest.of(p.pagina(), p.tamano(), sort));
    return new Pagina<>(
        page.getContent().stream().map(MuestreoMapper::aDominio).toList(),
        p.pagina(),
        p.tamano(),
        page.getTotalElements());
  }
}
