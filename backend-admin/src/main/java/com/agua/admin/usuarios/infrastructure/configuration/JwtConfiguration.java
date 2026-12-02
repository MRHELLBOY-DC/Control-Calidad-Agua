package com.agua.admin.usuarios.infrastructure.configuration;

import com.agua.admin.usuarios.infrastructure.security.JwtSettings;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.*;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@Configuration
public class JwtConfiguration {
  @Bean
  public JwtSettings jwtSettings(Environment env) {
    return JwtSettings.desde(env);
  }

  @Bean
  public JwtEncoder jwtEncoder(JwtSettings s) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(s.clave(), "HmacSHA256")));
  }

  @Bean
  public JwtDecoder jwtDecoder(JwtSettings s, Clock clock) {
    var decoder =
        NimbusJwtDecoder.withSecretKey(new SecretKeySpec(s.clave(), "HmacSHA256"))
            .macAlgorithm(MacAlgorithm.HS256)
            .build();
    var tiempos = new JwtTimestampValidator(Duration.ZERO);
    tiempos.setClock(clock);
    OAuth2TokenValidator<Jwt> obligatorios =
        jwt -> {
          boolean valido =
              jwt.getExpiresAt() != null
                  && jwt.getIssuedAt() != null
                  && jwt.getExpiresAt().isAfter(clock.instant())
                  && jwt.getExpiresAt().isAfter(jwt.getIssuedAt())
                  && !jwt.getIssuedAt().isAfter(clock.instant())
                  && jwt.getSubject() != null
                  && jwt.getSubject().matches("[1-9][0-9]*")
                  && jwt.getClaim("ver") instanceof Number;
          return valido
              ? OAuth2TokenValidatorResult.success()
              : OAuth2TokenValidatorResult.failure(
                  new OAuth2Error("invalid_token", "Claims obligatorios invalidos", null));
        };
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            tiempos,
            new JwtIssuerValidator(s.issuer()),
            new JwtClaimValidator<List<String>>("aud", a -> a != null && a.contains(s.audience())),
            obligatorios));
    return decoder;
  }
}
