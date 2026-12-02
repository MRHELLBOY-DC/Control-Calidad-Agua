package com.agua.admin.portalpublico.application.service;

import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.portalpublico.application.usecase.GestionarVisibilidadPublica;
import com.agua.admin.portalpublico.domain.port.VisibilidadArchivoRepository;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestionarVisibilidadPublicaService implements GestionarVisibilidadPublica {
  private final UsuarioRepository usuarios;
  private final CuerpoAguaRepository cuerpos;
  private final VisibilidadArchivoRepository repo;

  public GestionarVisibilidadPublicaService(
      UsuarioRepository usuarios, CuerpoAguaRepository cuerpos, VisibilidadArchivoRepository repo) {
    this.usuarios = usuarios;
    this.cuerpos = cuerpos;
    this.repo = repo;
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

  public void configurar(Long actor, Long cuerpo, Long archivo, boolean publico) {
    admin(actor);
    com.agua.admin.shared.domain.valueobject.Validaciones.referencia(archivo);
    cuerpos
        .bloquearPorId(cuerpo)
        .orElseThrow(
            () ->
                new com.agua.admin.shared.domain.exception.RecursoNoEncontradoException(
                    "Cuerpo no encontrado"));
    repo.configurar(actor, cuerpo, archivo, publico);
  }

  @Transactional(readOnly = true)
  public Set<Long> publicos(Long actor, Long cuerpo) {
    admin(actor);
    return repo.publicos(cuerpo);
  }
}
