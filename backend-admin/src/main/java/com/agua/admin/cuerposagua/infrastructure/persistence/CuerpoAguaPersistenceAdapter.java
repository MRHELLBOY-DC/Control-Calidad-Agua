package com.agua.admin.cuerposagua.infrastructure.persistence;

import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.FiltroCuerposAgua;
import com.agua.admin.cuerposagua.infrastructure.entity.CuerpoAguaEntity;
import com.agua.admin.cuerposagua.infrastructure.mapper.CuerpoAguaMapper;
import com.agua.admin.cuerposagua.infrastructure.repository.CuerpoAguaJpaRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.persistence.ConsultasCatalogo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class CuerpoAguaPersistenceAdapter implements CuerpoAguaRepository {
  private final CuerpoAguaJpaRepository repository;
  private final EntityManager em;
  private final Clock clock;

  public CuerpoAguaPersistenceAdapter(
      CuerpoAguaJpaRepository repository, EntityManager em, Clock clock) {
    this.repository = repository;
    this.em = em;
    this.clock = clock;
  }

  public CuerpoAgua guardar(CuerpoAgua modelo) {
    var e =
        modelo.id() == null
            ? new CuerpoAguaEntity()
            : repository
                .bloquearPorId(modelo.id())
                .orElseThrow(
                    () -> new RecursoNoEncontradoException("Cuerpo de agua no encontrado"));
    var ahora = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    if (e.getId() == null) e.setCreadoEn(ahora);
    e.setActualizadoEn(ahora);
    CuerpoAguaMapper.copiar(modelo, e, em);
    try {
      return CuerpoAguaMapper.aDominio(repository.saveAndFlush(e));
    } catch (DataIntegrityViolationException ex) {
      throw new ConflictoRecursoException("Referencia incompatible en cuerpo de agua");
    }
  }

  @Transactional(readOnly = true)
  public Optional<CuerpoAgua> buscarPorId(Long id) {
    return repository.findById(id).map(CuerpoAguaMapper::aDominio);
  }

  public Optional<CuerpoAgua> bloquearPorId(Long id) {
    return repository.bloquearPorId(id).map(CuerpoAguaMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public Pagina<CuerpoAgua> listar(FiltroCuerposAgua f, Paginacion paginacion) {
    Specification<CuerpoAguaEntity> spec =
        (root, query, cb) -> {
          var criterios = new ArrayList<Predicate>();
          if (f.comunidadId() != null)
            criterios.add(cb.equal(root.get("comunidad").get("id"), f.comunidadId()));
          if (f.municipioId() != null)
            criterios.add(
                cb.equal(root.get("comunidad").get("municipio").get("id"), f.municipioId()));
          if (f.departamentoId() != null)
            criterios.add(
                cb.equal(
                    root.get("comunidad").get("municipio").get("departamento").get("id"),
                    f.departamentoId()));
          if (f.nombre() != null)
            criterios.add(cb.like(root.get("nombre"), ConsultasCatalogo.patron(f.nombre()), '!'));
          if (f.tipo() != null) criterios.add(cb.equal(root.get("tipo"), f.tipo()));
          return cb.and(criterios.toArray(Predicate[]::new));
        };
    return ConsultasCatalogo.map(
        repository.findAll(spec, ConsultasCatalogo.paginacion(paginacion)),
        paginacion,
        CuerpoAguaMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public java.util.List<CuerpoAgua> buscarPorIds(java.util.Set<Long> ids) {
    return ids.isEmpty()
        ? java.util.List.of()
        : repository.findAllById(ids).stream().map(CuerpoAguaMapper::aDominio).toList();
  }
}
