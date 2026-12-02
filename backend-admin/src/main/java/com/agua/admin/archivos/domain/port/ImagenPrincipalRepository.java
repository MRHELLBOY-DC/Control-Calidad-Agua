package com.agua.admin.archivos.domain.port;

import java.util.Optional;

public interface ImagenPrincipalRepository {
  Optional<Long> buscar(Long cuerpoId);

  void seleccionar(Long cuerpoId, Long archivoId);
}
