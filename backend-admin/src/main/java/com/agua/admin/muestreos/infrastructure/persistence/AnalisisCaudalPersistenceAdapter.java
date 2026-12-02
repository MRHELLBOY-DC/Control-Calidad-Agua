package com.agua.admin.muestreos.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.domain.model.AnalisisCaudal;
import com.agua.admin.muestreos.domain.port.AnalisisCaudalRepository;
import com.agua.admin.muestreos.infrastructure.entity.AnalisisCaudalEntity;
import com.agua.admin.muestreos.infrastructure.mapper.AnalisisCaudalMapper;
import com.agua.admin.muestreos.infrastructure.repository.AnalisisCaudalJpaRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class AnalisisCaudalPersistenceAdapter implements AnalisisCaudalRepository {
  private final AnalisisCaudalJpaRepository repository;
  private final EntityManager em;
  private final com.agua.admin.muestreos.domain.port.MuestreoRepository muestreos;

  public AnalisisCaudalPersistenceAdapter(
      AnalisisCaudalJpaRepository repository,
      EntityManager em,
      com.agua.admin.muestreos.domain.port.MuestreoRepository muestreos) {
    this.repository = repository;
    this.em = em;
    this.muestreos = muestreos;
  }

  public AnalisisCaudal guardar(AnalisisCaudal modelo) {
    muestreos
        .bloquearPorId(modelo.muestreoId())
        .orElseThrow(
            () ->
                new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
                    "Muestreo no encontrado"))
        .estado()
        .exigirEditable();
    var e =
        modelo.id() == null
            ? new AnalisisCaudalEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(
                    () ->
                        new com.agua.admin.shared.domain.exception.ReglaNegocioException(
                            "Registro inexistente"));
    exigir(
        e.getId() == null || e.getMuestreo().getId().equals(modelo.muestreoId()),
        "No se permite reasignar un analisis");
    AnalisisCaudalMapper.copiar(modelo, e, em);
    return AnalisisCaudalMapper.aDominio(repository.saveAndFlush(e));
  }

  @Transactional(readOnly = true)
  public Optional<AnalisisCaudal> buscarPorId(Long id) {
    return repository.findById(id).map(AnalisisCaudalMapper::aDominio);
  }

  public boolean existePorMuestreo(Long id) {
    return repository.existsByMuestreoId(id);
  }

  @Transactional(readOnly = true)
  public Optional<AnalisisCaudal> buscarPorMuestreo(Long id) {
    return repository.findByMuestreoId(id).map(AnalisisCaudalMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public java.util.List<AnalisisCaudal> buscarPorMuestreos(java.util.Set<Long> ids) {
    return ids.isEmpty()
        ? java.util.List.of()
        : repository.findByMuestreoIdIn(ids).stream().map(AnalisisCaudalMapper::aDominio).toList();
  }

  public void eliminarPorMuestreo(Long id) {
    muestreos.bloquearPorId(id).orElseThrow().estado().exigirEditable();
    repository.findByMuestreoId(id).ifPresent(repository::delete);
    repository.flush();
  }
}
