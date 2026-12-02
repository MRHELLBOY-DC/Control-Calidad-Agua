package com.agua.files.archivos.infrastructure.configuration;

import com.agua.files.archivos.application.service.GestionarArchivosService;
import com.agua.files.archivos.application.usecase.GestionarArchivos;
import com.agua.files.archivos.domain.port.*;
import com.agua.files.archivos.infrastructure.persistence.MetadatosJson;
import com.agua.files.archivos.infrastructure.storage.*;
import java.nio.file.Path;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.*;

@Configuration
@EnableScheduling
public class ArchivosConfiguration {
  @Bean
  AlmacenLocal almacen(@Value("${app.files.storage-path}") String ruta) {
    return new AlmacenLocal(Path.of(ruta), new MetadatosJson());
  }

  @Bean
  InspectorContenido inspector(@Value("${app.files.max-image-pixels}") long pixels) {
    return new InspectorMultimedia(pixels);
  }

  @Bean
  GestionarArchivos gestionar(
      AlmacenArchivos almacen,
      InspectorContenido inspector,
      @Value("${app.files.max-image-bytes}") long maxImagen,
      @Value("${app.files.max-video-bytes}") long maxVideo) {
    if (maxImagen <= 0 || maxVideo <= 0)
      throw new IllegalStateException("Limites de archivo invalidos");
    return new GestionarArchivosService(almacen, inspector, Clock.systemUTC(), maxImagen, maxVideo);
  }

  @Bean
  Limpieza limpieza(AlmacenLocal almacen) {
    return new Limpieza(almacen);
  }

  public static class Limpieza {
    private final AlmacenLocal almacen;

    Limpieza(AlmacenLocal almacen) {
      this.almacen = almacen;
    }

    @Scheduled(fixedDelayString = "${app.files.cleanup-ms:60000}")
    public void ejecutar() {
      almacen.limpiarPapelera();
    }
  }
}
