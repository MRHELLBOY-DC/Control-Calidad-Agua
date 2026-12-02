package com.agua.admin.muestreos.infrastructure.persistence;

import com.agua.admin.muestreos.domain.model.RevisionMuestreo;
import com.agua.admin.muestreos.domain.port.RevisionMuestreoRepository;
import com.agua.admin.muestreos.infrastructure.mapper.RevisionMuestreoMapper;
import com.agua.admin.muestreos.infrastructure.repository.RevisionMuestreoJpaRepository;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class RevisionMuestreoPersistenceAdapter implements RevisionMuestreoRepository {
  private final RevisionMuestreoJpaRepository repository;

  public RevisionMuestreoPersistenceAdapter(RevisionMuestreoJpaRepository repository) {
    this.repository = repository;
  }

  public RevisionMuestreo guardar(RevisionMuestreo r) {
    com.agua.admin.shared.domain.valueobject.Validaciones.exigir(
        r.id() == null, "El historial es inmutable");
    return RevisionMuestreoMapper.aDominio(
        repository.saveAndFlush(RevisionMuestreoMapper.aEntidad(r)));
  }

  @Transactional(readOnly = true)
  public List<RevisionMuestreo> buscarPorMuestreos(Set<Long> ids) {
    return ids.isEmpty()
        ? List.of()
        : repository.findByMuestreoIdInOrderByIdAsc(ids).stream()
            .map(RevisionMuestreoMapper::aDominio)
            .toList();
  }
}
