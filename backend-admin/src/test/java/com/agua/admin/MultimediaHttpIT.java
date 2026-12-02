package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.agua.admin.usuarios.application.usecase.RegistrarUsuario;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.*;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.*;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** JWT firmado, endpoints, JPA y MySQL real; cada prueba revierte sus propias filas. */
class MultimediaHttpIT {
  static ConfigurableApplicationContext context;
  static MockMvc mvc;
  static final JsonMapper json = JsonMapper.builder().build();
  static final String PASSWORD = "Password-salidas-123";
  PlatformTransactionManager tm;
  TransactionStatus tx;
  Usuario admin, t1, t2;
  String a, j1, j2;
  long d1, d2, m1, m2, c1, c2, b1, b2, b3;

  @BeforeAll
  static void iniciar() {
    context =
        new SpringApplicationBuilder(BackendAdminApplication.class, RemoteConfiguration.class)
            .web(WebApplicationType.SERVLET)
            .run("--server.port=0", "--app.jwt.secret=" + TestJwtSecret.VALUE);
    mvc =
        MockMvcBuilders.webAppContextSetup((WebApplicationContext) context)
            .apply(springSecurity())
            .build();
  }

  @AfterAll
  static void cerrar() {
    if (context != null) context.close();
  }

  @BeforeEach
  void preparar() throws Exception {
    tm = context.getBean(PlatformTransactionManager.class);
    tx = tm.getTransaction(new DefaultTransactionDefinition());
    String s = UUID.randomUUID().toString();
    var r = context.getBean(RegistrarUsuario.class);
    admin =
        r.ejecutar(
            "Ana", "Perez", "a-" + s + "@agua.test", PASSWORD.toCharArray(), Rol.ADMINISTRADOR);
    t1 = r.ejecutar("Luis", "Uno", "t1-" + s + "@agua.test", PASSWORD.toCharArray(), Rol.TECNICO);
    t2 = r.ejecutar("Rosa", "Dos", "t2-" + s + "@agua.test", PASSWORD.toCharArray(), Rol.TECNICO);
    a = login(admin);
    j1 = login(t1);
    j2 = login(t2);
    d1 =
        call("POST", "/api/departamentos", Map.of("nombre", "D uno " + s), a, 201)
            .get("id")
            .asLong();
    d2 =
        call("POST", "/api/departamentos", Map.of("nombre", "D dos " + s), a, 201)
            .get("id")
            .asLong();
    m1 =
        call(
                "POST",
                "/api/municipios",
                Map.of("nombre", "M uno " + s, "departamentoId", d1),
                a,
                201)
            .get("id")
            .asLong();
    m2 =
        call(
                "POST",
                "/api/municipios",
                Map.of("nombre", "M dos " + s, "departamentoId", d2),
                a,
                201)
            .get("id")
            .asLong();
    c1 =
        call("POST", "/api/comunidades", Map.of("nombre", "C uno " + s, "municipioId", m1), a, 201)
            .get("id")
            .asLong();
    c2 =
        call("POST", "/api/comunidades", Map.of("nombre", "C dos " + s, "municipioId", m2), a, 201)
            .get("id")
            .asLong();
    b1 = body("Rio uno " + s, c1);
    b2 = body("Rio dos " + s, c1);
    b3 = body("Rio tres " + s, c2);
    sid = salida(List.of(t1.id(), t2.id()), List.of(b1));
    mid =
        call(
                "POST",
                "/api/tecnico/muestreos",
                Map.of(
                    "salidaCampoId",
                    sid,
                    "cuerpoAguaId",
                    b1,
                    "fechaMuestreo",
                    "2026-12-05T10:30:00"),
                j1,
                201)
            .get("id")
            .asLong();
    tm.commit(tx);
    tx = null;
    remote = context.getBean(FakeRemote.class);
    remote.reset();
  }

