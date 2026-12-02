package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.muestreos.domain.model.*;
import com.agua.admin.muestreos.domain.valueobject.*;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.valueobject.EstadoSalida;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class MuestreoDominioTest {
  final LocalDateTime fecha = LocalDateTime.of(2026, 11, 29, 12, 0);

  Muestreo muestra(EstadoMuestreo e) {
    return new Muestreo(50L, fecha, "Original", 2L, 10L, 1L, e, fecha.minusHours(1), fecha);
  }

  @Test
  void registraBorradorIncompleto() {
    var m = Muestreo.registrar(salida(0), usuario(2, Rol.TECNICO), 10L, fecha, null);
    assertEquals(EstadoMuestreo.BORRADOR, m.estado());
    assertEquals(2L, m.tecnicoId());
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-11-28T23:59:59", "2026-12-01T00:00:00"})
  void fechaFueraDePeriodo(String f) {
    assertThrows(
        ReglaNegocioException.class,
        () ->
            Muestreo.registrar(
                salida(0), usuario(2, Rol.TECNICO), 10L, LocalDateTime.parse(f), null));
  }

  @ParameterizedTest
  @ValueSource(strings = {"2026-11-29T00:00:00", "2026-11-30T23:59:59.999999"})
  void fronterasInclusivasDePeriodo(String f) {
    assertDoesNotThrow(
        () ->
            Muestreo.registrar(
                salida(0), usuario(2, Rol.TECNICO), 10L, LocalDateTime.parse(f), null));
  }

  @Test
  void precisionTemporalSinRedondeo() {
    assertThrows(
        ReglaNegocioException.class,
        () -> Muestreo.registrar(salida(0), usuario(2, Rol.TECNICO), 10L, fecha.withNano(1), null));
  }

  @Test
  void validaAsignacionesYActividad() {
    assertThrows(
        ReglaNegocioException.class,
        () -> Muestreo.registrar(salida(0), usuario(3, Rol.TECNICO), 10L, fecha, null));
    assertThrows(
        ReglaNegocioException.class,
        () -> Muestreo.registrar(salida(0), usuario(2, Rol.TECNICO), 11L, fecha, null));
    var u = usuario(2, Rol.TECNICO);
    var inactivo =
        new com.agua.admin.usuarios.domain.model.Usuario(
            u.id(),
            u.nombre(),
            u.apellido(),
            u.correo(),
            u.passwordHash(),
            u.rol(),
            EstadoUsuario.INACTIVO,
            u.creadoEn(),
            u.actualizadoEn());
    assertThrows(
        ReglaNegocioException.class,
        () -> Muestreo.registrar(salida(0), inactivo, 10L, fecha, null));
  }

  @ParameterizedTest
  @EnumSource(
      value = EstadoSalida.class,
      names = {"CANCELADA", "FINALIZADA"})
  void noRegistraEnSalidaCerrada(EstadoSalida e) {
    var s = salida(0);
    var cerrada =
        new SalidaCampo(
            s.id(),
            s.descripcion(),
            s.periodo(),
            e,
            s.administrador(),
            s.tecnicos(),
            s.cuerposAguaIds(),
            0);
    assertThrows(
        ReglaNegocioException.class,
        () -> Muestreo.registrar(cerrada, usuario(2, Rol.TECNICO), 10L, fecha, null));
  }

  @ParameterizedTest
  @EnumSource(
      value = EstadoMuestreo.class,
      names = {"BORRADOR", "OBSERVADO"})
  void soloEditaEstadosCorregibles(EstadoMuestreo e) {
    assertEquals(
        "Corregido",
        muestra(e)
            .editar(fecha, "Corregido", salida(1), usuario(2, Rol.TECNICO), fecha.plusHours(1))
            .observaciones());
  }

  @ParameterizedTest
  @EnumSource(
      value = EstadoMuestreo.class,
      names = {"PENDIENTE_REVISION", "APROBADO", "PUBLICADO"})
  void bloqueaEdicionTrasEnvio(EstadoMuestreo e) {
    assertThrows(
        ReglaNegocioException.class,
        () ->
            muestra(e)
                .editar(fecha, "Cambio", salida(1), usuario(2, Rol.TECNICO), fecha.plusHours(1)));
  }

  @Test
  void exigeAmbosAnalisisCompletos() {
    var m = muestra(EstadoMuestreo.BORRADOR);
    assertThrows(ReglaNegocioException.class, () -> m.enviarRevision(null, null, fecha));
    assertThrows(
        ReglaNegocioException.class,
        () -> m.enviarRevision(new AnalisisTurbidez(1L, 50L, n("1")), null, fecha));
  }

  @Test
  void envioYCorreccionConservanIdentidadYDatos() {
    var m = muestra(EstadoMuestreo.BORRADOR);
    var t = new AnalisisTurbidez(1L, 50L, n("12.5"));
    var c = new AnalisisCaudal(1L, 50L, n("5"), n("1.5"), n(".8"));
    var pending = m.enviarRevision(t, c, fecha);
    var obs =
        pending.revisar(
            usuario(1, Rol.ADMINISTRADOR), EstadoMuestreo.OBSERVADO, "Revisar datos", fecha);
    var corrected =
        obs.editar(fecha, "Corregido", salida(1), usuario(2, Rol.TECNICO), fecha)
            .enviarRevision(t, c, fecha);
    var approved =
        corrected.revisar(usuario(1, Rol.ADMINISTRADOR), EstadoMuestreo.APROBADO, null, fecha);
    assertEquals(EstadoMuestreo.APROBADO, approved.estado());
    assertEquals(m.id(), approved.id());
    assertEquals(m.creadoEn(), approved.creadoEn());
  }

  @Test
  void observacionObligatoriaYRevisionAdministrativa() {
    var m = muestra(EstadoMuestreo.PENDIENTE_REVISION);
    assertThrows(
        ReglaNegocioException.class,
        () -> m.revisar(usuario(1, Rol.ADMINISTRADOR), EstadoMuestreo.OBSERVADO, " ", fecha));
    assertThrows(
        ReglaNegocioException.class,
        () -> m.revisar(usuario(2, Rol.TECNICO), EstadoMuestreo.APROBADO, null, fecha));
  }

  @Test
  void otroTecnicoNoPuedeConsultarNiEditar() {
    assertThrows(
        RecursoNoEncontradoException.class,
        () -> muestra(EstadoMuestreo.BORRADOR).exigirPropietario(usuario(3, Rol.TECNICO)));
  }

  @Test
  void noPublicaSinAprobacion() {
    assertThrows(ReglaNegocioException.class, () -> muestra(EstadoMuestreo.BORRADOR).publicar());
    assertEquals(EstadoMuestreo.PUBLICADO, muestra(EstadoMuestreo.APROBADO).publicar().estado());
  }

  @Test
  void historialExigeMotivoYTransicion() {
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new RevisionMuestreo(
                null,
                50L,
                1L,
                EstadoMuestreo.PENDIENTE_REVISION,
                EstadoMuestreo.OBSERVADO,
                null,
                fecha));
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new RevisionMuestreo(
                null, 50L, 1L, EstadoMuestreo.BORRADOR, EstadoMuestreo.APROBADO, null, fecha));
  }

  @Test
  void matrizCompletaDeTransiciones() {
    for (var from : EstadoMuestreo.values())
      for (var to : EstadoMuestreo.values()) {
        boolean valida =
            (from == EstadoMuestreo.BORRADOR || from == EstadoMuestreo.OBSERVADO)
                    && to == EstadoMuestreo.PENDIENTE_REVISION
                || from == EstadoMuestreo.PENDIENTE_REVISION
                    && (to == EstadoMuestreo.OBSERVADO || to == EstadoMuestreo.APROBADO)
                || from == EstadoMuestreo.APROBADO && to == EstadoMuestreo.PUBLICADO
                || from == EstadoMuestreo.PUBLICADO && to == EstadoMuestreo.APROBADO;
        if (valida) assertDoesNotThrow(() -> from.exigirTransicion(to));
        else assertThrows(ReglaNegocioException.class, () -> from.exigirTransicion(to));
      }
  }
}
