package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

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
class MuestreosHttpIT {
  static ConfigurableApplicationContext context;
  static MockMvc mvc;
  static final JsonMapper json = JsonMapper.builder().build();
  static final String PASSWORD = "Password-muestreos-123";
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

  Map<String, Object> sample(long salida, long cuerpo, boolean completo) {
    var p = new HashMap<String, Object>();
    p.put("salidaCampoId", salida);
    p.put("cuerpoAguaId", cuerpo);
    p.put("fechaMuestreo", "2026-12-05T10:30:00");
    p.put("observaciones", "Sedimentos");
    if (completo) {
      p.put("turbidez", Map.of("ntu", 12.5, "clasificacion", "MUY_CLARA"));
      p.put(
          "caudal",
          Map.of(
              "ancho",
              5,
              "profundidadMedia",
              1.5,
              "velocidadMedia",
              0.8,
              "areaTransversal",
              999,
              "caudal",
              999));
    }
    return p;
  }

  long registro(long sid, long body, String token, boolean completo) throws Exception {
    return call("POST", "/api/tecnico/muestreos", sample(sid, body, completo), token, 201)
        .get("id")
        .asLong();
  }

  void enviar(long id, String token, int status) throws Exception {
    call("PATCH", "/api/tecnico/muestreos/" + id + "/enviar-revision", null, token, status);
  }

