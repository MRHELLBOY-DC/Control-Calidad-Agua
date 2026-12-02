package com.agua.admin;

import static com.agua.admin.Fixtures.n;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.archivos.domain.model.Archivo;
import com.agua.admin.archivos.domain.port.ArchivoRepository;
import com.agua.admin.cuerposagua.domain.model.CuerpoAgua;
import com.agua.admin.cuerposagua.domain.port.CuerpoAguaRepository;
import com.agua.admin.cuerposagua.domain.valueobject.*;
import com.agua.admin.localidades.domain.model.*;
import com.agua.admin.localidades.domain.port.*;
import com.agua.admin.muestreos.application.usecase.RegistrarMuestreo;
import com.agua.admin.muestreos.domain.model.*;
import com.agua.admin.muestreos.domain.port.*;
import com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo;
import com.agua.admin.publicaciones.application.usecase.PublicarMuestreo;
import com.agua.admin.publicaciones.domain.port.PublicacionRepository;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.port.SalidaCampoRepository;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.usuarios.application.usecase.RegistrarUsuario;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.*;
import jakarta.persistence.EntityManager;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

/** Solo con -Pmysql-it y una base MySQL dedicada. Cada prueba revierte sus filas. */
class PersistenciaMySqlIT {
  private static ConfigurableApplicationContext context;
  private TransactionStatus transaccion;
  private PlatformTransactionManager transacciones;

  @BeforeAll
  static void iniciarSpring() {
    context =
        new SpringApplicationBuilder(BackendAdminApplication.class)
            .web(WebApplicationType.NONE)
            .run("--app.jwt.secret=" + TestJwtSecret.VALUE);
  }

  @AfterAll
  static void cerrarSpring() {
    if (context != null) context.close();
  }

  @AfterEach
  void revertir() {
    if (transaccion != null && !transaccion.isCompleted()) transacciones.rollback(transaccion);
  }

  @Autowired RegistrarUsuario registrarUsuario;
  @Autowired DepartamentoRepository departamentos;
  @Autowired MunicipioRepository municipios;
  @Autowired ComunidadRepository comunidades;
  @Autowired CuerpoAguaRepository cuerpos;
  @Autowired SalidaCampoRepository salidas;
  @Autowired MuestreoRepository muestreos;
  @Autowired MuestreoPublicoRepository publico;
  @Autowired AnalisisTurbidezRepository turbidez;
  @Autowired AnalisisCaudalRepository caudal;
  @Autowired ArchivoRepository archivos;
  @Autowired PublicarMuestreo publicar;
  @Autowired PublicacionRepository publicaciones;
  @Autowired RegistrarMuestreo registrar;
  @Autowired JdbcTemplate jdbc;
  @Autowired EntityManager em;
  Usuario admin, tecnico;
  CuerpoAgua cuerpo;
  SalidaCampo salida;
  LocalDateTime ahora = LocalDateTime.of(2026, 11, 29, 12, 0);

  @BeforeEach
  void preparar() {
    context.getAutowireCapableBeanFactory().autowireBean(this);
    transacciones = context.getBean(PlatformTransactionManager.class);
    transaccion = transacciones.getTransaction(new DefaultTransactionDefinition());
    String sufijo = UUID.randomUUID().toString();
    admin =
        registrarUsuario.ejecutar(
            "Ana",
            "Perez",
            "admin-" + sufijo + "@example.test",
            "Clave-de-prueba-123".toCharArray(),
            Rol.ADMINISTRADOR);
    tecnico =
        registrarUsuario.ejecutar(
            "Luis",
            "Rojas",
            "tecnico-" + sufijo + "@example.test",
            "Clave-de-prueba-123".toCharArray(),
            Rol.TECNICO);
    var d = departamentos.guardar(new Departamento(null, "Departamento-" + sufijo));
    var m = municipios.guardar(new Municipio(null, "Municipio", d.id()));
    var c = comunidades.guardar(new Comunidad(null, "Comunidad", m.id()));
    cuerpo =
        cuerpos.guardar(
            new CuerpoAgua(
                null,
                "Rio de prueba",
                "Descripcion",
                TipoCuerpoAgua.RIO,
                new Coordenadas(n("-17.7833"), n("-63.1821")),
                c.id()));
    salida =
        salidas.guardar(
            new SalidaCampo(
                null,
                "Salida de prueba",
                new PeriodoSalida(ahora.toLocalDate(), ahora.toLocalDate()),
                EstadoSalida.PROGRAMADA,
                admin,
                Set.of(tecnico),
                Set.of(cuerpo.id()),
                0));
  }

