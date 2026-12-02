package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.agua.admin.usuarios.application.usecase.*;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.*;
import com.agua.admin.usuarios.infrastructure.security.JwtSettings;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.*;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.*;
import tools.jackson.databind.json.JsonMapper;

/** Cadena real de Spring Security + JWT + MySQL, sin SpringExtension/JUnit 6. */
class SeguridadHttpIT {
  static ConfigurableApplicationContext context;
  static MockMvc mvc;
  static final JsonMapper json = JsonMapper.builder().build();
  TransactionStatus tx;
  PlatformTransactionManager tm;
  RegistrarUsuario registrar;
  GestionarUsuarios usuarios;
  Usuario admin, tecnico;
  static final String PASSWORD = "Password-de-prueba-123";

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
  void preparar() {
    tm = context.getBean(PlatformTransactionManager.class);
    tx = tm.getTransaction(new DefaultTransactionDefinition());
    registrar = context.getBean(RegistrarUsuario.class);
    usuarios = context.getBean(GestionarUsuarios.class);
    String sufijo = UUID.randomUUID().toString();
    admin =
        registrar.ejecutar(
            "Ana",
            "Perez",
            "admin-" + sufijo + "@agua.test",
            PASSWORD.toCharArray(),
            Rol.ADMINISTRADOR);
    tecnico =
        registrar.ejecutar(
            "Luis",
            "Rojas",
            "tecnico-" + sufijo + "@agua.test",
            PASSWORD.toCharArray(),
            Rol.TECNICO);
  }

  @AfterEach
  void revertir() {
    if (tx != null && !tx.isCompleted()) tm.rollback(tx);
  }

