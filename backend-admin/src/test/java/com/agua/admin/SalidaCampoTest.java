package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.muestreos.domain.model.Muestreo;
import com.agua.admin.salidascampo.domain.model.SalidaCampo;
import com.agua.admin.salidascampo.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.ReglaNegocioException;
import com.agua.admin.usuarios.domain.model.Usuario;
import com.agua.admin.usuarios.domain.valueobject.*;
import java.time.*;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SalidaCampoTest {
  @Test
  void permiteUnSoloDia() {
    var dia = LocalDate.now();
    assertDoesNotThrow(() -> new PeriodoSalida(dia, dia));
  }

  @Test
  void rechazaFinAnterior() {
    var dia = LocalDate.now();
    assertThrows(ReglaNegocioException.class, () -> new PeriodoSalida(dia, dia.minusDays(1)));
  }

  @Test
  void editaSinMuestreos() {
    var s = salida(0);
    assertEquals(
        "Nueva descripcion",
        s.editar("Nueva descripcion", s.periodo(), s.estado(), s.tecnicos(), s.cuerposAguaIds())
            .descripcion());
  }

  @Test
  void bloqueaEdicionYEliminacionConMuestreos() {
    var s = salida(1);
    assertThrows(ReglaNegocioException.class, s::exigirEliminable);
    assertThrows(
        ReglaNegocioException.class,
        () -> s.editar("Cambio", s.periodo(), s.estado(), s.tecnicos(), s.cuerposAguaIds()));
  }

  @Test
  void noAsignaAdministradoresComoTecnicos() {
    var s = salida(0);
    assertThrows(
        ReglaNegocioException.class,
        () ->
            new SalidaCampo(
                s.id(),
                s.descripcion(),
                s.periodo(),
                s.estado(),
                s.administrador(),
                Set.of(s.administrador()),
                s.cuerposAguaIds(),
                0));
  }

  @Test
  void permiteMuestreoDeTecnicoAsignado() {
    var s = salida(0);
    assertEquals(
        2L,
        Muestreo.registrar(
                s, usuario(2, Rol.TECNICO), 10L, s.periodo().inicio().atTime(10, 0), null)
            .tecnicoId());
  }

  @Test
  void rechazaTecnicoNoAsignado() {
    assertThrows(
        ReglaNegocioException.class, () -> salida(0).validarMuestreo(usuario(3, Rol.TECNICO), 10L));
  }

  @Test
  void rechazaCuerpoNoAsignado() {
    assertThrows(
        ReglaNegocioException.class, () -> salida(0).validarMuestreo(usuario(2, Rol.TECNICO), 11L));
  }

  @Test
  void rechazaTecnicoInactivo() {
    var u = usuario(2, Rol.TECNICO);
    var inactivo =
        new Usuario(
            u.id(),
            u.nombre(),
            u.apellido(),
            u.correo(),
            u.passwordHash(),
            u.rol(),
            EstadoUsuario.INACTIVO,
            u.creadoEn(),
            u.actualizadoEn());
    assertThrows(ReglaNegocioException.class, () -> salida(0).validarMuestreo(inactivo, 10L));
  }

  @Test
  void rechazaSalidaCancelada() {
    var s = salida(0);
    var cancelada =
        s.editar(
            s.descripcion(), s.periodo(), EstadoSalida.CANCELADA, s.tecnicos(), s.cuerposAguaIds());
    assertThrows(
        ReglaNegocioException.class, () -> cancelada.validarMuestreo(usuario(2, Rol.TECNICO), 10L));
  }
}
