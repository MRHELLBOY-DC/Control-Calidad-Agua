package com.agua.admin.dashboard.application.service;

import com.agua.admin.dashboard.application.usecase.ConsultarDashboard;
import com.agua.admin.dashboard.domain.model.ResumenesDashboard.*;
import com.agua.admin.dashboard.domain.port.DashboardRepository;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ConsultarDashboardService implements ConsultarDashboard {
  private final DashboardRepository repo;
  private final UsuarioRepository usuarios;
  private final Clock clock;

  public ConsultarDashboardService(
      DashboardRepository repo, UsuarioRepository usuarios, Clock clock) {
    this.repo = repo;
    this.usuarios = usuarios;
    this.clock = clock;
  }

  private void actor(Long id, Rol rol) {
    var u =
        usuarios
            .buscarPorId(id)
            .orElseThrow(
                () ->
                    new com.agua.admin.muestreos.domain.exception
                        .AccesoMuestreoDenegadoException());
    if (u.rol() != rol || u.estado() != EstadoUsuario.ACTIVO)
      throw new com.agua.admin.muestreos.domain.exception.AccesoMuestreoDenegadoException();
  }

  public Administrador administrador(Long a) {
    actor(a, Rol.ADMINISTRADOR);
    return repo.administrador(LocalDate.now(clock));
  }

  public Tecnico tecnico(Long a) {
    actor(a, Rol.TECNICO);
    return repo.tecnico(a, LocalDate.now(clock));
  }
}