  MvcResult login(String email, String password) throws Exception {
    return mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))))
        .andReturn();
  }

  String token(Usuario u) throws Exception {
    var r = login(u.correo().valor(), PASSWORD);
    assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    return json.readTree(r.getResponse().getContentAsString()).get("accessToken").asString();
  }

  int perfil(String token) throws Exception {
    return mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
        .andReturn()
        .getResponse()
        .getStatus();
  }

  String payload(String email, String password, String rol) throws Exception {
    return json.writeValueAsString(
        Map.of(
            "nombre",
            "Nuevo",
            "apellido",
            "Usuario",
            "email",
            email,
            "password",
            password,
            "rol",
            rol));
  }

  @Test
  void saludAnonimaSinDetallesNiOtrosActuadores() throws Exception {
    var health = mvc.perform(get("/actuator/health/readiness")).andReturn().getResponse();
    assertEquals(200, health.getStatus());
    assertEquals("UP", json.readTree(health.getContentAsString()).get("status").asString());
    assertFalse(health.getContentAsString().contains("components"));
    assertEquals(401, mvc.perform(get("/actuator/env")).andReturn().getResponse().getStatus());
    assertEquals(401, mvc.perform(post("/actuator/health")).andReturn().getResponse().getStatus());
  }

  @Test
  void loginDevuelveContratoYBcryptSinFiltrarHash() throws Exception {
    var r = login("  " + admin.correo().valor().toUpperCase(Locale.ROOT) + "  ", PASSWORD);
    assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    var body = json.readTree(r.getResponse().getContentAsString());
    assertEquals("Bearer", body.get("tokenType").asString());
    assertEquals(3600, body.get("expiresIn").asLong());
    assertEquals(admin.id().longValue(), body.get("user").get("id").asLong());
    assertEquals("ADMINISTRADOR", body.get("user").get("rol").asString());
    assertFalse(r.getResponse().getContentAsString().contains("passwordHash"));
    assertFalse(r.getResponse().getContentAsString().contains("$2a$"));
    assertNull(r.getResponse().getHeader("Set-Cookie"));
    assertTrue(usuarios.consultar(admin.id()).passwordHash().valor().startsWith("$2a$12$"));
  }

  @Test
  void anonimoNoConsultaNiCreaUsuariosNiPerfil() throws Exception {
    assertEquals(401, mvc.perform(get("/api/usuarios")).andReturn().getResponse().getStatus());
    assertEquals(401, mvc.perform(get("/api/auth/me")).andReturn().getResponse().getStatus());
    assertEquals(
        401,
        mvc.perform(
                post("/api/usuarios")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("nuevo@agua.test", PASSWORD, "ADMINISTRADOR")))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void credencialesIncorrectasEInactivoRetornan401() throws Exception {
    var a = login(tecnico.correo().valor(), "incorrecta");
    var b = login("ausente-" + UUID.randomUUID() + "@agua.test", "incorrecta");
    assertEquals(401, a.getResponse().getStatus());
    assertEquals(401, b.getResponse().getStatus());
    assertEquals(
        json.readTree(a.getResponse().getContentAsString()).get("detail"),
        json.readTree(b.getResponse().getContentAsString()).get("detail"));
    usuarios.cambiarEstado(tecnico.id(), EstadoUsuario.INACTIVO);
    assertEquals(401, login(tecnico.correo().valor(), PASSWORD).getResponse().getStatus());
  }

  @Test
  void tecnicoSoloAccedeASuPerfilYNoGestionaUsuarios() throws Exception {
    String t = token(tecnico);
    var perfil =
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + t)).andReturn();
    assertEquals(200, perfil.getResponse().getStatus());
    assertEquals(
        tecnico.id().longValue(),
        json.readTree(perfil.getResponse().getContentAsString()).get("id").asLong());
    assertEquals(
        403,
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + t))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        mvc.perform(
                post("/api/usuarios")
                    .header("Authorization", "Bearer " + t)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("escalada@agua.test", PASSWORD, "ADMINISTRADOR")))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        403,
        mvc.perform(
                put("/api/usuarios/" + tecnico.id())
                    .header("Authorization", "Bearer " + t)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload(tecnico.correo().valor(), PASSWORD, "ADMINISTRADOR")))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void administradorCreaListaYConsultaUsuariosSinHashes() throws Exception {
    String t = token(admin);
    String email = "nuevo-" + UUID.randomUUID() + "@agua.test";
    var creado =
        mvc.perform(
                post("/api/usuarios")
                    .header("Authorization", "Bearer " + t)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload(email, PASSWORD, "TECNICO")))
            .andReturn();
    assertEquals(201, creado.getResponse().getStatus(), creado.getResponse().getContentAsString());
    var id = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
    assertEquals("/api/usuarios/" + id, creado.getResponse().getHeader("Location"));
    var listado =
        mvc.perform(get("/api/usuarios?page=0&size=10").header("Authorization", "Bearer " + t))
            .andReturn();
    assertEquals(200, listado.getResponse().getStatus());
    assertFalse(listado.getResponse().getContentAsString().contains("password"));
    assertEquals(
        200,
        mvc.perform(get("/api/usuarios/" + id).header("Authorization", "Bearer " + t))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        409,
        mvc.perform(
                post("/api/usuarios")
                    .header("Authorization", "Bearer " + t)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload(email, PASSWORD, "TECNICO")))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void editarPasswordInvalidaTokenAnterior() throws Exception {
    String a = token(admin), viejo = token(tecnico);
    String nueva = "Password-nueva-456";
    var r =
        mvc.perform(
                put("/api/usuarios/" + tecnico.id())
                    .header("Authorization", "Bearer " + a)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload(tecnico.correo().valor(), nueva, "TECNICO")))
            .andReturn();
    assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
    assertEquals(401, perfil(viejo));
    assertEquals(401, login(tecnico.correo().valor(), PASSWORD).getResponse().getStatus());
    var login = login(tecnico.correo().valor(), nueva);
    assertEquals(200, login.getResponse().getStatus());
    assertEquals(
        200,
        perfil(
            json.readTree(login.getResponse().getContentAsString()).get("accessToken").asString()));
  }

  @Test
  void bajaYReactivacionNoResucitanJwtAnterior() throws Exception {
    String a = token(admin), viejo = token(tecnico);
    for (String estado : List.of("INACTIVO", "ACTIVO")) {
      var r =
          mvc.perform(
                  patch("/api/usuarios/" + tecnico.id() + "/estado")
                      .header("Authorization", "Bearer " + a)
                      .contentType(MediaType.APPLICATION_JSON)
                      .content("{\"estado\":\"" + estado + "\"}"))
              .andReturn();
      assertEquals(200, r.getResponse().getStatus(), r.getResponse().getContentAsString());
      assertEquals(401, perfil(viejo));
      if (estado.equals("INACTIVO"))
        assertEquals(401, login(tecnico.correo().valor(), PASSWORD).getResponse().getStatus());
    }
    assertEquals(200, perfil(token(tecnico)));
  }

  @Test
  void validacionYRolPublicoNoSePersisten() throws Exception {
    String a = token(admin);
    assertEquals(
        400,
        mvc.perform(
                post("/api/usuarios")
                    .header("Authorization", "Bearer " + a)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("otro@agua.test", PASSWORD, "PUBLICO")))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        400,
        mvc.perform(
                post("/api/usuarios")
                    .header("Authorization", "Bearer " + a)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("otro@agua.test", "á".repeat(37), "TECNICO")))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        400,
        mvc.perform(get("/api/usuarios?size=101").header("Authorization", "Bearer " + a))
            .andReturn()
            .getResponse()
            .getStatus());
    assertEquals(
        404,
        mvc.perform(get("/api/usuarios/9223372036854775807").header("Authorization", "Bearer " + a))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void jwtExpiradoManipuladoYPublicoSoloLectura() throws Exception {
    var settings = context.getBean(JwtSettings.class);
    var ahora = Instant.now();
    var claims =
        JwtClaimsSet.builder()
            .issuer(settings.issuer())
            .audience(List.of(settings.audience()))
            .subject(admin.id().toString())
            .issuedAt(ahora.minusSeconds(7200))
            .expiresAt(ahora.minusSeconds(1))
            .claim("ver", 0)
            .build();
    var expirado =
        context
            .getBean(JwtEncoder.class)
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    assertEquals(401, perfil(expirado));
    assertEquals(401, perfil("token-invalido"));
    assertEquals(
        404, mvc.perform(get("/api/public/no-implementado")).andReturn().getResponse().getStatus());
    assertEquals(
        403,
        mvc.perform(
                post("/api/public/no-implementado")
                    .header("Authorization", "Bearer " + token(tecnico)))
            .andReturn()
            .getResponse()
            .getStatus());
  }

  @Test
  void loginPbkdf2ExistenteSeActualizaABcryptEnMySql() throws Exception {
    var legado =
        new com.agua.admin.usuarios.infrastructure.persistence.Pbkdf2PasswordHasher()
            .cifrar(PASSWORD.toCharArray());
    var u = tecnico;
    context
        .getBean(com.agua.admin.usuarios.domain.port.UsuarioRepository.class)
        .guardar(
            new Usuario(
                u.id(),
                u.nombre(),
                u.apellido(),
                u.correo(),
                legado,
                u.rol(),
                u.estado(),
                u.creadoEn(),
                u.actualizadoEn()));
    assertEquals(200, login(u.correo().valor(), PASSWORD).getResponse().getStatus());
    var actualizado = usuarios.consultar(u.id());
    assertTrue(actualizado.passwordHash().valor().startsWith("$2a$12$"));
    assertEquals(1, actualizado.tokenVersion());
  }
}