  @AfterEach
  void revertir() {
    if (tx != null && !tx.isCompleted()) tm.rollback(tx);
    if (sid == 0) return;
    var sql = context.getBean(JdbcTemplate.class);
    new org.springframework.transaction.support.TransactionTemplate(tm)
        .executeWithoutResult(
            s -> {
              sql.update(
                  "UPDATE muestreos SET estado='OBSERVADO' WHERE id=? AND"
                      + " estado='PENDIENTE_REVISION'",
                  mid);
              sql.update(
                  "DELETE FROM archivos WHERE cuerpo_agua_id IN (?,?,?) OR muestreo_id=?",
                  b1,
                  b2,
                  b3,
                  mid);
              sql.update(
                  "DELETE FROM operaciones_archivo WHERE actor_id IN (?,?,?)",
                  admin.id(),
                  t1.id(),
                  t2.id());
              sql.update("DELETE FROM analisis_turbidez WHERE muestreo_id=?", mid);
              sql.update("DELETE FROM analisis_caudal WHERE muestreo_id=?", mid);
              sql.update("DELETE FROM muestreos WHERE id=?", mid);
              sql.update("DELETE FROM salida_tecnicos WHERE salida_id=?", sid);
              sql.update("DELETE FROM salida_cuerpos_agua WHERE salida_id=?", sid);
              sql.update("DELETE FROM salidas_campo WHERE id=?", sid);
              sql.update("DELETE FROM cuerpos_agua WHERE id IN (?,?,?)", b1, b2, b3);
              sql.update("DELETE FROM comunidades WHERE id IN (?,?)", c1, c2);
              sql.update("DELETE FROM municipios WHERE id IN (?,?)", m1, m2);
              sql.update("DELETE FROM departamentos WHERE id IN (?,?)", d1, d2);
              sql.update("DELETE FROM usuarios WHERE id IN (?,?,?)", admin.id(), t1.id(), t2.id());
            });
  }

  String login(Usuario u) throws Exception {
    return call(
            "POST",
            "/api/auth/login",
            Map.of("email", u.correo().valor(), "password", PASSWORD),
            null,
            200)
        .get("accessToken")
        .asString();
  }

  long body(String n, long c) throws Exception {
    return call(
            "POST",
            "/api/cuerpos-agua",
            Map.of(
                "nombre",
                n,
                "descripcion",
                "Agua",
                "tipo",
                "RIO",
                "latitud",
                -17,
                "longitud",
                -63,
                "comunidadId",
                c),
            a,
            201)
        .get("id")
        .asLong();
  }

  JsonNode call(String method, String path, Object payload, String token, int status)
      throws Exception {
    var req =
        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(
                HttpMethod.valueOf(method), java.net.URI.create(path))
            .contentType(MediaType.APPLICATION_JSON);
    if (payload != null) req.content(json.writeValueAsString(payload));
    if (token != null) req.header("Authorization", "Bearer " + token);
    var response = mvc.perform(req).andReturn().getResponse();
    String text = response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    assertEquals(status, response.getStatus(), method + " " + path + ": " + text);
    return text.isBlank() ? null : json.readTree(text);
  }

  Map<String, Object> plan(List<Long> tech, List<Long> bodies) {
    return new HashMap<>(
        Map.of(
            "descripcion",
            "Salida de prueba",
            "fechaInicio",
            "2026-12-05",
            "fechaFin",
            "2026-12-08",
            "tecnicosIds",
            tech,
            "cuerposAguaIds",
            bodies));
  }

  long salida(List<Long> tech, List<Long> bodies) throws Exception {
    return call("POST", "/api/salidas-campo", plan(tech, bodies), a, 201).get("id").asLong();
  }

  void estado(long id, String e, int expected) throws Exception {
    call("PATCH", "/api/salidas-campo/" + id + "/estado", Map.of("estado", e), a, expected);
  }

  long total(String query, String token) throws Exception {
    return call("GET", query, null, token, 200).get("totalElements").asLong();
  }

  long sid, mid;
  FakeRemote remote;

  @org.springframework.boot.test.context.TestConfiguration(proxyBeanMethods = false)
  static class RemoteConfiguration {
    @org.springframework.context.annotation.Bean
    @org.springframework.context.annotation.Primary
    FakeRemote fakeRemote() {
      return new FakeRemote();
    }
  }

  static class FakeRemote implements com.agua.admin.archivos.domain.port.ServicioArchivosPort {
    final Map<UUID, byte[]> files = new java.util.concurrent.ConcurrentHashMap<>();
    boolean deleteDown, uploadTimeout;
    Runnable afterUpload;

