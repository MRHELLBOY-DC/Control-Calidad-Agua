package com.agua.admin.usuarios.infrastructure.configuration;

import com.agua.admin.usuarios.application.usecase.RegistrarUsuario;
import com.agua.admin.usuarios.domain.port.UsuarioRepository;
import com.agua.admin.usuarios.domain.valueobject.Rol;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

@Configuration
public class BootstrapAdminConfiguration {
  @Bean
  @ConditionalOnProperty(name = "app.bootstrap-admin.enabled", havingValue = "true")
  public ApplicationRunner bootstrapAdmin(
      RegistrarUsuario registrar, UsuarioRepository usuarios, Environment env) {
    return args -> {
      if (usuarios.contar() != 0) return;
      var password = env.getRequiredProperty("app.bootstrap-admin.password").toCharArray();
      registrar.ejecutar(
          env.getProperty("app.bootstrap-admin.nombre", "Administrador"),
          env.getProperty("app.bootstrap-admin.apellido", "Inicial"),
          env.getRequiredProperty("app.bootstrap-admin.email"),
          password,
          Rol.ADMINISTRADOR);
    };
  }
}
