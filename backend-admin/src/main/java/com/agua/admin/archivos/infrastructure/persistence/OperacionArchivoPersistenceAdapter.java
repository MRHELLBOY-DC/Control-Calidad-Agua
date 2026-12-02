package com.agua.admin.archivos.infrastructure.persistence;

import com.agua.admin.archivos.domain.model.OperacionArchivo;
import com.agua.admin.archivos.domain.model.OperacionArchivo.Estado;
import com.agua.admin.archivos.domain.port.OperacionArchivoRepository;
import com.agua.admin.archivos.infrastructure.entity.OperacionArchivoEntity;
import com.agua.admin.archivos.infrastructure.repository.OperacionArchivoJpaRepository;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class OperacionArchivoPersistenceAdapter implements OperacionArchivoRepository {
  private final OperacionArchivoJpaRepository repo;
  private final jakarta.persistence.EntityManager em;

  public OperacionArchivoPersistenceAdapter(
      OperacionArchivoJpaRepository repo, jakarta.persistence.EntityManager em) {
    this.repo = repo;
    this.em = em;
  }

  private OperacionArchivo map(OperacionArchivoEntity e) {
    return new OperacionArchivo(
        e.id,
        e.recurso,
        e.recursoId,
        e.actorId,
        e.estado,
        e.intentos,
        e.creadoEn,
        e.actualizadoEn,
        e.proximoIntento);
  }

  public OperacionArchivo guardar(OperacionArchivo o) {
    var e = new OperacionArchivoEntity();
    e.id = o.id();
    e.recurso = o.recurso();
    e.recursoId = o.recursoId();
    e.actorId = o.actorId();
    e.estado = o.estado();
    e.intentos = o.intentos();
    e.creadoEn = o.creadoEn();
    e.actualizadoEn = o.actualizadoEn();
    e.proximoIntento = o.proximoIntento();
    return map(repo.saveAndFlush(e));
  }

  public Optional<OperacionArchivo> bloquear(UUID id) {
    var previo = em.find(OperacionArchivoEntity.class, id);
    if (previo != null) em.detach(previo);
    return repo.bloquear(id.toString()).map(this::map);
  }

  @Transactional(readOnly = true)
  public List<UUID> pendientes(LocalDateTime ahora, LocalDateTime corte) {
    return repo.pendientes(
        ahora,
        corte,
        List.of(Estado.COMPENSAR, Estado.BORRADO_PENDIENTE),
        Estado.CARGANDO,
        org.springframework.data.domain.PageRequest.of(0, 50));
  }
}
