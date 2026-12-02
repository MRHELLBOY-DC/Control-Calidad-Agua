package com.agua.admin.publicaciones.application.service;

import com.agua.admin.publicaciones.application.usecase.*;
import com.agua.admin.publicaciones.domain.model.*;
import com.agua.admin.publicaciones.domain.model.AccionPublicacion.Tipo;
import com.agua.admin.publicaciones.domain.port.PublicacionRepository;
import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.RecursoNoEncontradoException;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.Paginacion;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PublicarMuestreoService implements PublicarMuestreo, GestionarPublicaciones {
  private final PublicacionRepository publicaciones;
  private final UsuarioRepository usuarios;
  private final Clock clock;

  public PublicarMuestreoService(
      PublicacionRepository publicaciones, UsuarioRepository usuarios, Clock clock) {
    this.publicaciones = publicaciones;
    this.usuarios = usuarios;
    this.clock = clock;
  }

  private LocalDateTime ahora() {
    return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
  }

  private Usuario admin(Long id) {
    var u =
        usuarios
            .buscarPorId(id)
            .orElseThrow(
                () ->
                    new com.agua.admin.muestreos.domain.exception
                        .AccesoMuestreoDenegadoException());
    if (u.rol() != Rol.ADMINISTRADOR || u.estado() != EstadoUsuario.ACTIVO)
      throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
    return u;
  }

  private Publicacion buscar(Long id) {
    com.agua.admin.shared.domain.valueobject.Validaciones.referencia(id);
    return publicaciones
        .buscarPorId(id)
        .orElseThrow(() -> new RecursoNoEncontradoException("Publicacion no encontrada"));
  }

  public Publicacion ejecutar(Long muestreo, Long actor, String titulo, String articulo) {
    return publicar(actor, muestreo, titulo, articulo);
  }

  public Publicacion publicar(Long actor, Long muestreo, String titulo, String articulo) {
    return publicaciones.guardar(
        Publicacion.crear(muestreo, titulo, articulo, admin(actor), ahora()));
  }

  public Publicacion editar(Long actor, Long id, String titulo, String articulo) {
    var u = admin(actor);
    return publicaciones.actualizar(
        buscar(id).editar(titulo, articulo, u, ahora()), actor, Tipo.EDITAR);
  }

  public Publicacion retirar(Long actor, Long id) {
    var u = admin(actor);
    return publicaciones.actualizar(buscar(id).retirar(u, ahora()), actor, Tipo.RETIRAR);
  }

  public Publicacion republicar(Long actor, Long id) {
    var u = admin(actor);
    return publicaciones.actualizar(buscar(id).republicar(u, ahora()), actor, Tipo.REPUBLICAR);
  }

  @Transactional(readOnly = true)
  public Publicacion obtener(Long actor, Long id) {
    admin(actor);
    return buscar(id);
  }

  @Transactional(readOnly = true)
  public List<AccionPublicacion> acciones(Long actor, Long id) {
    admin(actor);
    buscar(id);
    return publicaciones.acciones(id);
  }

  @Transactional(readOnly = true)
  public Pagina<Publicacion> listar(Long actor, FiltroPublicaciones f, Paginacion p) {
    admin(actor);
    return publicaciones.listar(f, p);
  }

  @Transactional(readOnly = true)
  public Pagina<MuestreoPendiente> pendientes(Long actor, Paginacion p) {
    admin(actor);
    return publicaciones.pendientes(p);
  }
}