  @Test
  void flujoBorradorRevisionObservacionCorreccionYAprobacion() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    var p = sample(sid, b1, true);
    p.put("tecnicoId", t2.id());
    p.put("estado", "PUBLICADO");
    var m = call("POST", "/api/tecnico/muestreos", p, j1, 201);
    long id = m.get("id").asLong();
    assertEquals(t1.id().longValue(), m.get("tecnicoId").asLong());
    assertEquals("BORRADOR", m.get("estado").asString());
    assertEquals("TURBIA", m.get("turbidez").get("clasificacion").asString());
    assertEquals(7.5, m.get("caudal").get("areaTransversal").asDouble());
    assertEquals(6, m.get("caudal").get("caudal").asDouble());
    assertNotNull(m.get("creadoEn"));
    assertNotNull(m.get("actualizadoEn"));
    enviar(id, j1, 200);
    enviar(id, j1, 409);
    call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 409);
    call("PATCH", "/api/muestreos/" + id + "/observar", Map.of("motivo", " "), a, 400);
    call(
        "PATCH",
        "/api/muestreos/" + id + "/observar",
        Map.of("motivo", "Confirmar velocidad"),
        a,
        200);
    var observed = call("GET", "/api/tecnico/muestreos/" + id, null, j1, 200);
    assertEquals("Sedimentos", observed.get("observaciones").asString());
    p.put("turbidez", Map.of("ntu", 0.9));
    p.put("observaciones", "Velocidad confirmada");
    var corrected = call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 200);
    assertEquals("OBSERVADO", corrected.get("estado").asString());
    assertEquals("MUY_CLARA", corrected.get("turbidez").get("clasificacion").asString());
    enviar(id, j1, 200);
    var approved = call("PATCH", "/api/muestreos/" + id + "/aprobar", null, a, 200);
    assertEquals("APROBADO", approved.get("estado").asString());
    assertEquals(4, approved.get("historial").size());
    var history = approved.get("historial");
    assertEquals(t1.id().longValue(), history.get(0).get("responsableId").asLong());
    assertEquals(admin.id().longValue(), history.get(1).get("responsableId").asLong());
    assertEquals("Confirmar velocidad", history.get(1).get("motivo").asString());
    assertNotNull(history.get(3).get("fecha"));
    call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 409);
    enviar(id, j1, 409);
    call("PATCH", "/api/muestreos/" + id + "/aprobar", null, a, 409);
    call("PUT", "/api/muestreos/" + id, p, a, 405);
  }

  @Test
  void borradorIncompletoYAnalisisParcialesInvalidos() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long id = registro(sid, b1, j1, false);
    enviar(id, j1, 400);
    var p = sample(sid, b1, false);
    p.put("caudal", Map.of("ancho", 5));
    call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 400);
    p = sample(sid, b1, true);
    call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 200);
    p.remove("turbidez");
    var incomplete = call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 200);
    assertTrue(incomplete.get("turbidez").isNull());
    enviar(id, j1, 400);
    for (Object bad : List.of(Map.of("ntu", -1), Map.of("clasificacion", "TURBIA"))) {
      p.put("turbidez", bad);
      call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 400);
    }
  }

  @Test
  void propietariosYRolesNoSeSuplantanMedianteIds() throws Exception {
    long sid = salida(List.of(t1.id(), t2.id()), List.of(b1));
    long id = registro(sid, b1, j1, true);
    registro(sid, b1, j2, true);
    assertEquals(1, total("/api/tecnico/muestreos?tecnicoId=" + t2.id(), j1));
    assertEquals(1, total("/api/tecnico/salidas-campo/" + sid + "/muestreos", j1));
    var foreign = call("GET", "/api/tecnico/muestreos/" + id, null, j2, 404);
    var missing = call("GET", "/api/tecnico/muestreos/9223372036854775807", null, j2, 404);
    assertEquals("Muestreo no encontrado", foreign.get("detail").asString());
    assertEquals(foreign.get("detail"), missing.get("detail"));
    call("PUT", "/api/tecnico/muestreos/" + id, sample(sid, b1, true), j2, 404);
    enviar(id, j2, 404);
    call("GET", "/api/muestreos", null, j1, 403);
    call("PATCH", "/api/muestreos/" + id + "/aprobar", null, j1, 403);
    call("PATCH", "/api/muestreos/" + id + "/observar", Map.of("motivo", "x"), j1, 403);
    call("POST", "/api/tecnico/muestreos", sample(sid, b1, true), a, 403);
    call("GET", "/api/tecnico/muestreos", null, a, 403);
    call("GET", "/api/muestreos", null, null, 401);
    call("GET", "/api/tecnico/muestreos/" + id, null, null, 401);
    call("GET", "/api/public/muestreos/" + id, null, null, 404);
    call("PATCH", "/api/muestreos/" + id + "/publicar", null, j1, 403);
  }

  @Test
  void registroValidaAsignacionesFechasYSalidasCerradas() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    call("POST", "/api/tecnico/muestreos", sample(sid, b1, true), j2, 404);
    call("POST", "/api/tecnico/muestreos", sample(sid, b2, true), j1, 400);
    var p = sample(sid, b1, true);
    p.put("fechaMuestreo", "2026-12-04T23:59:59");
    call("POST", "/api/tecnico/muestreos", p, j1, 400);
    p.put("fechaMuestreo", "2026-12-09T00:00:00");
    call("POST", "/api/tecnico/muestreos", p, j1, 400);
    p.put("fechaMuestreo", "2026-12-08T23:59:59.999999");
    var boundary = call("POST", "/api/tecnico/muestreos", p, j1, 201);
    assertEquals("2026-12-08T23:59:59.999999", boundary.get("fechaMuestreo").asString());
    assertEquals(
        "2026-12-08 23:59:59.999999",
        context
            .getBean(JdbcTemplate.class)
            .queryForObject(
                "SELECT DATE_FORMAT(fecha_hora,'%Y-%m-%d %H:%i:%s.%f') FROM muestreos WHERE id=?",
                String.class, boundary.get("id").asLong()));
    estado(sid, "EN_PROGRESO", 200);
    estado(sid, "FINALIZADA", 200);
    call("POST", "/api/tecnico/muestreos", sample(sid, b1, true), j1, 400);
    long cancelled = salida(List.of(t1.id()), List.of(b1));
    estado(cancelled, "CANCELADA", 200);
    call("POST", "/api/tecnico/muestreos", sample(cancelled, b1, true), j1, 400);
    call("POST", "/api/tecnico/muestreos", sample(Long.MAX_VALUE, b1, true), j1, 404);
  }

  @Test
  void filtrosPaginacionOrdenYMultiplesMuestreosHistoricos() throws Exception {
    long sid = salida(List.of(t1.id(), t2.id()), List.of(b1, b3));
    long id = registro(sid, b1, j1, true);
    registro(sid, b1, j1, true);
    registro(sid, b3, j2, false);
    for (String f :
        List.of(
            "departamentoId=" + d1,
            "municipioId=" + m1,
            "comunidadId=" + c1,
            "cuerpoAguaId=" + b1,
            "tecnicoId=" + t1.id(),
            "clasificacion=TURBIA"))
      assertEquals(2, total("/api/muestreos?salidaCampoId=" + sid + "&" + f, a));
    assertEquals(
        3,
        total(
            "/api/muestreos?salidaCampoId="
                + sid
                + "&estado=BORRADOR&fechaDesde=2026-12-05&fechaHasta=2026-12-05",
            a));
    assertEquals(0, total("/api/muestreos?salidaCampoId=" + sid + "&fechaDesde=2026-12-06", a));
    assertEquals(0, total("/api/muestreos?departamentoId=" + d1 + "&comunidadId=" + c2, a));
    var page =
        call("GET", "/api/muestreos?tecnicoId=" + t1.id() + "&size=1&sort=id,asc", null, a, 200);
    assertEquals(2, page.get("totalElements").asLong());
    assertEquals(id, page.get("content").get(0).get("id").asLong());
    assertEquals(3, total("/api/salidas-campo/" + sid + "/muestreos", a));
    assertEquals(2, total("/api/cuerpos-agua/" + b1 + "/muestreos", a));
    call("GET", "/api/muestreos?sort=tecnico.password,desc", null, a, 400);
    call("GET", "/api/muestreos?page=-1", null, a, 400);
    call("GET", "/api/muestreos?size=101", null, a, 400);
    call("GET", "/api/muestreos?fechaDesde=2026-12-09&fechaHasta=2026-12-05", null, a, 400);
  }

  @Test
  void referenciasMultimediaSinCargaFisicaYSinCambiarPropietario() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    var p = sample(sid, b1, true);
    String ext = "foto-" + UUID.randomUUID();
    p.put(
        "archivos",
        List.of(
            Map.of(
                "archivoExternoId",
                ext,
                "nombreOriginal",
                "foto.jpg",
                "tipoMime",
                "image/jpeg",
                "tamano",
                123,
                "referenciaAlmacenamiento",
                "files:" + ext)));
    var m = call("POST", "/api/tecnico/muestreos", p, j1, 201);
    long id = m.get("id").asLong();
    assertEquals(1, m.get("archivos").size());
    call("POST", "/api/tecnico/muestreos", p, j1, 409);
    p.remove("archivos");
    assertEquals(1, call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 200).get("archivos").size());
    p.put("archivos", List.of());
    assertEquals(0, call("PUT", "/api/tecnico/muestreos/" + id, p, j1, 200).get("archivos").size());
  }

  @Test
  void restriccionesDeMuestreoYSalidaSeRefuerzanEnSql() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long id = registro(sid, b1, j1, true);
    enviar(id, j1, 200);
    var sql = context.getBean(JdbcTemplate.class);
    var blocked =
        assertThrows(
            org.springframework.dao.DataAccessException.class,
            () -> sql.update("UPDATE analisis_caudal SET ancho_m=6 WHERE muestreo_id=?", id));
    assertTrue(blocked.getMostSpecificCause().getMessage().contains("no editable"));
    call("PUT", "/api/salidas-campo/" + sid, plan(List.of(t2.id()), List.of(b2)), a, 409);
    call("DELETE", "/api/salidas-campo/" + sid, null, a, 409);
    call("PATCH", "/api/muestreos/" + id + "/aprobar", null, a, 200);
    assertEquals(
        0,
        new java.math.BigDecimal("6")
            .compareTo(
                sql.queryForObject(
                    "SELECT caudal_m3s FROM analisis_caudal WHERE muestreo_id=?",
                    java.math.BigDecimal.class,
                    id)));
    assertThrows(
        org.springframework.dao.DataAccessException.class,
        () -> sql.update("UPDATE muestreos SET estado='BORRADOR' WHERE id=?", id));
    assertThrows(
        org.springframework.dao.DataAccessException.class,
        () ->
            sql.update("UPDATE revisiones_muestreo SET motivo='alterado' WHERE muestreo_id=?", id));
  }

  @Test
  void tecnicoInactivoNoPuedeRegistrarYSalidaAjenaNoSeLista() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    call("GET", "/api/tecnico/salidas-campo/" + sid + "/muestreos", null, j2, 404);
    context
        .getBean(JdbcTemplate.class)
        .update("UPDATE usuarios SET estado='INACTIVO' WHERE id=?", t1.id());
    context.getBean(jakarta.persistence.EntityManager.class).clear();
    call("POST", "/api/tecnico/muestreos", sample(sid, b1, true), j1, 401);
  }

  @Test
  void correccionObservadaPuedeCompletarseTrasFinalizarLaSalida() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long id = registro(sid, b1, j1, true);
    enviar(id, j1, 200);
    call("PATCH", "/api/muestreos/" + id + "/observar", Map.of("motivo", "Confirmar"), a, 200);
    estado(sid, "EN_PROGRESO", 200);
    estado(sid, "FINALIZADA", 200);
    call("PUT", "/api/tecnico/muestreos/" + id, sample(sid, b1, true), j1, 200);
    enviar(id, j1, 200);
    call("PATCH", "/api/muestreos/" + id + "/aprobar", null, a, 200);
  }

  @Test
  void registroConcurrenteBloqueaEdicionYEliminacionConSnapshotPrevio() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    tm.commit(tx);
    tx = null;
    var executor = java.util.concurrent.Executors.newFixedThreadPool(3);
    var locked = new java.util.concurrent.CountDownLatch(1);
    var proceed = new java.util.concurrent.CountDownLatch(1);
    var waiting = new java.util.concurrent.CountDownLatch(2);
    var tt = new org.springframework.transaction.support.TransactionTemplate(tm);
    var sql = context.getBean(JdbcTemplate.class);
    try {
      var insert =
          executor.submit(
              () ->
                  tt.execute(
                      status -> {
                        context
                            .getBean(
                                com.agua.admin.salidascampo.domain.port.SalidaCampoRepository.class)
                            .bloquearPorId(sid)
                            .orElseThrow();
                        locked.countDown();
                        try {
                          if (!proceed.await(10, java.util.concurrent.TimeUnit.SECONDS))
                            throw new AssertionError("No se libero prueba");
                        } catch (InterruptedException e) {
                          throw new RuntimeException(e);
                        }
                        return context
                            .getBean(
                                com.agua.admin.muestreos.application.usecase
                                    .RegistrarMuestreoUseCase.class)
                            .registrar(
                                t1.id(),
                                new com.agua.admin.muestreos.application.usecase.ComandoMuestreo(
                                    sid,
                                    b1,
                                    LocalDateTime.of(2026, 12, 5, 10, 30),
                                    "Concurrente",
                                    null,
                                    null,
                                    null));
                      }));
      assertTrue(locked.await(5, java.util.concurrent.TimeUnit.SECONDS));
      var edit =
          executor.submit(
              () ->
                  tt.execute(
                      status -> {
                        assertEquals(
                            0,
                            sql.queryForObject(
                                "SELECT COUNT(*) FROM muestreos WHERE salida_id=?",
                                Integer.class,
                                sid));
                        waiting.countDown();
                        return context
                            .getBean(
                                com.agua.admin.salidascampo.application.usecase
                                    .EditarSalidaCampoUseCase.class)
                            .editar(
                                admin.id(),
                                sid,
                                new com.agua.admin.salidascampo.domain.valueobject.PlanSalida(
                                    "Cambio concurrente",
                                    java.time.LocalDate.of(2026, 12, 5),
                                    java.time.LocalDate.of(2026, 12, 8),
                                    List.of(t1.id()),
                                    List.of(b1)));
                      }));
      var delete =
          executor.submit(
              () ->
                  tt.execute(
                      status -> {
                        assertEquals(
                            0,
                            sql.queryForObject(
                                "SELECT COUNT(*) FROM muestreos WHERE salida_id=?",
                                Integer.class,
                                sid));
                        waiting.countDown();
                        context
                            .getBean(
                                com.agua.admin.salidascampo.application.usecase
                                    .EliminarSalidaCampoUseCase.class)
                            .eliminar(admin.id(), sid);
                        return null;
                      }));
      assertTrue(waiting.await(5, java.util.concurrent.TimeUnit.SECONDS));
      assertThrows(
          java.util.concurrent.TimeoutException.class,
          () -> edit.get(150, java.util.concurrent.TimeUnit.MILLISECONDS));
      proceed.countDown();
      assertNotNull(insert.get(10, java.util.concurrent.TimeUnit.SECONDS));
      for (var future : List.of(edit, delete)) {
        var e =
            assertThrows(
                java.util.concurrent.ExecutionException.class,
                () -> future.get(10, java.util.concurrent.TimeUnit.SECONDS));
        assertInstanceOf(
            com.agua.admin.shared.domain.exception.ConflictoRecursoException.class, e.getCause());
      }
      assertEquals(
          1,
          sql.queryForObject(
              "SELECT COUNT(*) FROM muestreos WHERE salida_id=?", Integer.class, sid));
      assertEquals(
          "Salida de prueba",
          sql.queryForObject(
              "SELECT descripcion FROM salidas_campo WHERE id=?", String.class, sid));
    } finally {
      proceed.countDown();
      executor.shutdownNow();
      assertTrue(executor.awaitTermination(15, java.util.concurrent.TimeUnit.SECONDS));
      tt.executeWithoutResult(status -> limpiarFixtures(sid));
    }
  }

  void limpiarFixtures(long sid) {
    var sql = context.getBean(JdbcTemplate.class);
    for (Long sampleId :
        sql.queryForList("SELECT id FROM muestreos WHERE salida_id=?", Long.class, sid)) {
      sql.update("DELETE FROM analisis_turbidez WHERE muestreo_id=?", sampleId);
      sql.update("DELETE FROM analisis_caudal WHERE muestreo_id=?", sampleId);
    }
    sql.update("DELETE FROM muestreos WHERE salida_id=?", sid);
    sql.update("DELETE FROM salida_tecnicos WHERE salida_id=?", sid);
    sql.update("DELETE FROM salida_cuerpos_agua WHERE salida_id=?", sid);
    sql.update("DELETE FROM salidas_campo WHERE id=?", sid);
    sql.update("DELETE FROM cuerpos_agua WHERE id IN (?,?,?)", b1, b2, b3);
    sql.update("DELETE FROM comunidades WHERE id IN (?,?)", c1, c2);
    sql.update("DELETE FROM municipios WHERE id IN (?,?)", m1, m2);
    sql.update("DELETE FROM departamentos WHERE id IN (?,?)", d1, d2);
    sql.update("DELETE FROM usuarios WHERE id IN (?,?,?)", admin.id(), t1.id(), t2.id());
  }

  @Test
  void bloqueoRefrescaEstadoLeidoAntesDeOtraTransaccion() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long id = registro(sid, b1, j1, true);
    tm.commit(tx);
    tx = null;
    var sql = context.getBean(JdbcTemplate.class);
    var tt = new org.springframework.transaction.support.TransactionTemplate(tm);
    var executor = java.util.concurrent.Executors.newSingleThreadExecutor();
    var leido = new java.util.concurrent.CountDownLatch(1);
    var modificado = new java.util.concurrent.CountDownLatch(1);
    try {
      // Preparacion SQL deliberada: esta prueba aísla el refresco del adaptador, sin insertar
      // revisiones.
      sql.update("UPDATE muestreos SET estado='PENDIENTE_REVISION' WHERE id=?", id);
      var future =
          executor.submit(
              () ->
                  tt.execute(
                      status -> {
                        var repo =
                            context.getBean(
                                com.agua.admin.muestreos.domain.port.MuestreoRepository.class);
                        assertEquals(
                            com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo
                                .PENDIENTE_REVISION,
                            repo.buscarPorId(id).orElseThrow().estado());
                        leido.countDown();
                        try {
                          if (!modificado.await(10, java.util.concurrent.TimeUnit.SECONDS))
                            throw new AssertionError("Sin actualizacion");
                        } catch (InterruptedException e) {
                          throw new RuntimeException(e);
                        }
                        return repo.bloquearPorId(id).orElseThrow().estado();
                      }));
      assertTrue(leido.await(5, java.util.concurrent.TimeUnit.SECONDS));
      sql.update("UPDATE muestreos SET estado='OBSERVADO' WHERE id=?", id);
      modificado.countDown();
      assertEquals(
          com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.OBSERVADO,
          future.get(10, java.util.concurrent.TimeUnit.SECONDS));
    } finally {
      modificado.countDown();
      executor.shutdownNow();
      assertTrue(executor.awaitTermination(15, java.util.concurrent.TimeUnit.SECONDS));
      tt.executeWithoutResult(status -> limpiarFixtures(sid));
    }
  }
}
