package com.agua.admin.archivos.infrastructure.persistence;

import com.agua.admin.archivos.domain.port.ImagenPrincipalRepository;
import com.agua.admin.archivos.infrastructure.entity.ImagenPrincipalEntity;
import com.agua.admin.archivos.infrastructure.repository.ImagenPrincipalJpaRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional
public class ImagenPrincipalPersistenceAdapter implements ImagenPrincipalRepository {
  private final ImagenPrincipalJpaRepository repo;

  public ImagenPrincipalPersistenceAdapter(ImagenPrincipalJpaRepository repo) {
    this.repo = repo;
  }

  @Transactional(readOnly = true)
  public Optional<Long> buscar(Long id) {
    return repo.findById(id).map(e -> e.archivoId);
  }

  public void seleccionar(Long cuerpo, Long archivo) {
    if (archivo == null) {
      repo.deleteById(cuerpo);
      repo.flush();
      return;
    }
    var e = new ImagenPrincipalEntity();
    e.cuerpoId = cuerpo;
    e.archivoId = archivo;
    repo.saveAndFlush(e);
  }
}
