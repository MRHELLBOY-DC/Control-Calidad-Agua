package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.archivos.domain.exception.ServicioArchivosException;
import com.agua.admin.archivos.infrastructure.client.FileServiceRestClient;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

class FileServiceRestClientTest {
  HttpServer server;
  FileServiceRestClient client;
  UUID id;
  String key;
  AtomicInteger calls;

  @BeforeEach
  void init() throws Exception {
    id = UUID.randomUUID();
    key = UUID.randomUUID().toString();
    calls = new AtomicInteger();
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.start();
    var factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(Duration.ofMillis(200)).build());
    factory.setReadTimeout(Duration.ofMillis(500));
    client =
        new FileServiceRestClient(
            RestClient.builder()
                .baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .defaultHeader("X-Service-Key", key)
                .requestFactory(factory)
                .build());
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void uploadUsaCredencialYClaveIdempotenteSinBearer() throws Exception {
    server.createContext(
        "/api/files",
        e -> {
          calls.incrementAndGet();
          assertEquals(key, e.getRequestHeaders().getFirst("X-Service-Key"));
          assertNull(e.getRequestHeaders().getFirst("Authorization"));
          assertEquals(id.toString(), e.getRequestHeaders().getFirst("Idempotency-Key"));
          assertTrue(
              new String(e.getRequestBody().readAllBytes()).contains("filename=\"rio.png\""));
          String json =
              "{\"id\":\""
                  + id
                  + "\",\"nombreOriginal\":\"rio.png\",\"tipoMime\":\"image/png\",\"tamano\":3,\"responsableId\":2,\"fechaCreacion\":\"2026-11-29T14:00:00Z\"}";
          byte[] b = json.getBytes();
          e.getResponseHeaders().add("Content-Type", "application/json");
          e.sendResponseHeaders(201, b.length);
          e.getResponseBody().write(b);
          e.close();
        });
    assertEquals(
        id,
        client
            .subir(id, 2L, "rio.png", "image/png", 3, new ByteArrayInputStream(new byte[3]))
            .id());
    assertEquals(1, calls.get());
  }

  @Test
  void noReintentaUploadFallido() {
    server.createContext(
        "/api/files",
        e -> {
          calls.incrementAndGet();
          e.getRequestBody().readAllBytes();
          e.sendResponseHeaders(503, -1);
          e.close();
        });
    assertThrows(
        ServicioArchivosException.class,
        () ->
            client.subir(id, 2L, "rio.png", "image/png", 3, new ByteArrayInputStream(new byte[3])));
    assertEquals(1, calls.get());
  }

  @Test
  void caidaDeConexionSeConvierteEn503() {
    server.stop(0);
    assertEquals(
        503, assertThrows(ServicioArchivosException.class, () -> client.metadata(id)).estado());
  }

  @Test
  void descargaPropagaRangeYContenido() {
    server.createContext(
        "/api/files",
        e -> {
          assertEquals("bytes=0-2", e.getRequestHeaders().getFirst("Range"));
          e.getResponseHeaders().add("Content-Type", "video/mp4");
          e.getResponseHeaders().add("Content-Range", "bytes 0-2/20");
          e.getResponseHeaders().add("X-Interno", "no-propagar");
          e.sendResponseHeaders(206, 3);
          e.getResponseBody().write(new byte[] {1, 2, 3});
          e.close();
        });
    var out = new ByteArrayOutputStream();
    client.contenido(
        id,
        "bytes=0-2",
        false,
        h -> {
          assertEquals(206, h.estado());
          assertFalse(h.cabeceras().containsKey("X-Interno"));
        },
        out);
    assertArrayEquals(new byte[] {1, 2, 3}, out.toByteArray());
  }

  @Test
  void timeoutDeRespuesta() {
    server.createContext(
        "/api/files",
        e -> {
          try {
            Thread.sleep(900);
          } catch (InterruptedException ignored) {
          }
          e.close();
        });
    assertEquals(
        503, assertThrows(ServicioArchivosException.class, () -> client.metadata(id)).estado());
  }
}
