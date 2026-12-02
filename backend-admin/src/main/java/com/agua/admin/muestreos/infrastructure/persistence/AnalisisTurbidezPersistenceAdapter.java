package com.agua.admin.muestreos.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.muestreos.domain.model.AnalisisTurbidez;
import com.agua.admin.muestreos.domain.port.AnalisisTurbidezRepository;
import com.agua.admin.muestreos.infrastructure.entity.AnalisisTurbidezEntity;
import com.agua.admin.muestreos.infrastructure.mapper.AnalisisTurbidezMapper;
import com.agua.admin.muestreos.infrastructure.repository.AnalisisTurbidezJpaRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class AnalisisTurbidezPersistenceAdapter implements AnalisisTurbidezRepository {
  private final AnalisisTurbidezJpaRepository repository;
  private final EntityManager em;
  private final com.agua.admin.muestreos.domain.port.MuestreoRepository muestreos;

  public AnalisisTurbidezPersistenceAdapter(
      AnalisisTurbidezJpaRepository repository,
      EntityManager em,
      com.agua.admin.muestreos.domain.port.MuestreoRepository muestreos) {
    this.repository = repository;
    this.em = em;
    this.muestreos = muestreos;
  }

  public AnalisisTurbidez guardar(AnalisisTurbidez modelo) {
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
            ? new AnalisisTurbidezEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(
                    () ->
                        new com.agua.admin.shared.domain.exception.ReglaNegocioException(
                            "Registro inexistente"));
    exigir(
        e.getId() == null || e.getMuestreo().getId().equals(modelo.muestreoId()),
        "No se permite reasignar un analisis");
    AnalisisTurbidezMapper.copiar(modelo, e, em);
    return AnalisisTurbidezMapper.aDominio(repository.saveAndFlush(e));
  }

  @Transactional(readOnly = true)
  public Optional<AnalisisTurbidez> buscarPorId(Long id) {
    return repository.findById(id).map(AnalisisTurbidezMapper::aDominio);
  }

  public boolean existePorMuestreo(Long id) {
    return repository.existsByMuestreoId(id);
  }

  @Transactional(readOnly = true)
  public Optional<AnalisisTurbidez> buscarPorMuestreo(Long id) {
    return repository.findByMuestreoId(id).map(AnalisisTurbidezMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public java.util.List<AnalisisTurbidez> buscarPorMuestreos(java.util.Set<Long> ids) {
    return ids.isEmpty()
        ? java.util.List.of()
        : repository.findByMuestreoIdIn(ids).stream()
            .map(AnalisisTurbidezMapper::aDominio)
            .toList();
  }

  public void eliminarPorMuestreo(Long id) {
    muestreos.bloquearPorId(id).orElseThrow().estado().exigirEditable();
    repository.findByMuestreoId(id).ifPresent(repository::delete);
    repository.flush();
  }
}
