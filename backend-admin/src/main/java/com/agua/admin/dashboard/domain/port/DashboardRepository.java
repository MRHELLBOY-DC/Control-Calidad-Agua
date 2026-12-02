package com.agua.admin.dashboard.domain.port;

import com.agua.admin.dashboard.domain.model.ResumenesDashboard.*;
import java.time.LocalDate;

public interface DashboardRepository {
  Administrador administrador(LocalDate hoy);

  Tecnico tecnico(Long id, LocalDate hoy);
}
