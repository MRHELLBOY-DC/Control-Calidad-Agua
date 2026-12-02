package com.agua.admin.localidades.infrastructure.persistence;

import com.agua.admin.localidades.domain.model.Comunidad;
import com.agua.admin.localidades.domain.port.ComunidadRepository;
import com.agua.admin.localidades.infrastructure.entity.ComunidadEntity;
import com.agua.admin.localidades.infrastructure.mapper.ComunidadMapper;
import com.agua.admin.localidades.infrastructure.repository.ComunidadJpaRepository;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.shared.infrastructure.persistence.ConsultasCatalogo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class ComunidadPersistenceAdapter implements ComunidadRepository {
  private final ComunidadJpaRepository repository;
  private final EntityManager em;

  public ComunidadPersistenceAdapter(ComunidadJpaRepository repository, EntityManager em) {
    this.repository = repository;
    this.em = em;
  }

  public Comunidad guardar(Comunidad modelo) {
    var e =
        modelo.id() == null
            ? new ComunidadEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("Comunidad no encontrado"));
    ComunidadMapper.copiar(modelo, e, em);
    try {
      return ComunidadMapper.aDominio(repository.saveAndFlush(e));
    } catch (DataIntegrityViolationException ex) {
      throw new ConflictoRecursoException(
          "Nombre duplicado o referencia incompatible en comunidad");
    }
  }

  @Transactional(readOnly = true)
  public Optional<Comunidad> buscarPorId(Long id) {
    return repository.findById(id).map(ComunidadMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public boolean existeNombre(String nombre, Long municipioId, Long excluirId) {
    return repository.contarNombre(nombre, excluirId, municipioId) > 0;
  }

  @Transactional(readOnly = true)
  public Pagina<Comunidad> listar(
      Long departamentoId, Long municipioId, String nombre, Paginacion paginacion) {
    Specification<ComunidadEntity> spec =
        (root, query, cb) -> {
          var criterios = new ArrayList<Predicate>();
          if (departamentoId != null)
            criterios.add(
                cb.equal(root.get("municipio").get("departamento").get("id"), departamentoId));
          if (municipioId != null)
            criterios.add(cb.equal(root.get("municipio").get("id"), municipioId));
          if (nombre != null)
            criterios.add(cb.like(root.get("nombre"), ConsultasCatalogo.patron(nombre), '!'));
          return cb.and(criterios.toArray(Predicate[]::new));
        };
    return ConsultasCatalogo.map(
        repository.findAll(spec, ConsultasCatalogo.paginacion(paginacion)),
        paginacion,
        ComunidadMapper::aDominio);
  }
}
