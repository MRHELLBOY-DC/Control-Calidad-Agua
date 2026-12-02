package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.localidades.application.usecase.*;
import com.agua.admin.localidades.domain.model.*;
import com.agua.admin.usuarios.application.usecase.RegistrarUsuario;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.*;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** JWT real, controladores, JPA y MySQL. Cada prueba revierte exclusivamente sus filas. */
class CatalogosHttpIT {
  static ConfigurableApplicationContext context;
  static MockMvc mvc;
  static JsonMapper json = JsonMapper.builder().build();
  PlatformTransactionManager tm;
  TransactionStatus tx;
  Departamento d1, d2;
  Municipio m1, m2;
  Comunidad c1, c2;
  String tokenAdmin, tokenTecnico, sufijo;
  static final String PASSWORD = "Password-catalogos-123";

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
    sufijo = UUID.randomUUID().toString();
    var registrar = context.getBean(RegistrarUsuario.class);
    var admin =
        registrar.ejecutar(
            "Ana",
            "Perez",
            "admin-" + sufijo + "@agua.test",
            PASSWORD.toCharArray(),
            Rol.ADMINISTRADOR);
    var tecnico =
        registrar.ejecutar(
            "Luis",
            "Rojas",
            "tecnico-" + sufijo + "@agua.test",
            PASSWORD.toCharArray(),
            Rol.TECNICO);
    tokenAdmin = login(admin);
    tokenTecnico = login(tecnico);
    var departamentos = context.getBean(GestionarDepartamentos.class);
    var municipios = context.getBean(GestionarMunicipios.class);
    var comunidades = context.getBean(GestionarComunidades.class);
    d1 = departamentos.registrar("Departamento Uno " + sufijo);
    d2 = departamentos.registrar("Departamento Dos " + sufijo);
    m1 = municipios.registrar("Municipio Uno " + sufijo, d1.id());
    m2 = municipios.registrar("Municipio Dos " + sufijo, d2.id());
    c1 = comunidades.registrar("Comunidad Uno " + sufijo, m1.id());
    c2 = comunidades.registrar("Comunidad Dos " + sufijo, m2.id());
  }

  @AfterEach
  void revertir() {
    if (tx != null && !tx.isCompleted()) tm.rollback(tx);
  }

  String login(Usuario u) throws Exception {
    var r =
        request(
            "POST",
            "/api/auth/login",
            Map.of("email", u.correo().valor(), "password", PASSWORD),
            null);
    assertEquals(
        200,
        r.getResponse().getStatus(),
        r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    return node(r).get("accessToken").asString();
  }

  MvcResult request(String method, String path, Object payload, String token) throws Exception {
    var r =
        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(
                org.springframework.http.HttpMethod.valueOf(method), java.net.URI.create(path))
            .contentType(MediaType.APPLICATION_JSON);
    if (payload != null) r.content(json.writeValueAsString(payload));
    if (token != null) r.header("Authorization", "Bearer " + token);
    return mvc.perform(r).andReturn();
  }

  JsonNode node(MvcResult r) throws Exception {
    return json.readTree(
        r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
  }

  JsonNode ok(String method, String path, Object data, int status) throws Exception {
    var r = request(method, path, data, tokenAdmin);
    assertEquals(
        status,
        r.getResponse().getStatus(),
        r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    return node(r);
  }

  Map<String, Object> cuerpo(String nombre, Long comunidad, List<Map<String, Object>> referencias) {
    var data = new HashMap<String, Object>();
    data.put("nombre", nombre);
    data.put("descripcion", "Descripcion de prueba");
    data.put("tipo", "LAGO");
    data.put("latitud", -17.7833);
    data.put("longitud", -63.1821);
    data.put("comunidadId", comunidad);
    if (referencias != null) data.put("archivos", referencias);
    return data;
  }

  Map<String, Object> ref(String id, String mime) {
    return Map.of(
        "archivoExternoId",
        id,
        "nombreOriginal",
        id + ".bin",
        "tipoMime",
        mime,
        "tamano",
        100,
        "referenciaAlmacenamiento",
        "files:" + id);
  }

  @Test
  void anonimosYTecnicosNoGestionanNingunCatalogo() throws Exception {
    for (String ruta :
        List.of(
            "/api/departamentos",
            "/api/municipios",
            "/api/comunidades",
            "/api/cuerpos-agua",
            "/api/departamentos/" + d1.id() + "/municipios",
            "/api/municipios/" + m1.id() + "/comunidades")) {
      assertEquals(401, request("GET", ruta, null, null).getResponse().getStatus());
      assertEquals(403, request("GET", ruta, null, tokenTecnico).getResponse().getStatus());
    }
    for (String ruta :
        List.of("/api/departamentos", "/api/municipios", "/api/comunidades", "/api/cuerpos-agua")) {
      assertEquals(403, request("POST", ruta, Map.of(), tokenTecnico).getResponse().getStatus());
      assertEquals(
          403, request("PUT", ruta + "/1", Map.of(), tokenTecnico).getResponse().getStatus());
    }
  }

  @Test
  void departamentosCrudBusquedaYNormalizacion() throws Exception {
    String nombre = "Región " + sufijo;
    var r =
        request(
            "POST",
            "/api/departamentos",
            Map.of("nombre", "  Región\t  " + sufijo + "  "),
            tokenAdmin);
    assertEquals(
        201,
        r.getResponse().getStatus(),
        r.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    var d = node(r);
    long id = d.get("id").asLong();
    assertEquals(nombre, d.get("nombre").asString());
    assertEquals("/api/departamentos/" + id, r.getResponse().getHeader("Location"));
    ok("POST", "/api/departamentos", Map.of("nombre", "region " + sufijo), 409);
    ok("PUT", "/api/departamentos/" + id, Map.of("nombre", nombre), 200);
    ok("PUT", "/api/departamentos/" + id, Map.of("nombre", d1.nombre()), 409);
    assertEquals(nombre, ok("GET", "/api/departamentos/" + id, null, 200).get("nombre").asString());
    var pagina = ok("GET", "/api/departamentos?nombre=REGION%20" + sufijo, null, 200);
    assertEquals(1, pagina.get("totalElements").asLong());
  }

  @Test
  void municipiosDuplicadosPorAmbitoYRutasEquivalentes() throws Exception {
    String nombre = "Compartido " + sufijo;
    var uno =
        ok("POST", "/api/municipios", Map.of("nombre", nombre, "departamentoId", d1.id()), 201);
    var dos =
        ok("POST", "/api/municipios", Map.of("nombre", nombre, "departamentoId", d2.id()), 201);
    ok(
        "POST",
        "/api/municipios",
        Map.of("nombre", " compartido  " + sufijo, "departamentoId", d1.id()),
        409);
    long id = dos.get("id").asLong();
    ok("PUT", "/api/municipios/" + id, Map.of("nombre", nombre, "departamentoId", d1.id()), 409);
    assertEquals(
        d2.id().longValue(),
        ok("GET", "/api/municipios/" + id, null, 200).get("departamentoId").asLong());
    var plano =
        ok("GET", "/api/municipios?departamentoId=" + d1.id() + "&nombre=" + sufijo, null, 200);
    var anidado =
        ok("GET", "/api/departamentos/" + d1.id() + "/municipios?nombre=" + sufijo, null, 200);
    assertEquals(plano.get("content"), anidado.get("content"));
    assertTrue(plano.get("totalElements").asLong() >= 2);
  }

  @Test
  void comunidadesDuplicadosPorMunicipioYFiltrosJerarquicos() throws Exception {
    String nombre = "Compartida " + sufijo;
    var uno = ok("POST", "/api/comunidades", Map.of("nombre", nombre, "municipioId", m1.id()), 201);
    var dos = ok("POST", "/api/comunidades", Map.of("nombre", nombre, "municipioId", m2.id()), 201);
    ok(
        "POST",
        "/api/comunidades",
        Map.of("nombre", " compartida   " + sufijo, "municipioId", m1.id()),
        409);
    ok(
        "PUT",
        "/api/comunidades/" + dos.get("id").asLong(),
        Map.of("nombre", nombre, "municipioId", m1.id()),
        409);
    var filtro =
        ok(
            "GET",
            "/api/comunidades?departamentoId="
                + d1.id()
                + "&municipioId="
                + m1.id()
                + "&nombre="
                + sufijo,
            null,
            200);
    var nested =
        ok("GET", "/api/municipios/" + m1.id() + "/comunidades?nombre=" + sufijo, null, 200);
    assertEquals(filtro.get("content"), nested.get("content"));
    assertEquals(
        0,
        ok(
                "GET",
                "/api/comunidades?departamentoId=" + d2.id() + "&municipioId=" + m1.id(),
                null,
                200)
            .get("totalElements")
            .asLong());
  }

  @Test
  void padresORecursosAusentesProducen404SinUpsert() throws Exception {
    String ausente = "9223372036854775807";
    ok("POST", "/api/municipios", Map.of("nombre", "Nuevo", "departamentoId", Long.MAX_VALUE), 404);
    ok("POST", "/api/comunidades", Map.of("nombre", "Nueva", "municipioId", Long.MAX_VALUE), 404);
    ok("POST", "/api/cuerpos-agua", cuerpo("Rio", Long.MAX_VALUE, null), 404);
    ok("GET", "/api/departamentos/" + ausente + "/municipios", null, 404);
    ok("GET", "/api/municipios/" + ausente + "/comunidades", null, 404);
    ok("PUT", "/api/departamentos/" + ausente, Map.of("nombre", "Nuevo"), 404);
    ok(
        "PUT",
        "/api/municipios/" + ausente,
        Map.of("nombre", "Nuevo", "departamentoId", d1.id()),
        404);
    ok(
        "PUT",
        "/api/comunidades/" + ausente,
        Map.of("nombre", "Nueva", "municipioId", m1.id()),
        404);
    ok("PUT", "/api/cuerpos-agua/" + ausente, cuerpo("Rio", c1.id(), null), 404);
  }

  @Test
  void cuerposRegistranGaleriaYFechasYCombinanTodosLosFiltros() throws Exception {
    String nombre = "Laguna " + sufijo;
    var datos =
        cuerpo(
            "  Laguna   " + sufijo,
            c1.id(),
            List.of(ref("img-" + sufijo, "image/png"), ref("vid-" + sufijo, "video/mp4")));
    var nuevo = ok("POST", "/api/cuerpos-agua", datos, 201);
    long id = nuevo.get("id").asLong();
    assertEquals(nombre, nuevo.get("nombre").asString());
    assertEquals(2, nuevo.get("archivos").size());
    assertFalse(nuevo.get("creadoEn").isNull());
    assertFalse(nuevo.get("actualizadoEn").isNull());
    assertEquals(nuevo, ok("GET", "/api/cuerpos-agua/" + id, null, 200));
    var otro = cuerpo(nombre, c1.id(), null);
    otro.put("tipo", "RIO");
    ok("POST", "/api/cuerpos-agua", otro, 201);
    String filtro =
        "/api/cuerpos-agua?departamentoId="
            + d1.id()
            + "&municipioId="
            + m1.id()
            + "&comunidadId="
            + c1.id()
            + "&nombre="
            + sufijo
            + "&tipo=LAGO";
    var pagina = ok("GET", filtro, null, 200);
    assertEquals(1, pagina.get("totalElements").asLong());
    assertEquals(id, pagina.get("content").get(0).get("id").asLong());
    assertEquals(
        0,
        ok(
                "GET",
                filtro.replace("departamentoId=" + d1.id(), "departamentoId=" + d2.id()),
                null,
                200)
            .get("totalElements")
            .asLong());
  }

  @Test
  void editarSinArchivosConservaGaleriaYCreacion() throws Exception {
    var nuevo =
        ok(
            "POST",
            "/api/cuerpos-agua",
            cuerpo("Rio " + sufijo, c1.id(), List.of(ref("img-" + sufijo, "image/jpeg"))),
            201);
    var editado =
        ok(
            "PUT",
            "/api/cuerpos-agua/" + nuevo.get("id").asLong(),
            cuerpo("Rio actualizado " + sufijo, c2.id(), null),
            200);
    assertEquals(nuevo.get("archivos"), editado.get("archivos"));
    assertEquals(nuevo.get("creadoEn"), editado.get("creadoEn"));
    assertFalse(
        LocalDateTime.parse(editado.get("actualizadoEn").asString())
            .isBefore(LocalDateTime.parse(nuevo.get("actualizadoEn").asString())));
    assertEquals(c2.id().longValue(), editado.get("comunidadId").asLong());
  }

  @Test
  void reemplazoDeGaleriaConservaIdsYPermiteDesvincular() throws Exception {
    var img = ref("img-" + sufijo, "image/png");
    var vid = ref("vid-" + sufijo, "video/mp4");
    var nuevo =
        ok("POST", "/api/cuerpos-agua", cuerpo("Rio " + sufijo, c1.id(), List.of(img, vid)), 201);
    long id = nuevo.get("id").asLong();
    long idImagen = nuevo.get("archivos").get(0).get("id").asLong(),
        idVideo = nuevo.get("archivos").get(1).get("id").asLong();
    var editado =
        ok(
            "PUT",
            "/api/cuerpos-agua/" + id,
            cuerpo("Rio " + sufijo, c1.id(), List.of(img, ref("nueva-" + sufijo, "image/jpeg"))),
            200);
    assertEquals(2, editado.get("archivos").size());
    assertEquals(idImagen, editado.get("archivos").get(0).get("id").asLong());
    assertTrue(context.getBean(ArchivoRepository.class).buscarPorId(idVideo).isEmpty());
    var sin =
        ok("PUT", "/api/cuerpos-agua/" + id, cuerpo("Rio " + sufijo, c1.id(), List.of()), 200);
    assertEquals(0, sin.get("archivos").size());
    assertEquals(0, ok("GET", "/api/cuerpos-agua/" + id, null, 200).get("archivos").size());
  }

  @Test
  void archivoNoPuedeReasignarseAOtroCuerpo() throws Exception {
    var imagen = ref("ocupado-" + sufijo, "image/png");
    var origen =
        ok("POST", "/api/cuerpos-agua", cuerpo("Origen " + sufijo, c1.id(), List.of(imagen)), 201);
    ok("POST", "/api/cuerpos-agua", cuerpo("Destino " + sufijo, c2.id(), List.of(imagen)), 409);
    assertEquals(
        1,
        ok("GET", "/api/cuerpos-agua/" + origen.get("id").asLong(), null, 200)
            .get("archivos")
            .size());
  }

  @Test
  void validacionDeNombresCoordenadasTiposYReferencias() throws Exception {
    ok("POST", "/api/departamentos", Map.of("nombre", "\u00a0\t"), 400);
    ok("POST", "/api/municipios", Map.of("nombre", "Nuevo", "departamentoId", -1), 400);
    var datos = cuerpo("Rio " + sufijo, c1.id(), null);
    datos.put("latitud", 90.0000001);
    ok("POST", "/api/cuerpos-agua", datos, 400);
    datos.put("latitud", 0);
    datos.put("longitud", -180.0000001);
    ok("POST", "/api/cuerpos-agua", datos, 400);
    datos.put("longitud", 0);
    datos.put("tipo", "MAR");
    ok("POST", "/api/cuerpos-agua", datos, 400);
    ok(
        "POST",
        "/api/cuerpos-agua",
        cuerpo("Rio", c1.id(), List.of(ref("pdf-" + sufijo, "application/pdf"))),
        400);
    var ref = ref("duplicado-" + sufijo, "image/png");
    ok("POST", "/api/cuerpos-agua", cuerpo("Rio", c1.id(), List.of(ref, ref)), 400);
    ok("GET", "/api/cuerpos-agua?tipo=MAR", null, 400);
    ok("GET", "/api/comunidades?municipioId=-1", null, 400);
    ok("GET", "/api/departamentos?page=-1", null, 400);
    ok("GET", "/api/departamentos?size=101", null, 400);
  }

  @Test
  void busquedaTrataPorcentajeYGuionBajoComoTextoLiteral() throws Exception {
    String literal = "Especial 100%_! " + sufijo;
    ok("POST", "/api/departamentos", Map.of("nombre", literal), 201);
    var pagina = ok("GET", "/api/departamentos?nombre=100%25_%21%20" + sufijo, null, 200);
    assertEquals(1, pagina.get("totalElements").asLong());
    assertEquals(literal, pagina.get("content").get(0).get("nombre").asString());
  }

  @Test
  void paginacionTieneOrdenEstableYGaleriaEnCadaElemento() throws Exception {
    ok("POST", "/api/cuerpos-agua", cuerpo("Uno " + sufijo, c1.id(), null), 201);
    ok("POST", "/api/cuerpos-agua", cuerpo("Dos " + sufijo, c1.id(), null), 201);
    var a = ok("GET", "/api/cuerpos-agua?nombre=" + sufijo + "&page=0&size=1", null, 200);
    var z = ok("GET", "/api/cuerpos-agua?nombre=" + sufijo + "&page=1&size=1", null, 200);
    assertEquals(2, a.get("totalElements").asLong());
    assertEquals(2, a.get("totalPages").asLong());
    assertEquals(1, a.get("content").size());
    assertTrue(
        a.get("content").get(0).get("id").asLong() < z.get("content").get(0).get("id").asLong());
    assertEquals(0, a.get("content").get(0).get("archivos").size());
  }

  @Test
  void sqlDirectoTambienCompactaYProtegeNombresDuplicados() {
    var jdbc = context.getBean(JdbcTemplate.class);
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into departamentos(nombre) values (?)",
                "   " + d1.nombre().replace(" ", "  \t ") + "  "));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into municipios(nombre,departamento_id) values (?,?)",
                " " + m1.nombre().replace(" ", "  ") + " ",
                d1.id()));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into comunidades(nombre,municipio_id) values (?,?)",
                " " + c1.nombre().replace(" ", "  ") + " ",
                m1.id()));
  }
}
