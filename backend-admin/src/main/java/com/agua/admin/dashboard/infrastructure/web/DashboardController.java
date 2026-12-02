package com.agua.admin.dashboard.infrastructure.web;

import com.agua.admin.dashboard.application.usecase.ConsultarDashboard;
import com.agua.admin.dashboard.domain.model.ResumenesDashboard.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class DashboardController {
  private final ConsultarDashboard casos;

  public DashboardController(ConsultarDashboard casos) {
    this.casos = casos;
  }

  @GetMapping("/api/dashboard/resumen")
  @PreAuthorize("hasRole('ADMINISTRADOR')")
  public Administrador administrador(Authentication a) {
    return casos.administrador(Long.valueOf(a.getName()));
  }

  @GetMapping("/api/tecnico/dashboard/resumen")
  @PreAuthorize("hasRole('TECNICO')")
  public Tecnico tecnico(Authentication a) {
    return casos.tecnico(Long.valueOf(a.getName()));
  }
}
