package com.agua.admin.portalpublico.application.usecase;

import com.agua.admin.archivos.domain.model.CabecerasContenido;
import com.agua.admin.portalpublico.domain.model.LecturasPublicas.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.io.OutputStream;
import java.util.*;
import java.util.function.Consumer;

public interface ConsultarPortalPublico {
  Pagina<Localidad> localidades(String tipo, FiltroLectura filtro, Paginacion pagina);

  Pagina<Cuerpo> cuerpos(FiltroLectura filtro, Paginacion pagina, OrdenLectura orden);

  Cuerpo cuerpo(Long id);

  Pagina<PublicacionVisible> publicaciones(
      FiltroLectura filtro, Paginacion pagina, OrdenLectura orden);

  PublicacionVisible publicacion(Long id);

  Pagina<Historico> historial(
      Long cuerpo, FiltroLectura filtro, Paginacion pagina, OrdenLectura orden);

  List<ArchivoVisible> galeria(Long cuerpo);

  List<ArchivoVisible> evidencias(Long publicacion);

  Estadisticas estadisticas();

  void contenido(
      boolean evidencia,
      Long recurso,
      Long archivo,
      String range,
      boolean descargar,
      Consumer<CabecerasContenido> headers,
      OutputStream salida);

  DetallePublicacion detallePublicacion(Long id);

  DetalleCuerpo detalleCuerpo(Long id);
}