    void reset() {
      files.clear();
      deleteDown = false;
      uploadTimeout = false;
      afterUpload = null;
    }

    public com.agua.admin.archivos.domain.model.ArchivoRemoto subir(
        UUID id, Long actor, String name, String mime, long size, java.io.InputStream in) {
      try {
        files.put(id, in.readAllBytes());
      } catch (java.io.IOException e) {
        throw new RuntimeException(e);
      }
      if (afterUpload != null) afterUpload.run();
      if (uploadTimeout)
        throw new com.agua.admin.archivos.domain.exception.ServicioArchivosException(
            503, "Timeout");
      return new com.agua.admin.archivos.domain.model.ArchivoRemoto(
          id, name, mime, size, actor, java.time.Instant.now());
    }

    public com.agua.admin.archivos.domain.model.ArchivoRemoto metadata(UUID id) {
      throw new UnsupportedOperationException();
    }

    public void eliminar(UUID id) {
      if (deleteDown)
        throw new com.agua.admin.archivos.domain.exception.ServicioArchivosException(
            503, "Sin servicio");
      files.remove(id);
    }

    public void contenido(
        UUID id,
        String range,
        boolean descargar,
        java.util.function.Consumer<com.agua.admin.archivos.domain.model.CabecerasContenido> h,
        java.io.OutputStream out) {
      byte[] b = files.get(id);
      if (b == null)
        throw new com.agua.admin.archivos.domain.exception.ServicioArchivosException(
            502, "Sin binario");
      h.accept(
          new com.agua.admin.archivos.domain.model.CabecerasContenido(
              200,
              Map.of("Content-Type", "image/png", "Content-Length", Integer.toString(b.length))));
      try {
        out.write(b);
      } catch (java.io.IOException e) {
        throw new RuntimeException(e);
      }
    }
  }

