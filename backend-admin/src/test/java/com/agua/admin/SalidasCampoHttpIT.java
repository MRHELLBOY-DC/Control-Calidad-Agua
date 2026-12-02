package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.agua.admin.muestreos.application.usecase.RegistrarMuestreo;
import com.agua.admin.usuarios.application.usecase.RegistrarUsuario;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.time.LocalDateTime;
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
class SalidasCampoHttpIT {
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
        new SpringApplicationBuilder(BackendAdminApplication.class)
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
  }

  @AfterEach
  void revertir() {
    if (tx != null && !tx.isCompleted()) tm.rollback(tx);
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

  @Test
  void creaDesdeJwtYReasignaSinCambiarCreador() throws Exception {
    var p = plan(List.of(t1.id(), t2.id()), List.of(b1, b2));
    p.put("administradorId", t2.id());
    p.put("estado", "FINALIZADA");
    var s = call("POST", "/api/salidas-campo", p, a, 201);
    long id = s.get("id").asLong();
    assertEquals(admin.id().longValue(), s.get("administrador").get("id").asLong());
    assertEquals("PROGRAMADA", s.get("estado").asString());
    assertNotNull(s.get("creadoEn"));
    assertNotNull(s.get("actualizadoEn"));
    assertFalse(s.toString().contains("password"));
    var edited =
        call("PUT", "/api/salidas-campo/" + id, plan(List.of(t2.id()), List.of(b3)), a, 200);
    assertEquals(s.get("creadoEn"), edited.get("creadoEn"));
    assertEquals(s.get("administrador"), edited.get("administrador"));
    call("GET", "/api/tecnico/salidas-campo/" + id, null, j1, 404);
    call("GET", "/api/tecnico/salidas-campo/" + id, null, j2, 200);
    call("DELETE", "/api/salidas-campo/" + id, null, a, 204);
    assertEquals(
        0,
        context
            .getBean(JdbcTemplate.class)
            .queryForObject(
                "SELECT COUNT(*) FROM salida_tecnicos WHERE salida_id=?", Integer.class, id));
    assertEquals(
        0,
        context
            .getBean(JdbcTemplate.class)
            .queryForObject(
                "SELECT COUNT(*) FROM salida_cuerpos_agua WHERE salida_id=?", Integer.class, id));
  }

  @Test
  void cadaTecnicoSoloVeSusAsignacionesEIdsAjenosNoSeRevelan() throws Exception {
    long x = salida(List.of(t1.id(), t2.id()), List.of(b1, b2, b3)),
        y = salida(List.of(t2.id()), List.of(b2));
    assertEquals(1, total("/api/tecnico/salidas-campo", j1));
    assertEquals(2, total("/api/tecnico/salidas-campo", j2));
    assertEquals(1, total("/api/tecnico/salidas-campo?tecnicoId=" + t2.id(), j1));
    var detail = call("GET", "/api/tecnico/salidas-campo/" + x, null, j1, 200);
    assertEquals(3, detail.get("cuerposAgua").size());
    assertNotNull(detail.get("cuerposAgua").get(0).get("latitud"));
    var foreign = call("GET", "/api/tecnico/salidas-campo/" + y, null, j1, 404);
    var missing = call("GET", "/api/tecnico/salidas-campo/9223372036854775807", null, j1, 404);
    assertNotNull(foreign.get("detail"));
    assertEquals("Salida de campo no encontrada", foreign.get("detail").asString());
    assertEquals(foreign.get("detail"), missing.get("detail"));
    assertEquals(
        1,
        total(
            "/api/tecnico/salidas-campo?estado=PROGRAMADA&fechaDesde=2026-12-08&fechaHasta=2026-12-08",
            j1));
    assertEquals(0, total("/api/tecnico/salidas-campo?fechaDesde=2026-12-09", j1));
  }

  @Test
  void permisosDeEndpointYJwtSonObligatorios() throws Exception {
    long id = salida(List.of(t1.id()), List.of(b1));
    call("GET", "/api/salidas-campo", null, j1, 403);
    call("GET", "/api/salidas-campo/" + id, null, j1, 403);
    call("POST", "/api/salidas-campo", plan(List.of(t1.id()), List.of(b1)), j1, 403);
    call("PUT", "/api/salidas-campo/" + id, plan(List.of(t1.id()), List.of(b1)), j1, 403);
    call("DELETE", "/api/salidas-campo/" + id, null, j1, 403);
    call("PATCH", "/api/salidas-campo/" + id + "/estado", Map.of("estado", "CANCELADA"), j1, 403);
    call("GET", "/api/tecnico/salidas-campo", null, a, 403);
    call("GET", "/api/salidas-campo", null, null, 401);
    call("GET", "/api/tecnico/salidas-campo/" + id, null, null, 401);
  }

  @Test
  void filtrosCorrelacionadosPaginacionYOrdenSinDuplicados() throws Exception {
    long x = salida(List.of(t1.id(), t2.id()), List.of(b1, b2, b3));
    salida(List.of(t2.id()), List.of(b3));
    for (String f :
        List.of(
            "departamentoId=" + d1,
            "municipioId=" + m1,
            "comunidadId=" + c1,
            "cuerpoAguaId=" + b1,
            "tecnicoId=" + t1.id())) assertEquals(1, total("/api/salidas-campo?" + f, a));
    assertEquals(
        2,
        total(
            "/api/salidas-campo?estado=PROGRAMADA&fechaDesde=2026-12-08&fechaHasta=2026-12-08", a));
    assertEquals(0, total("/api/salidas-campo?departamentoId=" + d1 + "&comunidadId=" + c2, a));
    assertEquals(0, total("/api/salidas-campo?tecnicoId=" + t1.id() + "&fechaHasta=2026-12-04", a));
    var page =
        call(
            "GET",
            "/api/salidas-campo?tecnicoId=" + t1.id() + "&page=0&size=1&sort=id,asc",
            null,
            a,
            200);
    assertEquals(1, page.get("totalElements").asLong());
    assertEquals(x, page.get("content").get(0).get("id").asLong());
    call("GET", "/api/salidas-campo?sort=administrador.password,desc", null, a, 400);
    call("GET", "/api/salidas-campo?page=-1", null, a, 400);
    call("GET", "/api/salidas-campo?fechaDesde=2026-12-09&fechaHasta=2026-12-05", null, a, 400);
  }

  @Test
  void validaAsignacionesFechasYReferencias() throws Exception {
    for (var p :
        List.of(
            plan(List.of(), List.of(b1)),
            plan(List.of(t1.id()), List.of()),
            plan(List.of(t1.id(), t1.id()), List.of(b1)),
            plan(List.of(t1.id()), List.of(b1, b1)),
            plan(List.of(admin.id()), List.of(b1)))) call("POST", "/api/salidas-campo", p, a, 400);
    var p = plan(List.of(t1.id()), List.of(b1));
    p.put("fechaFin", "2026-12-04");
    call("POST", "/api/salidas-campo", p, a, 400);
    call("POST", "/api/salidas-campo", plan(List.of(Long.MAX_VALUE), List.of(b1)), a, 404);
    call("POST", "/api/salidas-campo", plan(List.of(t1.id()), List.of(Long.MAX_VALUE)), a, 404);
    context
        .getBean(JdbcTemplate.class)
        .update("UPDATE usuarios SET estado='INACTIVO' WHERE id=?", t2.id());
    context.getBean(jakarta.persistence.EntityManager.class).clear();
    call("POST", "/api/salidas-campo", plan(List.of(t2.id()), List.of(b1)), a, 400);
  }

  @Test
  void muestreosBloqueanPlanPeroPermitenCerrarSinPerderAsociaciones() throws Exception {
    long id = salida(List.of(t1.id()), List.of(b1));
    var sample =
        context
            .getBean(RegistrarMuestreo.class)
            .ejecutar(
                id,
                t1.id(),
                b1,
                LocalDateTime.of(2026, 12, 5, 9, 0),
                "Fixture interno sin endpoint");
    call("PUT", "/api/salidas-campo/" + id, plan(List.of(t2.id()), List.of(b2)), a, 409);
    call("DELETE", "/api/salidas-campo/" + id, null, a, 409);
    estado(id, "EN_PROGRESO", 200);
    estado(id, "FINALIZADA", 200);
    estado(id, "PROGRAMADA", 409);
    var s = call("GET", "/api/tecnico/salidas-campo/" + id, null, j1, 200);
    assertEquals(1, s.get("muestreosRegistrados").asLong());
    assertEquals(t1.id().longValue(), s.get("tecnicos").get(0).get("id").asLong());
    assertEquals(b1, s.get("cuerposAgua").get(0).get("id").asLong());
    assertEquals(
        sample.id(),
        context
            .getBean(JdbcTemplate.class)
            .queryForObject("SELECT id FROM muestreos WHERE salida_id=?", Long.class, id));
  }

  @Test
  void terminalSinMuestreosNoSeReabreNiEditaPeroPuedeEliminarse() throws Exception {
    long id = salida(List.of(t1.id()), List.of(b1));
    estado(id, "FINALIZADA", 409);
    estado(id, "CANCELADA", 200);
    estado(id, "CANCELADA", 200);
    estado(id, "EN_PROGRESO", 409);
    call("PUT", "/api/salidas-campo/" + id, plan(List.of(t2.id()), List.of(b2)), a, 409);
    call("DELETE", "/api/salidas-campo/" + id, null, a, 204);
  }

  @Test
  void estadosTerminalesRechazanMuestreoInternoYSqlDirecto() throws Exception {
    var sql = context.getBean(JdbcTemplate.class);
    for (String terminal : List.of("CANCELADA", "FINALIZADA")) {
      long id = salida(List.of(t1.id()), List.of(b1));
      if (terminal.equals("FINALIZADA")) estado(id, "EN_PROGRESO", 200);
      estado(id, terminal, 200);
      assertThrows(
          com.agua.admin.shared.domain.exception.ReglaNegocioException.class,
          () ->
              context
                  .getBean(RegistrarMuestreo.class)
                  .ejecutar(id, t1.id(), b1, LocalDateTime.of(2026, 12, 5, 9, 0), "Rechazado"));
      var blocked =
          assertThrows(
              org.springframework.dao.DataAccessException.class,
              () ->
                  sql.update(
                      "INSERT INTO"
                          + " muestreos(fecha_hora,observaciones,tecnico_id,cuerpo_agua_id,salida_id,estado,version)"
                          + " VALUES(NOW(),'Rechazado',?,?,?,'BORRADOR',0)",
                      t1.id(),
                      b1,
                      id));
      assertTrue(blocked.getMostSpecificCause().getMessage().contains("Salida cerrada"));
      var transition =
          assertThrows(
              org.springframework.dao.DataAccessException.class,
              () -> sql.update("UPDATE salidas_campo SET estado='PROGRAMADA' WHERE id=?", id));
      assertTrue(
          transition
              .getMostSpecificCause()
              .getMessage()
              .contains("Transicion de estado no permitida"));
      assertEquals(
          0,
          sql.queryForObject(
              "SELECT COUNT(*) FROM muestreos WHERE salida_id=?", Integer.class, id));
    }
  }

  @Test
  void historialConTecnicoInactivoPuedeConsultarseYCerrarse() throws Exception {
    long id = salida(List.of(t1.id()), List.of(b1));
    context
        .getBean(JdbcTemplate.class)
        .update("UPDATE usuarios SET estado='INACTIVO' WHERE id=?", t1.id());
    context.getBean(jakarta.persistence.EntityManager.class).clear();
    call("GET", "/api/salidas-campo/" + id, null, a, 200);
    call("GET", "/api/tecnico/salidas-campo/" + id, null, j1, 401);
    estado(id, "EN_PROGRESO", 200);
    estado(id, "FINALIZADA", 200);
  }

  @Test
  void otroAdministradorEditaSinCambiarAlProgramadorOriginal() throws Exception {
    long id = salida(List.of(t1.id()), List.of(b1));
    var other =
        context
            .getBean(RegistrarUsuario.class)
            .ejecutar(
                "Otro",
                "Admin",
                "other-" + UUID.randomUUID() + "@agua.test",
                PASSWORD.toCharArray(),
                Rol.ADMINISTRADOR);
    var updated =
        call(
            "PUT",
            "/api/salidas-campo/" + id,
            plan(List.of(t2.id()), List.of(b2)),
            login(other),
            200);
    assertEquals(admin.id().longValue(), updated.get("administrador").get("id").asLong());
  }
}