  Muestreo nuevoMuestreo() {
    return registrar.ejecutar(salida.id(), tecnico.id(), cuerpo.id(), ahora, "Observaciones");
  }

  @Test
  void roundTripCompletoPublicacionYConsultaPublica() {
    var m = nuevoMuestreo();
    assertTrue(publico.buscarPublicados().isEmpty());
    var t = turbidez.guardar(new AnalisisTurbidez(null, m.id(), n("5")));
    var q = caudal.guardar(new AnalisisCaudal(null, m.id(), n("5"), n("1.5"), n("0.8")));
    var foto =
        archivos.guardar(
            new Archivo(
                null,
                "foto-" + m.id(),
                "foto.jpg",
                "image/jpeg",
                100,
                "files:foto-" + m.id(),
                ahora,
                m.id(),
                null));
    var galeria =
        archivos.guardar(
            new Archivo(
                null,
                "galeria-" + m.id(),
                "rio.jpg",
                "image/jpeg",
                200,
                "files:galeria-" + m.id(),
                ahora,
                null,
                cuerpo.id()));
    context
        .getBean(com.agua.admin.muestreos.application.usecase.EnviarMuestreoRevisionUseCase.class)
        .enviarRevision(tecnico.id(), m.id());
    context
        .getBean(com.agua.admin.muestreos.application.usecase.AprobarMuestreoUseCase.class)
        .aprobar(admin.id(), m.id());
    var p = publicar.ejecutar(m.id(), admin.id(), "Resultado", null);
    em.flush();
    em.clear();
    assertEquals(EstadoMuestreo.PUBLICADO, muestreos.buscarPorId(m.id()).orElseThrow().estado());
    assertTrue(publico.buscarPublicados().stream().anyMatch(x -> x.id().equals(m.id())));
    assertEquals(p.id(), publicaciones.buscarPorId(p.id()).orElseThrow().id());
    assertEquals(m.id(), archivos.buscarPorId(foto.id()).orElseThrow().muestreoId());
    assertEquals(cuerpo.id(), archivos.buscarPorId(galeria.id()).orElseThrow().cuerpoAguaId());
    assertEquals(0, n("6").compareTo(caudal.buscarPorId(q.id()).orElseThrow().caudal()));
    assertEquals(t.clasificacion(), turbidez.buscarPorId(t.id()).orElseThrow().clasificacion());
    assertEquals(
        1L,
        jdbc.queryForObject(
            "select count(*) from muestreos_publicados where id=?", Long.class, m.id()));
    assertEquals(
        0,
        n("6")
            .compareTo(
                jdbc.queryForObject(
                    "select caudal_m3s from analisis_caudal where id=?",
                    java.math.BigDecimal.class,
                    q.id())));
  }

