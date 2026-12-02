package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.*;
import com.agua.admin.usuarios.infrastructure.configuration.JwtConfiguration;
import com.agua.admin.usuarios.infrastructure.security.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

class JwtTest {
  final Clock clock = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);
  final JwtSettings settings =
      new JwtSettings(Base64.getDecoder().decode(TestJwtSecret.VALUE), "agua", "backend", 3600);
  final JwtConfiguration config = new JwtConfiguration();

  @Test
  void firmaYValidaClaims() {
    var token =
        new JwtTokenAdapter(config.jwtEncoder(settings), settings, clock)
            .emitir(new IdentidadUsuario(1L, "Ana", "a@example.test", Rol.ADMINISTRADOR, 3));
    var jwt = config.jwtDecoder(settings, clock).decode(token.valor());
    assertEquals("1", jwt.getSubject());
    assertEquals("ADMINISTRADOR", jwt.getClaimAsString("rol"));
    assertEquals(3600, token.expiresIn());
    assertEquals(clock.instant().plusSeconds(3600), jwt.getExpiresAt());
    assertEquals(3, ((Number) jwt.getClaim("ver")).longValue());
  }

  String emitir(Instant exp, String issuer, List<String> aud) {
    var claims =
        JwtClaimsSet.builder()
            .subject("1")
            .issuer(issuer)
            .audience(aud)
            .issuedAt(clock.instant().minusSeconds(7200))
            .expiresAt(exp)
            .claim("ver", 0)
            .build();
    return config
        .jwtEncoder(settings)
        .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
  }

  @Test
  void rechazaExpirado() {
    assertThrows(
        JwtException.class,
        () ->
            config
                .jwtDecoder(settings, clock)
                .decode(emitir(clock.instant().minusSeconds(1), "agua", List.of("backend"))));
  }

  @Test
  void rechazaIssuerYAudienceIncorrectos() {
    assertThrows(
        JwtException.class,
        () ->
            config
                .jwtDecoder(settings, clock)
                .decode(emitir(clock.instant().plusSeconds(100), "otro", List.of("backend"))));
    assertThrows(
        JwtException.class,
        () ->
            config
                .jwtDecoder(settings, clock)
                .decode(emitir(clock.instant().plusSeconds(100), "agua", List.of("otro"))));
  }

  @Test
  void rechazaFirmaManipulada() {
    String token = emitir(clock.instant().plusSeconds(100), "agua", List.of("backend"));
    var partes = token.split("\\.");
    String invalido =
        partes[0]
            + "."
            + partes[1]
            + "."
            + (partes[2].startsWith("A") ? "B" : "A")
            + partes[2].substring(1);
    assertThrows(JwtException.class, () -> config.jwtDecoder(settings, clock).decode(invalido));
  }

  @Test
  void claimsSinExpNoSonValidos() {
    var c =
        JwtClaimsSet.builder()
            .subject("1")
            .issuer("agua")
            .audience(List.of("backend"))
            .issuedAt(clock.instant())
            .claim("ver", 0)
            .build();
    var token =
        config
            .jwtEncoder(settings)
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), c))
            .getTokenValue();
    assertThrows(JwtException.class, () -> config.jwtDecoder(settings, clock).decode(token));
  }

  @Test
  void converterRechazaUsuarioDadoDeBajaOVersionAnterior() {
    var repo = mock(UsuarioRepository.class);
    var u = Fixtures.usuario(1, Rol.ADMINISTRADOR);
    var jwt =
        Jwt.withTokenValue("test").header("alg", "HS256").subject("1").claim("ver", 0).build();
    when(repo.buscarPorId(1L))
        .thenReturn(
            Optional.of(
                u.cambiarEstado(EstadoUsuario.INACTIVO, LocalDateTime.of(2026, 12, 1, 0, 0))));
    assertThrows(BadCredentialsException.class, () -> new UsuarioJwtConverter(repo).convert(jwt));
    when(repo.buscarPorId(1L))
        .thenReturn(
            Optional.of(
                u.editar(
                    u.nombre(),
                    u.apellido(),
                    u.correo(),
                    u.rol(),
                    u.passwordHash(),
                    LocalDateTime.of(2026, 12, 1, 0, 0))));
    assertThrows(BadCredentialsException.class, () -> new UsuarioJwtConverter(repo).convert(jwt));
  }

  @Test
  void claveDebilEsRechazada() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new JwtSettings(new byte[16], "agua", "backend", 3600));
  }

  @Test
  void expEnElInstanteActualYaEstaVencido() {
    assertThrows(
        JwtException.class,
        () ->
            config
                .jwtDecoder(settings, clock)
                .decode(emitir(clock.instant(), "agua", List.of("backend"))));
  }

  @Test
  void autoridadesProvienenDeBaseYNoDelClaimRol() {
    var repo = mock(UsuarioRepository.class);
    var u = Fixtures.usuario(1, Rol.TECNICO);
    when(repo.buscarPorId(1L)).thenReturn(Optional.of(u));
    var jwt =
        Jwt.withTokenValue("test")
            .header("alg", "HS256")
            .subject("1")
            .claim("ver", 0)
            .claim("rol", "ADMINISTRADOR")
            .build();
    var auth = new UsuarioJwtConverter(repo).convert(jwt);
    assertEquals(
        List.of("ROLE_TECNICO"), auth.getAuthorities().stream().map(Object::toString).toList());
  }
}
