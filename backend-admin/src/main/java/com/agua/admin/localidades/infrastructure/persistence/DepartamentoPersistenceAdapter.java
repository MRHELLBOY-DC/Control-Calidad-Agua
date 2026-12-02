package com.agua.admin.localidades.infrastructure.persistence;

import com.agua.admin.localidades.domain.model.Departamento;
import com.agua.admin.localidades.domain.port.DepartamentoRepository;
import com.agua.admin.localidades.infrastructure.entity.DepartamentoEntity;
import com.agua.admin.localidades.infrastructure.mapper.DepartamentoMapper;
import com.agua.admin.localidades.infrastructure.repository.DepartamentoJpaRepository;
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
public class DepartamentoPersistenceAdapter implements DepartamentoRepository {
  private final DepartamentoJpaRepository repository;
  private final EntityManager em;

  public DepartamentoPersistenceAdapter(DepartamentoJpaRepository repository, EntityManager em) {
    this.repository = repository;
    this.em = em;
  }

  public Departamento guardar(Departamento modelo) {
    var e =
        modelo.id() == null
            ? new DepartamentoEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado"));
    DepartamentoMapper.copiar(modelo, e, em);
    try {
      return DepartamentoMapper.aDominio(repository.saveAndFlush(e));
    } catch (DataIntegrityViolationException ex) {
      throw new ConflictoRecursoException(
          "Nombre duplicado o referencia incompatible en departamento");
    }
  }

  @Transactional(readOnly = true)
  public Optional<Departamento> buscarPorId(Long id) {
    return repository.findById(id).map(DepartamentoMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public boolean existeNombre(String nombre, Long excluirId) {
    return repository.contarNombre(nombre, excluirId) > 0;
  }

  @Transactional(readOnly = true)
  public Pagina<Departamento> listar(String nombre, Paginacion paginacion) {
    Specification<DepartamentoEntity> spec =
        (root, query, cb) -> {
          var criterios = new ArrayList<Predicate>();

          if (nombre != null)
            criterios.add(cb.like(root.get("nombre"), ConsultasCatalogo.patron(nombre), '!'));
          return cb.and(criterios.toArray(Predicate[]::new));
        };
    return ConsultasCatalogo.map(
        repository.findAll(spec, ConsultasCatalogo.paginacion(paginacion)),
        paginacion,
        DepartamentoMapper::aDominio);
  }
}
