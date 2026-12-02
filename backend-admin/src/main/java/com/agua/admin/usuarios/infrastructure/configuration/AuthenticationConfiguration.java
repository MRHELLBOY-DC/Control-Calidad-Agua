package com.agua.admin.usuarios.infrastructure.configuration;

import com.agua.admin.usuarios.application.usecase.AutenticarUsuario;
import com.agua.admin.usuarios.infrastructure.security.CredencialesAuthenticationProvider;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.*;

@Configuration
public class AuthenticationConfiguration {
  @Bean
  public AuthenticationManager authenticationManager(AutenticarUsuario auth) {
    return new ProviderManager(new CredencialesAuthenticationProvider(auth));
  }
}
