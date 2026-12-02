package com.agua.admin.archivos.domain.port;

import com.agua.admin.archivos.domain.model.Archivo;
import java.util.Optional;

public interface ArchivoRepository {
  Archivo guardar(Archivo modelo);

  Optional<Archivo> buscarPorId(Long id);

  Optional<Archivo> buscarPorIdentificadorExterno(String id);

  java.util.List<Archivo> buscarPorCuerpos(java.util.Set<Long> cuerposIds);

  void eliminarReferenciaDeCuerpo(Long id, Long cuerpoId);

  java.util.List<Archivo> buscarPorMuestreos(java.util.Set<Long> ids);

  void eliminarReferenciaDeMuestreo(Long id, Long muestreoId);
}
