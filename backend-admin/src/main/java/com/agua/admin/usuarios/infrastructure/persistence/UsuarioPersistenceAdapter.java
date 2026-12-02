package com.agua.admin.usuarios.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.CorreoElectronico;
import com.agua.admin.usuarios.infrastructure.entity.UsuarioEntity;
import com.agua.admin.usuarios.infrastructure.mapper.UsuarioMapper;
import com.agua.admin.usuarios.infrastructure.repository.UsuarioJpaRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class UsuarioPersistenceAdapter implements UsuarioRepository {
  private final UsuarioJpaRepository repository;
  private final EntityManager em;

  public UsuarioPersistenceAdapter(UsuarioJpaRepository repository, EntityManager em) {
    this.repository = repository;
    this.em = em;
  }

  public Usuario guardar(Usuario modelo) {
    var duplicado =
        em.createQuery("select u.id from UsuarioEntity u where u.correo=:correo", Long.class)
            .setParameter("correo", modelo.correo().valor())
            .getResultList();
    if (!duplicado.isEmpty() && !duplicado.getFirst().equals(modelo.id()))
      throw new com.agua.admin.usuarios.domain.exception.ConflictoUsuarioException(
          "Correo ya registrado");
    var e =
        modelo.id() == null
            ? new UsuarioEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(
                    () ->
                        new com.agua.admin.shared.domain.exception.ReglaNegocioException(
                            "Registro inexistente"));
    UsuarioMapper.copiar(modelo, e, em);
    try {
      return UsuarioMapper.aDominio(repository.saveAndFlush(e));
    } catch (org.springframework.dao.DataIntegrityViolationException ex) {
      throw new com.agua.admin.usuarios.domain.exception.ConflictoUsuarioException(
          "Correo duplicado o cambio de rol incompatible con referencias historicas");
    }
  }

  @Transactional(readOnly = true)
  public Optional<Usuario> buscarPorId(Long id) {
    return repository.findById(id).map(UsuarioMapper::aDominio);
  }

  public Optional<Usuario> buscarPorCorreo(CorreoElectronico correo) {
    return repository.findByCorreo(correo.valor()).map(UsuarioMapper::aDominio);
  }

  public Optional<Usuario> bloquearPorCorreo(CorreoElectronico correo) {
    return repository.bloquearPorCorreo(correo.valor()).map(UsuarioMapper::aDominio);
  }

  public Optional<Usuario> bloquearPorId(Long id) {
    return repository.bloquearPorId(id).map(UsuarioMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public com.agua.admin.usuarios.domain.model.PaginaUsuarios listar(int pagina, int tamano) {
    var resultado =
        repository.findAll(
            org.springframework.data.domain.PageRequest.of(
                pagina, tamano, org.springframework.data.domain.Sort.by("id")));
    return new com.agua.admin.usuarios.domain.model.PaginaUsuarios(
        resultado.getContent().stream().map(UsuarioMapper::aDominio).toList(),
        pagina,
        tamano,
        resultado.getTotalElements());
  }

  public long contar() {
    return repository.count();
  }

  public boolean existeCorreo(CorreoElectronico correo) {
    return repository.existsByCorreo(correo.valor());
  }

  @Transactional(readOnly = true)
  public java.util.List<Usuario> buscarPorIds(java.util.Set<Long> ids) {
    return ids.isEmpty()
        ? java.util.List.of()
        : repository.findAllById(ids).stream().map(UsuarioMapper::aDominio).toList();
  }
}
