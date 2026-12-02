package com.agua.admin.reportes.application.usecase;

import com.agua.admin.reportes.domain.model.LecturasReportes.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;

public interface ConsultarReportes {
  Pagina<Territorial> territorios(
      Long actor, boolean cuerpos, FiltroLectura filtro, Paginacion pagina);

  Territorial comunidad(Long actor, Long id, FiltroLectura filtro);

  Pagina<Medicion> mediciones(Long actor, boolean caudal, FiltroLectura filtro, Paginacion pagina);

  Pagina<Salida> salidas(Long actor, FiltroLectura filtro, Paginacion pagina);

  Pagina<Tecnico> tecnicos(Long actor, FiltroLectura filtro, Paginacion pagina);
}
