package com.agua.admin.archivos.infrastructure.configuration;

import com.agua.admin.archivos.application.usecase.GestionarMultimedia;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;

@Configuration
@EnableScheduling
public class RecuperacionArchivosConfiguration {
  @Bean
  Recuperacion recuperacion(
      GestionarMultimedia servicio, @Value("${app.files.enabled:false}") boolean enabled) {
    return new Recuperacion(servicio, enabled);
  }

  public static class Recuperacion {
    private final GestionarMultimedia servicio;
    private final boolean enabled;

    Recuperacion(GestionarMultimedia servicio, boolean enabled) {
      this.servicio = servicio;
      this.enabled = enabled;
    }

    @Scheduled(
        fixedDelayString = "${app.files.recovery-ms:60000}",
        initialDelayString = "${app.files.recovery-ms:60000}")
    public void ejecutar() {
      if (enabled) servicio.recuperarPendientes();
    }
  }
}
