package com.agua.admin.archivos.domain.port;

import com.agua.admin.archivos.domain.model.OperacionArchivo;
import java.time.LocalDateTime;
import java.util.*;

public interface OperacionArchivoRepository {
  OperacionArchivo guardar(OperacionArchivo operacion);

  Optional<OperacionArchivo> bloquear(UUID id);

  List<UUID> pendientes(LocalDateTime ahora, LocalDateTime abandonadaDesde);
}
