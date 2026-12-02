package com.agua.admin.publicaciones.domain.port;

import com.agua.admin.publicaciones.domain.model.Publicacion;
import java.util.Optional;

public interface PublicacionRepository {
  Publicacion guardar(Publicacion modelo);

  Optional<Publicacion> buscarPorId(Long id);

  Publicacion actualizar(
      Publicacion publicacion,
      Long administradorId,
      com.agua.admin.publicaciones.domain.model.AccionPublicacion.Tipo accion);

  java.util.List<com.agua.admin.publicaciones.domain.model.AccionPublicacion> acciones(Long id);

  com.agua.admin.shared.domain.model.Pagina<Publicacion> listar(
      com.agua.admin.publicaciones.domain.valueobject.FiltroPublicaciones filtro,
      com.agua.admin.shared.domain.valueobject.Paginacion pagina);

  com.agua.admin.shared.domain.model.Pagina<
          com.agua.admin.publicaciones.domain.model.MuestreoPendiente>
      pendientes(com.agua.admin.shared.domain.valueobject.Paginacion pagina);
}
