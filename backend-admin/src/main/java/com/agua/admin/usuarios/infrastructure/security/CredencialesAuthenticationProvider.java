package com.agua.admin.usuarios.infrastructure.security;

import com.agua.admin.usuarios.application.usecase.AutenticarUsuario;
import com.agua.admin.usuarios.domain.exception.CredencialesInvalidasException;
import java.util.List;
import org.springframework.security.authentication.*;
import org.springframework.security.core.*;

public class CredencialesAuthenticationProvider implements AuthenticationProvider {
  private final AutenticarUsuario autenticar;

  public CredencialesAuthenticationProvider(AutenticarUsuario autenticar) {
    this.autenticar = autenticar;
  }

  public Authentication authenticate(Authentication a) {
    try {
      Object credenciales = a.getCredentials();
      char[] password =
          credenciales instanceof char[] chars
              ? chars
              : credenciales instanceof String texto ? texto.toCharArray() : new char[0];
      var u = autenticar.ejecutar(a.getName(), password);
      return UsernamePasswordAuthenticationToken.authenticated(
          u,
          null,
          List.of(
              new org.springframework.security.core.authority.SimpleGrantedAuthority(
                  "ROLE_" + u.rol())));
    } catch (CredencialesInvalidasException ex) {
      throw new BadCredentialsException("Credenciales invalidas");
    }
  }

  public boolean supports(Class<?> tipo) {
    return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
  }
}
