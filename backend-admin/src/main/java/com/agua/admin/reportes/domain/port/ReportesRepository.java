package com.agua.admin.reportes.domain.port;

import com.agua.admin.reportes.domain.model.LecturasReportes.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import java.util.Optional;

public interface ReportesRepository {
  Pagina<Territorial> territorios(boolean porCuerpo, FiltroLectura filtro, Paginacion pagina);

  Optional<Territorial> comunidad(Long id, FiltroLectura filtro);

  Pagina<Medicion> mediciones(boolean caudal, FiltroLectura filtro, Paginacion pagina);

  Pagina<Salida> salidas(FiltroLectura filtro, Paginacion pagina);

  Pagina<Tecnico> tecnicos(FiltroLectura filtro, Paginacion pagina);
}
