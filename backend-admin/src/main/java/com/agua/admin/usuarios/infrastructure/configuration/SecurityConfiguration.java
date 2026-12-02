package com.agua.admin.usuarios.infrastructure.configuration;

import com.agua.admin.usuarios.infrastructure.security.*;
import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfiguration {
  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http, UsuarioJwtConverter converter)
      throws Exception {
    var entrada =
        (org.springframework.security.web.AuthenticationEntryPoint)
            (request, response, ex) -> {
              response.setStatus(401);
              response.setHeader("WWW-Authenticate", "Bearer");
              response.setContentType("application/problem+json");
              response
                  .getWriter()
                  .write(
                      "{\"status\":401,\"title\":\"No autorizado\",\"detail\":\"Credenciales o"
                          + " token invalidos\"}");
            };
    var denegado =
        (org.springframework.security.web.access.AccessDeniedHandler)
            (request, response, ex) -> {
              response.setStatus(403);
              response.setContentType("application/problem+json");
              response.getWriter().write("{\"status\":403,\"title\":\"Acceso denegado\"}");
            };
    return http.csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .formLogin(f -> f.disable())
        .httpBasic(b -> b.disable())
        .logout(l -> l.disable())
        .authorizeHttpRequests(
            a ->
                a.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/readiness", "/actuator/health/liveness")
                    .permitAll()
                    .requestMatchers(HttpMethod.POST, "/api/auth/login")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/public/**")
                    .permitAll()
                    .requestMatchers("/api/public/**")
                    .denyAll()
                    .requestMatchers(
                        HttpMethod.GET, "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml")
                    .hasRole("ADMINISTRADOR")
                    .requestMatchers(HttpMethod.GET, "/api/tecnico/dashboard/resumen")
                    .hasRole("TECNICO")
                    .requestMatchers(HttpMethod.GET, "/api/auth/me")
                    .authenticated()
                    .requestMatchers("/api/tecnico/muestreos/**")
                    .hasRole("TECNICO")
                    .requestMatchers(HttpMethod.GET, "/api/tecnico/salidas-campo/**")
                    .hasRole("TECNICO")
                    .requestMatchers(
                        "/api/publicaciones/**",
                        "/api/reportes/**",
                        "/api/dashboard/**",
                        "/api/muestreos/**",
                        "/api/salidas-campo/**",
                        "/api/usuarios/**",
                        "/api/departamentos/**",
                        "/api/municipios/**",
                        "/api/comunidades/**",
                        "/api/cuerpos-agua/**")
                    .hasRole("ADMINISTRADOR")
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(e -> e.authenticationEntryPoint(entrada).accessDeniedHandler(denegado))
        .oauth2ResourceServer(
            o ->
                o.authenticationEntryPoint(entrada)
                    .accessDeniedHandler(denegado)
                    .jwt(j -> j.jwtAuthenticationConverter(converter)))
        .build();
  }
}
