package com.agua.admin.reportes.application.service;

import com.agua.admin.reportes.application.usecase.ConsultarReportes;
import com.agua.admin.reportes.domain.model.LecturasReportes.*;
import com.agua.admin.reportes.domain.port.ReportesRepository;
import com.agua.admin.shared.domain.model.Pagina;
import com.agua.admin.shared.domain.valueobject.*;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarReportesService implements ConsultarReportes {
  private final ReportesRepository repo;
  private final UsuarioRepository usuarios;

  public ConsultarReportesService(ReportesRepository repo, UsuarioRepository usuarios) {
    this.repo = repo;
    this.usuarios = usuarios;
  }

  private void admin(Long id) {
    var u =
        usuarios
            .buscarPorId(id)
            .orElseThrow(
                () ->
                    new com.agua.admin.muestreos.domain.exception
                        .AccesoMuestreoDenegadoException());
    if (u.rol() != Rol.ADMINISTRADOR || u.estado() != EstadoUsuario.ACTIVO)
      throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
  }

  public Pagina<Territorial> territorios(Long a, boolean cuerpos, FiltroLectura f, Paginacion p) {
    admin(a);
    return repo.territorios(cuerpos, f, p);
  }

  public Territorial comunidad(Long a, Long id, FiltroLectura f) {
    admin(a);
    com.agua.admin.shared.domain.valueobject.Validaciones.referencia(id);
    return repo.comunidad(id, f)
        .orElseThrow(
            () ->
                new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
                    "Comunidad no encontrada"));
  }

  public Pagina<Medicion> mediciones(Long a, boolean caudal, FiltroLectura f, Paginacion p) {
    admin(a);
    return repo.mediciones(caudal, f, p);
  }

  public Pagina<Salida> salidas(Long a, FiltroLectura f, Paginacion p) {
    admin(a);
    return repo.salidas(f, p);
  }

  public Pagina<Tecnico> tecnicos(Long a, FiltroLectura f, Paginacion p) {
    admin(a);
    return repo.tecnicos(f, p);
  }
}
