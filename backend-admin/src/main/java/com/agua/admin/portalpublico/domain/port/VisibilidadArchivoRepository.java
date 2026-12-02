package com.agua.admin.portalpublico.domain.port;

import java.util.Optional;
import java.util.UUID;

public interface VisibilidadArchivoRepository {
  void configurar(Long actor, Long cuerpo, Long archivo, boolean publico);

  boolean esPublico(Long cuerpo, Long archivo);

  Optional<UUID> contenidoCuerpo(Long cuerpo, Long archivo);

  Optional<UUID> contenidoPublicacion(Long publicacion, Long archivo);

  java.util.Set<Long> publicos(Long cuerpo);
}
