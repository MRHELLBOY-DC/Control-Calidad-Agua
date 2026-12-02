package com.agua.admin;

import static com.agua.admin.Fixtures.*;
import static org.junit.jupiter.api.Assertions.*;

import com.agua.admin.publicaciones.domain.model.Publicacion;
import com.agua.admin.publicaciones.domain.valueobject.*;
import com.agua.admin.shared.domain.exception.*;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import java.time.LocalDateTime;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

class PublicacionesDominioTest {
  LocalDateTime fecha = LocalDateTime.of(2026, 11, 29, 15, 0);

  Publicacion publicada() {
    return new Publicacion(
        77L, 50L, "Titulo", "Articulo", 1L, fecha, 10L, fecha, EstadoPublicacion.PUBLICADA);
  }

  @Test
  void creaSinArticulo() {
    var p = Publicacion.crear(50L, " Titulo ", null, usuario(1, Rol.ADMINISTRADOR), fecha);
    assertEquals("Titulo", p.titulo());
    assertNull(p.articulo());
    assertEquals(EstadoPublicacion.PUBLICADA, p.estado());
  }

  @Test
  void tituloObligatorio() {
    assertThrows(
        ReglaNegocioException.class,
        () -> Publicacion.crear(50L, " ", null, usuario(1, Rol.ADMINISTRADOR), fecha));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"<script>alert(1)</script>", "<img src=x onerror=alert(1)>", "<b>Articulo</b>"})
  void noAdmiteHtml(String articulo) {
    assertThrows(
        ReglaNegocioException.class,
        () -> publicada().editar("Titulo", articulo, usuario(1, Rol.ADMINISTRADOR), fecha));
  }

  @Test
  void permiteTextoPlanoYComparaciones() {
    assertDoesNotThrow(() -> new ContenidoInformativo("Comparacion", "NTU < 5 y caudal > 0"));
  }

  @Test
  void articuloOpcionalVacioNormalizado() {
    assertNull(new ContenidoInformativo("Titulo", "  ").articulo());
  }

  @Test
  void noPublicaTecnico() {
    assertThrows(
        ReglaNegocioException.class,
        () -> Publicacion.crear(50L, "Titulo", null, usuario(2, Rol.TECNICO), fecha));
  }

  @Test
  void editaSoloContenidoInformativo() {
    var p = publicada();
    var nueva = p.editar("Nuevo", "Texto", usuario(1, Rol.ADMINISTRADOR), fecha.plusHours(1));
    assertEquals(p.id(), nueva.id());
    assertEquals(p.muestreoId(), nueva.muestreoId());
    assertEquals(p.cuerpoAguaId(), nueva.cuerpoAguaId());
    assertEquals(p.administradorId(), nueva.administradorId());
    assertEquals("Nuevo", nueva.titulo());
  }

  @Test
  void retiraYRepublicaMismaIdentidad() {
    var retirada = publicada().retirar(usuario(1, Rol.ADMINISTRADOR), fecha.plusHours(1));
    assertEquals(EstadoPublicacion.RETIRADA, retirada.estado());
    var rep = retirada.republicar(usuario(1, Rol.ADMINISTRADOR), fecha.plusHours(2));
    assertEquals(publicada().id(), rep.id());
    assertEquals(fecha.plusHours(2), rep.publicadoEn());
  }

  @Test
  void rechazaTransicionesDuplicadas() {
    assertThrows(
        ConflictoRecursoException.class,
        () -> publicada().republicar(usuario(1, Rol.ADMINISTRADOR), fecha));
    var retirada = publicada().retirar(usuario(1, Rol.ADMINISTRADOR), fecha);
    assertThrows(
        ConflictoRecursoException.class,
        () -> retirada.retirar(usuario(1, Rol.ADMINISTRADOR), fecha));
  }

  @ParameterizedTest
  @EnumSource(com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.class)
  void soloPublicaAprobado(com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo estado) {
    if (estado == com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.APROBADO)
      assertDoesNotThrow(() -> Publicacion.exigirPublicable(estado, true));
    else
      assertThrows(
          ConflictoRecursoException.class, () -> Publicacion.exigirPublicable(estado, true));
  }

  @Test
  void analisisCompletosObligatorios() {
    assertThrows(
        ConflictoRecursoException.class,
        () ->
            Publicacion.exigirPublicable(
                com.agua.admin.muestreos.domain.valueobject.EstadoMuestreo.APROBADO, false));
  }
}
