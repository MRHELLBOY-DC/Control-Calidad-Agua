package com.agua.admin.muestreos.domain.port;

import com.agua.admin.muestreos.domain.model.Muestreo;
import java.util.List;

/** Consulta exclusiva del portal: nunca devuelve borradores ni pendientes. */
public interface MuestreoPublicoRepository {
  List<Muestreo> buscarPublicados();
}