  JsonNode upload(String path, String token, int status) throws Exception {
    var response =
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(path)
                    .file(
                        new org.springframework.mock.web.MockMultipartFile(
                            "file", "rio.png", "image/png", new byte[] {1, 2, 3}))
                    .header("Authorization", "Bearer " + token))
            .andReturn()
            .getResponse();
    assertEquals(
        status,
        response.getStatus(),
        response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    return json.readTree(response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
  }

  @Test
  void cuerpoCargaGaleriaPrincipalDescargaYBorrado() throws Exception {
    var file = upload("/api/cuerpos-agua/" + b1 + "/archivos", a, 201);
    long id = file.get("id").asLong();
    assertTrue(file.get("gestionado").asBoolean());
    call("PATCH", "/api/cuerpos-agua/" + b1 + "/imagen-principal", Map.of("archivoId", id), a, 204);
    var gallery = call("GET", "/api/cuerpos-agua/" + b1 + "/archivos", null, a, 200);
    assertEquals(id, gallery.get("imagenPrincipalId").asLong());
    assertEquals(1, gallery.get("archivos").size());
    var content =
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                        "/api/cuerpos-agua/" + b1 + "/archivos/" + id + "/contenido")
                    .header("Authorization", "Bearer " + a))
            .andReturn()
            .getResponse();
    assertEquals(200, content.getStatus());
    assertArrayEquals(new byte[] {1, 2, 3}, content.getContentAsByteArray());
    call("GET", "/api/cuerpos-agua/" + b2 + "/archivos/" + id + "/contenido", null, a, 404);
    call("DELETE", "/api/cuerpos-agua/" + b1 + "/archivos/" + id, null, a, 204);
    assertTrue(remote.files.isEmpty());
    assertTrue(
        call("GET", "/api/cuerpos-agua/" + b1 + "/archivos", null, a, 200)
            .get("imagenPrincipalId")
            .isNull());
  }

  @Test
  void evidenciaEsPrivadaDelTecnicoYAdministradorLaConsulta() throws Exception {
    long id = upload("/api/tecnico/muestreos/" + mid + "/archivos", j1, 201).get("id").asLong();
    assertEquals(1, call("GET", "/api/muestreos/" + mid + "/archivos", null, a, 200).size());
    call("GET", "/api/tecnico/muestreos/" + mid + "/archivos", null, j2, 404);
    upload("/api/tecnico/muestreos/" + mid + "/archivos", j2, 404);
    call("DELETE", "/api/tecnico/muestreos/" + mid + "/archivos/" + id, null, j2, 404);
    call("GET", "/api/tecnico/muestreos/" + mid + "/archivos/" + id + "/contenido", null, j2, 404);
    call("DELETE", "/api/muestreos/" + mid + "/archivos/" + id, null, a, 404);
    call("DELETE", "/api/tecnico/muestreos/" + mid + "/archivos/" + id, null, j1, 204);
    assertTrue(remote.files.isEmpty());
  }

  @Test
  void compensacionSiSeRevocanPermisosDuranteCarga() throws Exception {
    remote.afterUpload =
        () ->
            context
                .getBean(JdbcTemplate.class)
                .update("UPDATE usuarios SET estado='INACTIVO' WHERE id=?", t1.id());
    upload("/api/tecnico/muestreos/" + mid + "/archivos", j1, 403);
    assertTrue(remote.files.isEmpty());
    var sql = context.getBean(JdbcTemplate.class);
    assertEquals(
        0,
        sql.queryForObject(
            "SELECT COUNT(*) FROM archivos WHERE muestreo_id=?", Integer.class, mid));
    assertEquals(
        1,
        sql.queryForObject(
            "SELECT COUNT(*) FROM operaciones_archivo WHERE recurso_id=? AND recurso='MUESTREO' AND"
                + " estado='CANCELADA'",
            Integer.class,
            mid));
  }

  @Test
  void uploadConTimeoutSeCompensaSinReintentarCarga() throws Exception {
    remote.uploadTimeout = true;
    upload("/api/cuerpos-agua/" + b1 + "/archivos", a, 503);
    assertTrue(remote.files.isEmpty());
    assertEquals(
        0,
        call("GET", "/api/cuerpos-agua/" + b1 + "/archivos", null, a, 200).get("archivos").size());
  }

  @Test
  void borradoDuranteCaidaSeRecuperaDesdeOperacionPersistida() throws Exception {
    long id = upload("/api/cuerpos-agua/" + b1 + "/archivos", a, 201).get("id").asLong();
    remote.deleteDown = true;
    call("DELETE", "/api/cuerpos-agua/" + b1 + "/archivos/" + id, null, a, 202);
    assertEquals(
        0,
        call("GET", "/api/cuerpos-agua/" + b1 + "/archivos", null, a, 200).get("archivos").size());
    assertEquals(1, remote.files.size());
    context
        .getBean(JdbcTemplate.class)
        .update(
            "UPDATE operaciones_archivo SET proximo_intento=DATE_SUB(UTC_TIMESTAMP(),INTERVAL 1"
                + " SECOND) WHERE recurso_id=? AND recurso='CUERPO_AGUA'",
            b1);
    remote.deleteDown = false;
    context
        .getBean(com.agua.admin.archivos.application.usecase.GestionarMultimedia.class)
        .recuperarPendientes();
    assertTrue(remote.files.isEmpty());
  }

  @Test
  void putAnteriorNoRetiraBinarioGestionado() throws Exception {
    upload("/api/cuerpos-agua/" + b1 + "/archivos", a, 201);
    call(
        "PUT",
        "/api/cuerpos-agua/" + b1,
        Map.of(
            "nombre",
            "Actualizado",
            "descripcion",
            "Datos",
            "tipo",
            "RIO",
            "latitud",
            -17,
            "longitud",
            -63,
            "comunidadId",
            c1,
            "archivos",
            List.of()),
        a,
        409);
    upload("/api/tecnico/muestreos/" + mid + "/archivos", j1, 201);
    call(
        "PUT",
        "/api/tecnico/muestreos/" + mid,
        Map.of(
            "salidaCampoId",
            sid,
            "cuerpoAguaId",
            b1,
            "fechaMuestreo",
            "2026-12-05T10:30:00",
            "archivos",
            List.of()),
        j1,
        409);
    assertEquals(2, remote.files.size());
  }
}
