package com.agua.admin.publicaciones.application.usecase;

import com.agua.admin.publicaciones.domain.model.*;
import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import java.util.List;

public interface GestionarPublicaciones {
  Publicacion publicar(Long actor, Long muestreo, String titulo, String articulo);

  Publicacion editar(Long actor, Long id, String titulo, String articulo);

  Publicacion retirar(Long actor, Long id);

  Publicacion republicar(Long actor, Long id);

  Publicacion obtener(Long actor, Long id);

  List<AccionPublicacion> acciones(Long actor, Long id);

  Pagina<Publicacion> listar(Long actor, FiltroPublicaciones filtro, Paginacion pagina);

  com.agua.admin.shared.domain.model.Pagina<
          com.agua.admin.publicaciones.domain.model.MuestreoPendiente>
      pendientes(Long actor, com.agua.admin.shared.domain.valueobject.Paginacion pagina);
}
