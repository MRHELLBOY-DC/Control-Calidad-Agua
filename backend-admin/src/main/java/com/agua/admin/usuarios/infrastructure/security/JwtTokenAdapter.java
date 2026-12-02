package com.agua.admin.usuarios.infrastructure.security;

import com.agua.admin.usuarios.domain.model.IdentidadUsuario;
import com.agua.admin.usuarios.domain.port.TokenEmisor;
import com.agua.admin.usuarios.domain.valueobject.TokenAcceso;
import java.time.Clock;
import java.util.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenAdapter implements TokenEmisor {
  private final JwtEncoder encoder;
  private final JwtSettings settings;
  private final Clock clock;

  public JwtTokenAdapter(JwtEncoder encoder, JwtSettings settings, Clock clock) {
    this.encoder = encoder;
    this.settings = settings;
    this.clock = clock;
  }

  public TokenAcceso emitir(IdentidadUsuario u) {
    var ahora = clock.instant();
    var claims =
        JwtClaimsSet.builder()
            .issuer(settings.issuer())
            .audience(List.of(settings.audience()))
            .subject(u.id().toString())
            .issuedAt(ahora)
            .expiresAt(ahora.plusSeconds(settings.segundos()))
            .id(UUID.randomUUID().toString())
            .claim("rol", u.rol().name())
            .claim("ver", u.tokenVersion())
            .build();
    return new TokenAcceso(
        encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue(),
        settings.segundos());
  }
}
