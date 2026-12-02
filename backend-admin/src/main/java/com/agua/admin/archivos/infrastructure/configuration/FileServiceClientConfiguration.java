package com.agua.admin.archivos.infrastructure.configuration;

import com.agua.admin.archivos.domain.exception.ServicioArchivosException;
import com.agua.admin.archivos.domain.model.*;
import com.agua.admin.archivos.domain.port.ServicioArchivosPort;
import com.agua.admin.archivos.infrastructure.client.FileServiceRestClient;
import java.io.*;
import java.net.*;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.*;
import java.util.function.Consumer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class FileServiceClientConfiguration {
  @Bean
  ServicioArchivosPort servicioArchivos(
      @Value("${app.files.enabled:false}") boolean enabled,
      @Value("${app.files.url}") String url,
      @Value("${app.files.service-key:}") String key,
      @Value("${app.files.connect-timeout-ms}") long connect,
      @Value("${app.files.read-timeout-ms}") long read) {
    if (!enabled) return new Deshabilitado();
    var uri = URI.create(url);
    if (!Set.of("http", "https").contains(uri.getScheme())
        || uri.getHost() == null
        || uri.getUserInfo() != null
        || key.length() < 32
        || connect <= 0
        || read <= 0) throw new IllegalStateException("Configuracion file-service invalida");
    var factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connect))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
    factory.setReadTimeout(Duration.ofMillis(read));
    return new FileServiceRestClient(
        RestClient.builder()
            .baseUrl(url)
            .defaultHeader("X-Service-Key", key)
            .requestFactory(factory)
            .build());
  }

  static class Deshabilitado implements ServicioArchivosPort {
    private ServicioArchivosException error() {
      return new ServicioArchivosException(503, "Integracion con file-service deshabilitada");
    }

    public ArchivoRemoto subir(UUID i, Long a, String n, String m, long s, InputStream in) {
      throw error();
    }

    public ArchivoRemoto metadata(UUID i) {
      throw error();
    }

    public void contenido(
        UUID i, String r, boolean d, Consumer<CabecerasContenido> h, OutputStream o) {
      throw error();
    }

    public void eliminar(UUID i) {
      throw error();
    }
  }
}
