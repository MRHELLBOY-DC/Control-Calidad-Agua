package com.agua.admin.usuarios.infrastructure.security;

import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.EstadoUsuario;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class UsuarioJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {
  private final UsuarioRepository usuarios;

  public UsuarioJwtConverter(UsuarioRepository usuarios) {
    this.usuarios = usuarios;
  }

  public AbstractAuthenticationToken convert(Jwt jwt) {
    Long id;
    try {
      id = Long.valueOf(jwt.getSubject());
    } catch (RuntimeException ex) {
      throw new BadCredentialsException("Token invalido");
    }
    var u =
        usuarios.buscarPorId(id).orElseThrow(() -> new BadCredentialsException("Token invalido"));
    Object version = jwt.getClaim("ver");
    if (u.estado() != EstadoUsuario.ACTIVO
        || !(version instanceof Number n)
        || n.longValue() != u.tokenVersion()) throw new BadCredentialsException("Token invalido");
    return new JwtAuthenticationToken(
        jwt, List.of(new SimpleGrantedAuthority("ROLE_" + u.rol().name())), id.toString());
  }
}
