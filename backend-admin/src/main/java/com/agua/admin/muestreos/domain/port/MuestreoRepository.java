package com.agua.admin.muestreos.domain.port;

import com.agua.admin.muestreos.domain.model.Muestreo;
import java.util.Optional;

public interface MuestreoRepository {
  Muestreo guardar(Muestreo modelo);

  Optional<Muestreo> buscarPorId(Long id);

  java.util.Optional<Muestreo> bloquearPorId(Long id);

  Optional<Muestreo> buscarPropio(Long id, Long tecnicoId);

  com.agua.admin.shared.domain.model.Pagina<Muestreo> listar(
      com.agua.admin.muestreos.domain.valueobject.FiltroMuestreos filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina,
      com.agua.admin.muestreos.domain.valueobject.OrdenMuestreos orden);
}
