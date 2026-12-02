package com.agua.files;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

class FileServiceApplicationTests {
  @TempDir static Path root;
  static ConfigurableApplicationContext context;
  static MockMvc mvc;
  static String key = UUID.randomUUID().toString() + UUID.randomUUID();
  static JsonMapper json = JsonMapper.builder().build();

  @BeforeAll
  static void iniciar() {
    context =
        new SpringApplicationBuilder(FileServiceApplication.class)
            .run(
                "--server.port=0",
                "--app.files.storage-path=" + root,
                "--app.files.service-key=" + key);
    mvc =
        MockMvcBuilders.webAppContextSetup((WebApplicationContext) context)
            .apply(springSecurity())
            .build();
  }

  @AfterAll
  static void cerrar() {
    if (context != null) context.close();
  }

  @Test
  void contextLoads() {
    assertNotNull(
        context.getBean(com.agua.files.archivos.application.usecase.GestionarArchivos.class));
  }

  String cargar(String ext, String mime) throws Exception {
    var r =
        mvc.perform(
                multipart("/api/files")
                    .file(
                        new MockMultipartFile(
                            "file", "rio." + ext, mime, AlmacenArchivosTest.bytes(ext)))
                    .header("X-Service-Key", key)
                    .header("X-Upload-User", "2"))
            .andReturn()
            .getResponse();
    assertEquals(201, r.getStatus(), r.getContentAsString());
    return json.readTree(r.getContentAsString()).get("id").asString();
  }

  @Test
  void requiereCredencialInterna() throws Exception {
    var r =
        mvc.perform(get("/api/files/" + UUID.randomUUID() + "/metadata")).andReturn().getResponse();
    assertEquals(401, r.getStatus());
    assertEquals(
        401,
        mvc.perform(
                get("/api/files/" + UUID.randomUUID() + "/metadata")
                    .header("X-Service-Key", "incorrecta"))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void healthInternoSinDetalles() throws Exception {
    assertEquals(200, mvc.perform(get("/actuator/health")).andReturn().getResponse().getStatus());
  }

  @Test
  void cargaConsultaYDescargaSinRutasFisicas() throws Exception {
    String id = cargar("png", "image/png");
    var r =
        mvc.perform(get("/api/files/" + id + "/metadata").header("X-Service-Key", key))
            .andReturn()
            .getResponse();
    assertEquals(200, r.getStatus());
    assertFalse(r.getContentAsString().contains("rutaInterna"));
    assertFalse(r.getContentAsString().contains("nombreInterno"));
    var content =
        mvc.perform(get("/api/files/" + id + "/download").header("X-Service-Key", key))
            .andReturn()
            .getResponse();
    assertEquals(200, content.getStatus());
    assertTrue(content.getHeader("Content-Disposition").startsWith("attachment"));
    assertArrayEquals(AlmacenArchivosTest.bytes("png"), content.getContentAsByteArray());
  }

  @Test
  void rangeDeVideoYRangeInvalido() throws Exception {
    String id = cargar("mp4", "video/mp4");
    var r =
        mvc.perform(
                get("/api/files/" + id + "/content")
                    .header("X-Service-Key", key)
                    .header("Range", "bytes=0-15"))
            .andReturn()
            .getResponse();
    assertEquals(206, r.getStatus());
    assertEquals(16, r.getContentAsByteArray().length);
    assertArrayEquals(
        Arrays.copyOf(AlmacenArchivosTest.bytes("mp4"), 16), r.getContentAsByteArray());
    assertEquals(
        416,
        mvc.perform(
                get("/api/files/" + id + "/content")
                    .header("X-Service-Key", key)
                    .header("Range", "bytes=999999-1000000"))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void eliminarAutorizadoYArchivoInexistente() throws Exception {
    String id = cargar("webm", "video/webm");
    assertEquals(
        204,
        mvc.perform(delete("/api/files/" + id).header("X-Service-Key", key))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        404,
        mvc.perform(get("/api/files/" + id + "/metadata").header("X-Service-Key", key))
            .andReturn()
            .getResponse()
            .getStatus());
  }
}
