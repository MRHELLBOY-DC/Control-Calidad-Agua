package com.agua.admin.muestreos.domain.port;

import com.agua.admin.muestreos.domain.model.AnalisisCaudal;
import java.util.Optional;

public interface AnalisisCaudalRepository {
  AnalisisCaudal guardar(AnalisisCaudal modelo);

  Optional<AnalisisCaudal> buscarPorId(Long id);

  boolean existePorMuestreo(Long muestreoId);

  Optional<AnalisisCaudal> buscarPorMuestreo(Long id);

  java.util.List<AnalisisCaudal> buscarPorMuestreos(java.util.Set<Long> ids);

  void eliminarPorMuestreo(Long id);
}
