package com.agua.admin.dashboard.application.usecase;

import com.agua.admin.dashboard.domain.model.ResumenesDashboard.*;

public interface ConsultarDashboard {
  Administrador administrador(Long actor);

  Tecnico tecnico(Long actor);
}
