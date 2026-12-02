package com.agua.files.archivos.infrastructure.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class ServiceSecurityConfiguration {
  @Bean
  org.springframework.security.core.userdetails.UserDetailsService sinUsuarios() {
    return username -> {
      throw new org.springframework.security.core.userdetails.UsernameNotFoundException(
          "Sin usuarios locales");
    };
  }

  @Bean
  SecurityFilterChain seguridad(HttpSecurity http, @Value("${app.files.service-key}") String secret)
      throws Exception {
    if (secret == null || secret.length() < 32)
      throw new IllegalStateException("FILE_SERVICE_KEY requiere al menos 32 caracteres");
    byte[] esperado = secret.getBytes(StandardCharsets.UTF_8);
    var filtro =
        new OncePerRequestFilter() {
          protected void doFilterInternal(
              HttpServletRequest req, HttpServletResponse res, FilterChain chain)
              throws ServletException, IOException {
            String key = req.getHeader("X-Service-Key");
            if (key != null
                && MessageDigest.isEqual(esperado, key.getBytes(StandardCharsets.UTF_8))) {
              var ctx = SecurityContextHolder.createEmptyContext();
              ctx.setAuthentication(
                  new UsernamePasswordAuthenticationToken(
                      "backend-admin", null, List.of(new SimpleGrantedAuthority("ROLE_SERVICE"))));
              SecurityContextHolder.setContext(ctx);
            }
            chain.doFilter(req, res);
          }
        };
    return http.csrf(c -> c.disable())
        .formLogin(c -> c.disable())
        .httpBasic(c -> c.disable())
        .logout(c -> c.disable())
        .sessionManagement(c -> c.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(
            a ->
                a.dispatcherTypeMatchers(DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers("/actuator/health")
                    .permitAll()
                    .requestMatchers("/api/files/**")
                    .hasRole("SERVICE")
                    .anyRequest()
                    .denyAll())
        .exceptionHandling(
            e ->
                e.authenticationEntryPoint(
                    (q, s, x) -> {
                      s.setStatus(401);
                      s.setContentType("application/problem+json");
                      s.getWriter()
                          .write(
                              "{\"status\":401,\"detail\":\"Credencial de servicio requerida\"}");
                    }))
        .addFilterBefore(filtro, UsernamePasswordAuthenticationFilter.class)
        .build();
  }
}
