package com.agua.admin.localidades.infrastructure.persistence;

import com.agua.admin.localidades.domain.model.Municipio;
import com.agua.admin.localidades.domain.port.MunicipioRepository;
import com.agua.admin.localidades.infrastructure.entity.MunicipioEntity;
import com.agua.admin.localidades.infrastructure.mapper.MunicipioMapper;
import com.agua.admin.localidades.infrastructure.repository.MunicipioJpaRepository;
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
public class MunicipioPersistenceAdapter implements MunicipioRepository {
  private final MunicipioJpaRepository repository;
  private final EntityManager em;

  public MunicipioPersistenceAdapter(MunicipioJpaRepository repository, EntityManager em) {
    this.repository = repository;
    this.em = em;
  }

  public Municipio guardar(Municipio modelo) {
    var e =
        modelo.id() == null
            ? new MunicipioEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("Municipio no encontrado"));
    MunicipioMapper.copiar(modelo, e, em);
    try {
      return MunicipioMapper.aDominio(repository.saveAndFlush(e));
    } catch (DataIntegrityViolationException ex) {
      throw new ConflictoRecursoException(
          "Nombre duplicado o referencia incompatible en municipio");
    }
  }

  @Transactional(readOnly = true)
  public Optional<Municipio> buscarPorId(Long id) {
    return repository.findById(id).map(MunicipioMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public boolean existeNombre(String nombre, Long departamentoId, Long excluirId) {
    return repository.contarNombre(nombre, excluirId, departamentoId) > 0;
  }

  @Transactional(readOnly = true)
  public Pagina<Municipio> listar(Long departamentoId, String nombre, Paginacion paginacion) {
    Specification<MunicipioEntity> spec =
        (root, query, cb) -> {
          var criterios = new ArrayList<Predicate>();
          if (departamentoId != null)
            criterios.add(cb.equal(root.get("departamento").get("id"), departamentoId));
          if (nombre != null)
            criterios.add(cb.like(root.get("nombre"), ConsultasCatalogo.patron(nombre), '!'));
          return cb.and(criterios.toArray(Predicate[]::new));
        };
    return ConsultasCatalogo.map(
        repository.findAll(spec, ConsultasCatalogo.paginacion(paginacion)),
        paginacion,
        MunicipioMapper::aDominio);
  }
}
