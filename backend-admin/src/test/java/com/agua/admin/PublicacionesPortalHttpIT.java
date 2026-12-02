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
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.*;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** JWT firmado, endpoints, JPA y MySQL real; cada prueba revierte sus propias filas. */
class PublicacionesPortalHttpIT {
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
        new SpringApplicationBuilder(BackendAdminApplication.class, RemoteConfiguration.class)
            .web(WebApplicationType.SERVLET)
            .run(
                "--server.port=0",
                "--app.jwt.secret=" + TestJwtSecret.VALUE,
                "--springdoc.api-docs.enabled=true");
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

  @org.springframework.boot.test.context.TestConfiguration(proxyBeanMethods = false)
  static class RemoteConfiguration {
    @org.springframework.context.annotation.Bean
    @org.springframework.context.annotation.Primary
    FakeRemote remotoPublico() {
      return new FakeRemote();
    }
  }

  static class FakeRemote implements com.agua.admin.archivos.domain.port.ServicioArchivosPort {
    int lecturas;

    public com.agua.admin.archivos.domain.model.ArchivoRemoto subir(
        UUID id, Long actor, String nombre, String mime, long tamano, java.io.InputStream in) {
      throw new UnsupportedOperationException();
    }

    public com.agua.admin.archivos.domain.model.ArchivoRemoto metadata(UUID id) {
      throw new UnsupportedOperationException();
    }

    public void eliminar(UUID id) {
      throw new UnsupportedOperationException();
    }

    public void contenido(
        UUID id,
        String range,
        boolean descargar,
        java.util.function.Consumer<com.agua.admin.archivos.domain.model.CabecerasContenido>
            headers,
        java.io.OutputStream out) {
      lecturas++;
      int status = range == null ? 200 : 206;
      headers.accept(
          new com.agua.admin.archivos.domain.model.CabecerasContenido(
              status, Map.of("Content-Type", "image/png", "Cache-Control", "no-store")));
      try {
        out.write(range == null ? new byte[] {1, 2, 3} : new byte[] {1, 2});
      } catch (java.io.IOException e) {
        throw new RuntimeException(e);
      }
    }
  }

  void aprobar(long id) throws Exception {
    enviar(id, j1, 200);
    call("PATCH", "/api/muestreos/" + id + "/aprobar", null, a, 200);
  }

  long muestreo(long sid, long body, String fecha, String ntu, String token) throws Exception {
    var p = sample(sid, body, true);
    p.put("fechaMuestreo", fecha);
    p.put("turbidez", Map.of("ntu", new java.math.BigDecimal(ntu)));
    return call("POST", "/api/tecnico/muestreos", p, token, 201).get("id").asLong();
  }

  long publicar(long id, String titulo) throws Exception {
    return call(
            "POST",
            "/api/publicaciones",
            Map.of("muestreoId", id, "titulo", titulo, "administradorId", t2.id()),
            a,
            201)
        .get("id")
        .asLong();
  }

  JsonNode publico(long body) throws Exception {
    return call("GET", "/api/public/cuerpos-agua/" + body, null, null, 200);
  }

