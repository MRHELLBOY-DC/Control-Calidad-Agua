package com.agua.admin.portalpublico.domain.port;

import com.agua.admin.portalpublico.domain.model.LecturasPublicas.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.util.*;

public interface PortalPublicoRepository {
  Pagina<Localidad> localidades(String tipo, FiltroLectura filtro, Paginacion pagina);

  Pagina<Cuerpo> cuerpos(FiltroLectura filtro, Paginacion pagina, OrdenLectura orden);

  Optional<Cuerpo> cuerpo(Long id);

  Pagina<PublicacionVisible> publicaciones(
      FiltroLectura filtro, Paginacion pagina, OrdenLectura orden);

  Optional<PublicacionVisible> publicacion(Long id);

  Pagina<Historico> historial(
      Long cuerpo, FiltroLectura filtro, Paginacion pagina, OrdenLectura orden);

  List<ArchivoVisible> galeriaCuerpo(Long cuerpo);

  List<ArchivoVisible> evidencias(Long publicacion);

  Estadisticas estadisticas();
}