  @Test
  void restriccionesSqlDeRolesFechasCorreoYCoordenadas() {
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into salida_tecnicos(salida_id,tecnico_id) values (?,?)",
                salida.id(),
                admin.id()));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update("update salidas_campo set fecha_fin='2026-01-01' where id=?", salida.id()));
    assertThrows(
        DataAccessException.class,
        () -> jdbc.update("update cuerpos_agua set latitud=90.0000001 where id=?", cuerpo.id()));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "update usuarios set correo=? where id=?",
                admin.correo().valor().toUpperCase(Locale.ROOT),
                tecnico.id()));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "update usuarios set password_hash='texto-plano' where id=?", tecnico.id()));
  }

  @Test
  void restriccionesSqlDeAsignacionesYArchivos() {
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into muestreos(fecha_hora,tecnico_id,cuerpo_agua_id,salida_id,estado)"
                    + " values (?,?,?,?,?)",
                ahora,
                admin.id(),
                cuerpo.id(),
                salida.id(),
                "BORRADOR"));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into"
                    + " archivos(archivo_externo_id,nombre_original,tipo_mime,tamano,referencia_almacenamiento,registrado_en)"
                    + " values ('sin-propietario','a.jpg','image/jpeg',1,'files:a',?)",
                ahora));
    var otro =
        cuerpos.guardar(
            new CuerpoAgua(
                null,
                "Otro",
                "Descripcion",
                TipoCuerpoAgua.LAGO,
                new Coordenadas(n("0"), n("0")),
                cuerpo.comunidadId()));
    assertThrows(
        DataAccessException.class,
        () ->
            jdbc.update(
                "insert into muestreos(fecha_hora,tecnico_id,cuerpo_agua_id,salida_id,estado)"
                    + " values (?,?,?,?,?)",
                ahora,
                tecnico.id(),
                otro.id(),
                salida.id(),
                "BORRADOR"));
  }

  @Test
  void triggersImpidenEditarEliminarOReasignarDespuesDeMuestrear() {
    nuevoMuestreo();
    assertThrows(
        DataAccessException.class,
        () -> jdbc.update("update salidas_campo set descripcion='Cambio' where id=?", salida.id()));
    assertThrows(
        DataAccessException.class,
        () -> jdbc.update("delete from salidas_campo where id=?", salida.id()));
    assertThrows(
        DataAccessException.class,
        () -> jdbc.update("delete from salida_tecnicos where salida_id=?", salida.id()));
    assertThrows(
        DataAccessException.class,
        () -> jdbc.update("delete from salida_cuerpos_agua where salida_id=?", salida.id()));
    assertThrows(ReglaNegocioException.class, () -> salidas.guardar(salida));
  }

  @Test
  void noPublicaAnalisisIncompletos() {
    var m = nuevoMuestreo();
    assertThrows(
        ReglaNegocioException.class,
        () -> publicar.ejecutar(m.id(), admin.id(), "Incompleto", null));
    assertTrue(publico.buscarPublicados().isEmpty());
    assertEquals(
        0L,
        jdbc.queryForObject(
            "select count(*) from publicaciones where muestreo_id=?", Long.class, m.id()));
  }

  @Test
  void clasificacionSqlCoincideConDominioYRelacionesUnoAUno() {
    for (String valor :
        List.of("0", "0.999999", "1", "4.999999", "5", "9.999999", "10", "50", "50.000001")) {
      var m = nuevoMuestreo();
      var a = turbidez.guardar(new AnalisisTurbidez(null, m.id(), n(valor)));
      assertEquals(
          a.clasificacion().name(),
          jdbc.queryForObject(
              "select clasificacion from analisis_turbidez where id=?", String.class, a.id()));
      assertThrows(
          DataAccessException.class,
          () -> jdbc.update("insert into analisis_turbidez(muestreo_id,ntu) values (?,1)", m.id()));
    }
  }

  @Test
  void schemaFlywayCompletoSinClavesForaneasEntreServicios() {
    assertEquals(
        9L,
        jdbc.queryForObject(
            "select count(*) from flyway_schema_history where success=1", Long.class));
    assertEquals(
        18L,
        jdbc.queryForObject(
            "select count(*) from information_schema.tables where table_schema=database() and"
                + " table_type='BASE TABLE' and table_name <> 'flyway_schema_history'",
            Long.class));
    assertEquals(
        0L,
        jdbc.queryForObject(
            "select count(*) from information_schema.key_column_usage where table_schema=database()"
                + " and referenced_table_schema<>database()",
            Long.class));
  }
}
