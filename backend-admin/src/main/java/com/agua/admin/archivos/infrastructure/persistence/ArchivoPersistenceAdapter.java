package com.agua.admin.archivos.infrastructure.persistence;

import static com.agua.admin.shared.domain.valueobject.Validaciones.*;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.archivos.infrastructure.entity.ArchivoEntity;
import com.agua.admin.archivos.infrastructure.mapper.ArchivoMapper;
import com.agua.admin.archivos.infrastructure.repository.ArchivoJpaRepository;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class ArchivoPersistenceAdapter implements ArchivoRepository {
  private final ArchivoJpaRepository repository;
  private final EntityManager em;
  private final com.agua.admin.muestreos.domain.port.MuestreoRepository muestreos;

  public ArchivoPersistenceAdapter(
      ArchivoJpaRepository repository,
      EntityManager em,
      com.agua.admin.muestreos.domain.port.MuestreoRepository muestreos) {
    this.repository = repository;
    this.em = em;
    this.muestreos = muestreos;
  }

  public Archivo guardar(Archivo modelo) {

    if (modelo.muestreoId() != null) exigirEditable(modelo.muestreoId());
    var e =
        modelo.id() == null
            ? new ArchivoEntity()
            : repository
                .findById(modelo.id())
                .orElseThrow(
                    () ->
                        new com.agua.admin.shared.domain.exception.ReglaNegocioException(
                            "Registro inexistente"));
    if (e.getId() != null) {
      exigir(
          e.isGestionado() == modelo.gestionado(), "No se permite cambiar el origen de un archivo");
      exigir(
          java.util.Objects.equals(
                  e.getMuestreo() == null ? null : e.getMuestreo().getId(), modelo.muestreoId())
              && java.util.Objects.equals(
                  e.getCuerpoAgua() == null ? null : e.getCuerpoAgua().getId(),
                  modelo.cuerpoAguaId()),
          "No se permite reasignar un archivo");
    }
    ArchivoMapper.copiar(modelo, e, em);
    try {
      return ArchivoMapper.aDominio(repository.saveAndFlush(e));
    } catch (org.springframework.dao.DataIntegrityViolationException ex) {
      throw new com.agua.admin.shared.domain.exception.ConflictoRecursoException(
          "El identificador de archivo ya esta asociado o su propietario es incompatible");
    }
  }

  @Transactional(readOnly = true)
  public Optional<Archivo> buscarPorId(Long id) {
    return repository.findById(id).map(ArchivoMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public Optional<Archivo> buscarPorIdentificadorExterno(String id) {
    return repository.findByArchivoExternoId(id).map(ArchivoMapper::aDominio);
  }

  @Transactional(readOnly = true)
  public java.util.List<Archivo> buscarPorCuerpos(java.util.Set<Long> ids) {
    return ids.isEmpty()
        ? java.util.List.of()
        : repository.findByCuerpoAguaIdInOrderByIdAsc(ids).stream()
            .map(ArchivoMapper::aDominio)
            .toList();
  }

  public void eliminarReferenciaDeCuerpo(Long id, Long cuerpoId) {
    if (repository.eliminarDeCuerpo(id, cuerpoId) != 1)
      throw new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
          "Referencia de archivo no encontrada en el cuerpo de agua");
  }

  private void exigirEditable(Long id) {
    muestreos.bloquearPorId(id).orElseThrow().estado().exigirEditable();
  }

  @Transactional(readOnly = true)
  public java.util.List<Archivo> buscarPorMuestreos(java.util.Set<Long> ids) {
    return ids.isEmpty()
        ? java.util.List.of()
        : repository.findByMuestreoIdInOrderByIdAsc(ids).stream()
            .map(ArchivoMapper::aDominio)
            .toList();
  }

  public void eliminarReferenciaDeMuestreo(Long id, Long muestreoId) {
    exigirEditable(muestreoId);
    var e = repository.findById(id).orElseThrow();
    exigir(
        e.getMuestreo() != null && e.getMuestreo().getId().equals(muestreoId),
        "Referencia de otro propietario");
    repository.delete(e);
    repository.flush();
  }
}