  @Test
  void publicaSinArticuloYConservaTecnica() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long id = registro(sid, b1, j1, true);
    call("POST", "/api/publicaciones", Map.of("muestreoId", id, "titulo", "Titulo"), a, 409);
    aprobar(id);
    long pub = publicar(id, "Sin articulo");
    var adminView = call("GET", "/api/publicaciones/" + pub, null, a, 200);
    assertEquals(admin.id().longValue(), adminView.get("administradorId").asLong());
    assertEquals(b1, adminView.get("cuerpoAguaId").asLong());
    assertEquals(1, adminView.get("historial").size());
    var view = call("GET", "/api/public/publicaciones/" + pub, null, null, 200);
    assertTrue(view.get("articulo").isNull());
    assertEquals("TURBIA", view.get("turbidez").get("clasificacion").asString());
    assertEquals(6, view.get("caudal").get("caudal").asDouble());
    for (String field :
        List.of(
            "password",
            "token",
            "correo",
            "administradorId",
            "tecnicoId",
            "observaciones",
            "rutaInterna",
            "archivoExternoId")) assertFalse(view.toString().contains("\"" + field + "\""), field);
    call("POST", "/api/publicaciones", Map.of("muestreoId", id, "titulo", "Duplicada"), a, 409);
    call(
        "PUT",
        "/api/publicaciones/" + pub,
        Map.of("titulo", "Editado", "articulo", "Texto informativo", "ntu", 999),
        a,
        200);
    assertEquals(
        12.5,
        call("GET", "/api/public/publicaciones/" + pub, null, null, 200)
            .get("turbidez")
            .get("ntu")
            .asDouble());
    call(
        "PUT",
        "/api/publicaciones/" + pub,
        Map.of("titulo", "Titulo", "articulo", "<img src=x onerror=alert(1)>"),
        a,
        400);
  }

  @Test
  void ultimoSeDecidePorMuestreoRetiraYRepublicaConFallback() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long old = muestreo(sid, b1, "2026-12-05T10:30:00", "1", j1),
        recent = muestreo(sid, b1, "2026-12-07T10:30:00", "50.1", j1);
    aprobar(old);
    aprobar(recent);
    long pn = publicar(recent, "Medicion reciente"),
        po = publicar(old, "Publicacion posterior de medicion antigua");
    assertEquals("MUY_TURBIA", publico(b1).get("cuerpo").get("estado").asString());
    assertEquals(pn, publico(b1).get("ultimoAnalisis").get("id").asLong());
    call("PATCH", "/api/publicaciones/" + pn + "/retirar", null, a, 200);
    call("GET", "/api/public/publicaciones/" + pn, null, null, 404);
    assertEquals("CLARA", publico(b1).get("cuerpo").get("estado").asString());
    assertEquals(po, publico(b1).get("ultimoAnalisis").get("id").asLong());
    assertEquals(
        "APROBADO", call("GET", "/api/muestreos/" + recent, null, a, 200).get("estado").asString());
    call(
        "POST",
        "/api/publicaciones",
        Map.of("muestreoId", recent, "titulo", "No duplicar retirada"),
        a,
        409);
    var rep = call("PATCH", "/api/publicaciones/" + pn + "/republicar", null, a, 200);
    assertEquals(pn, rep.get("id").asLong());
    assertEquals("MUY_TURBIA", publico(b1).get("cuerpo").get("estado").asString());
    assertEquals(3, call("GET", "/api/publicaciones/" + pn, null, a, 200).get("historial").size());
    var history = call("GET", "/api/public/cuerpos-agua/" + b1 + "/historial", null, null, 200);
    assertEquals(2, history.get("totalElements").asLong());
    assertEquals(po, history.get("content").get(0).get("publicacionId").asLong());
  }

  @Test
  void privadosNoCambianEstadoPublicoYPendientesNoDuplicanRetiradas() throws Exception {
    long sid = salida(List.of(t1.id()), List.of(b1));
    long privateId = registro(sid, b1, j1, true);
    aprobar(privateId);
    assertEquals("SIN_MUESTREOS", publico(b1).get("cuerpo").get("estado").asString());
    assertTrue(publico(b1).get("ultimoAnalisis").isNull());
    assertEquals(0, total("/api/public/cuerpos-agua/" + b1 + "/historial", null));
    long pub = publicar(privateId, "Publicacion");
    call("PATCH", "/api/publicaciones/" + pub + "/retirar", null, a, 200);
    assertEquals("SIN_MUESTREOS", publico(b1).get("cuerpo").get("estado").asString());
    var pending = call("GET", "/api/muestreos/pendientes-publicacion?size=100", null, a, 200);
    for (var row : pending.get("content")) assertNotEquals(privateId, row.get("id").asLong());
  }

  @Test
  void catalogosFiltrosYPaginacionPublica() throws Exception {
    assertEquals(1, total("/api/public/departamentos?departamentoId=" + d1, null));
    assertEquals(1, total("/api/public/municipios?departamentoId=" + d1, null));
    assertEquals(1, total("/api/public/comunidades?municipioId=" + m1, null));
    assertEquals(
        2,
        total("/api/public/cuerpos-agua?comunidadId=" + c1 + "&clasificacion=SIN_MUESTREOS", null));
    var page =
        call(
            "GET",
            "/api/public/cuerpos-agua?comunidadId=" + c1 + "&tipo=RIO&size=1&sort=id,asc",
            null,
            null,
            200);
    assertEquals(2, page.get("totalElements").asLong());
    assertEquals(1, page.get("content").size());
    call("GET", "/api/public/cuerpos-agua?sort=password,asc", null, null, 400);
    call("GET", "/api/public/cuerpos-agua?clasificacion=POTABLE", null, null, 400);
    call(
        "GET",
        "/api/public/cuerpos-agua/" + b1 + "/historial?fechaInicio=2026-12-08&fechaFin=2026-12-05",
        null,
        null,
        400);
  }

  com.agua.admin.archivos.domain.model.Archivo archivo(Long cuerpo, Long muestra) {
    return context
        .getBean(com.agua.admin.archivos.domain.port.ArchivoRepository.class)
        .guardar(
            new com.agua.admin.archivos.domain.model.Archivo(
                null,
                UUID.randomUUID().toString(),
                "rio.png",
                "image/png",
                3,
                "files:test",
                LocalDateTime.of(2026, 11, 29, 12, 0),
                muestra,
                cuerpo,
                true));
  }

  @Test
  void archivosGeneralesSoloPublicosYEvidenciasSoloConPublicacionVigente() throws Exception {
    var general = archivo(b1, null);
    context
        .getBean(com.agua.admin.archivos.domain.port.ImagenPrincipalRepository.class)
        .seleccionar(b1, general.id());
    call(
        "GET",
        "/api/public/cuerpos-agua/" + b1 + "/archivos/" + general.id() + "/contenido",
        null,
        null,
        404);
    assertTrue(publico(b1).get("cuerpo").get("imagenPrincipal").isNull());
    call(
        "PATCH",
        "/api/cuerpos-agua/" + b1 + "/archivos/" + general.id() + "/visibilidad-publica",
        Map.of("publico", true),
        a,
        204);
    assertEquals(
        general.id().longValue(),
        publico(b1).get("cuerpo").get("imagenPrincipal").get("id").asLong());
    var bytes =
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                    "/api/public/cuerpos-agua/" + b1 + "/archivos/" + general.id() + "/contenido"))
            .andReturn()
            .getResponse();
    assertEquals(200, bytes.getStatus());
    assertArrayEquals(new byte[] {1, 2, 3}, bytes.getContentAsByteArray());
    call(
        "GET",
        "/api/public/cuerpos-agua/" + b2 + "/archivos/" + general.id() + "/contenido",
        null,
        null,
        404);
    long sid = salida(List.of(t1.id()), List.of(b1));
    long id = registro(sid, b1, j1, true);
    var evidence = archivo(null, id);
    aprobar(id);
    long pub = publicar(id, "Evidencias");
    var response =
        mvc.perform(
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                        "/api/public/publicaciones/"
                            + pub
                            + "/archivos/"
                            + evidence.id()
                            + "/contenido")
                    .header("Range", "bytes=0-1"))
            .andReturn()
            .getResponse();
    assertEquals(206, response.getStatus());
    assertEquals(2, response.getContentAsByteArray().length);
    call("PATCH", "/api/publicaciones/" + pub + "/retirar", null, a, 200);
    call(
        "GET",
        "/api/public/publicaciones/" + pub + "/archivos/" + evidence.id() + "/contenido",
        null,
        null,
        404);
    call(
        "PATCH",
        "/api/cuerpos-agua/" + b1 + "/archivos/" + general.id() + "/visibilidad-publica",
        Map.of("publico", false),
        a,
        204);
    call(
        "GET",
        "/api/public/cuerpos-agua/" + b1 + "/archivos/" + general.id() + "/contenido",
        null,
        null,
        404);
  }

  @Test
  void reportesPromediosConteosSinDuplicadosYDatosAusentes() throws Exception {
    long sid = salida(List.of(t1.id(), t2.id()), List.of(b1, b2));
    long m1x = muestreo(sid, b1, "2026-12-05T10:30:00", "2", j1),
        m2x = muestreo(sid, b2, "2026-12-05T11:30:00", "8", j2);
    var partial = sample(sid, b1, false);
    partial.put("turbidez", Map.of("ntu", 4));
    call("POST", "/api/tecnico/muestreos", partial, j1, 201);
    registro(sid, b1, j1, false);
    aprobar(m1x);
    publicar(m1x, "Publicado");
    enviar(m2x, j2, 200);
    call("PATCH", "/api/muestreos/" + m2x + "/aprobar", null, a, 200);
    var report = call("GET", "/api/reportes/comunidades/" + c1, null, a, 200).get("indicadores");
    assertEquals(2, report.get("cuerposAgua").asLong());
    assertEquals(1, report.get("salidasCampo").asLong());
    assertEquals(4, report.get("muestreos").asLong());
    assertEquals(2, report.get("analisisCompletos").asLong());
    assertEquals(1, report.get("aprobados").asLong());
    assertEquals(1, report.get("publicados").asLong());
    assertEquals(3, report.get("turbidezRegistrados").asLong());
    assertEquals(2, report.get("caudalRegistrados").asLong());
    assertEquals(4.6666666667, report.get("promedioTurbidez").asDouble(), 0.000000001);
    assertEquals(6, report.get("promedioCaudal").asDouble());
    var empty =
        call(
                "GET",
                "/api/reportes/comunidades/" + c1 + "?fechaInicio=2026-12-06&fechaFin=2026-12-08",
                null,
                a,
                200)
            .get("indicadores");
    assertEquals(0, empty.get("muestreos").asLong());
    assertTrue(empty.get("promedioTurbidez").isNull());
    assertTrue(empty.get("promedioCaudal").isNull());
    assertEquals(1, total("/api/reportes/comunidades?departamentoId=" + d1, a));
    assertEquals(2, total("/api/reportes/cuerpos-agua?comunidadId=" + c1, a));
    assertEquals(3, total("/api/reportes/turbidez?comunidadId=" + c1, a));
    assertEquals(2, total("/api/reportes/caudal?comunidadId=" + c1, a));
    var trips = call("GET", "/api/reportes/salidas-campo?comunidadId=" + c1, null, a, 200);
    assertEquals(1, trips.get("totalElements").asLong());
    assertEquals(4, trips.get("content").get(0).get("muestreos").asLong());
    var tech =
        call(
            "GET",
            "/api/reportes/tecnicos?tecnicoId=" + t1.id() + "&comunidadId=" + c1,
            null,
            a,
            200);
    assertEquals(3, tech.get("content").get(0).get("muestreos").asLong());
    assertEquals(1, tech.get("content").get(0).get("salidasAsignadas").asLong());
    assertEquals(
        1, call("GET", "/api/tecnico/dashboard/resumen", null, j1, 200).get("publicados").asLong());
    assertEquals(
        3,
        call("GET", "/api/tecnico/dashboard/resumen", null, j1, 200)
            .get("muestreosRegistrados")
            .asLong());
  }

  @Test
  void dashboardsYRolesNoAdmitenSuplantacion() throws Exception {
    long sid = salida(List.of(t1.id(), t2.id()), List.of(b1));
    registro(sid, b1, j1, true);
    var mine = call("GET", "/api/tecnico/dashboard/resumen", null, j1, 200);
    var manipulated =
        call("GET", "/api/tecnico/dashboard/resumen?tecnicoId=" + t2.id(), null, j1, 200);
    assertEquals(mine, manipulated);
    assertEquals(1, mine.get("muestreosRegistrados").asLong());
    assertEquals(
        0,
        call("GET", "/api/tecnico/dashboard/resumen", null, j2, 200)
            .get("muestreosRegistrados")
            .asLong());
    var adminDash = call("GET", "/api/dashboard/resumen", null, a, 200);
    assertTrue(adminDash.get("cuerposAgua").asLong() >= 3);
    assertNotNull(adminDash.get("distribucionCuerpos").get("SIN_MUESTREOS"));
    for (String path :
        List.of(
            "/api/reportes/comunidades",
            "/api/reportes/turbidez",
            "/api/dashboard/resumen",
            "/api/publicaciones",
            "/api/muestreos/pendientes-publicacion")) call("GET", path, null, j1, 403);
    call("POST", "/api/publicaciones", Map.of("muestreoId", 1, "titulo", "X"), j1, 403);
    call("GET", "/api/tecnico/dashboard/resumen", null, a, 403);
  }

  @Test
  void soloLecturaPublicaYOpenApiRestringido() throws Exception {
    for (String method : List.of("POST", "PUT", "PATCH", "DELETE")) {
      call(method, "/api/public/cuerpos-agua", Map.of("nombre", "No crear"), null, 401);
      call(method, "/api/public/cuerpos-agua", Map.of("nombre", "No crear"), a, 403);
    }
    call("GET", "/v3/api-docs", null, null, 401);
    call("GET", "/v3/api-docs", null, j1, 403);
    var spec = call("GET", "/v3/api-docs", null, a, 200);
    assertNotNull(spec.get("paths").get("/api/public/cuerpos-agua"));
    assertNotNull(spec.get("paths").get("/api/dashboard/resumen"));
    assertNotNull(spec.get("paths").get("/api/tecnico/muestreos"));
  }
}
