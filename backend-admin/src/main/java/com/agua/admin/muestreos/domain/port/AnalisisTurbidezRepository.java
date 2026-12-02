package com.agua.admin.muestreos.domain.port;

import com.agua.admin.muestreos.domain.model.AnalisisTurbidez;
import java.util.Optional;

public interface AnalisisTurbidezRepository {
  AnalisisTurbidez guardar(AnalisisTurbidez modelo);

  Optional<AnalisisTurbidez> buscarPorId(Long id);

  boolean existePorMuestreo(Long muestreoId);

  Optional<AnalisisTurbidez> buscarPorMuestreo(Long id);

  java.util.List<AnalisisTurbidez> buscarPorMuestreos(java.util.Set<Long> ids);

  void eliminarPorMuestreo(Long id);
}
