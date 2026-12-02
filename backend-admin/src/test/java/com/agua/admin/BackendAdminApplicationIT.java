package com.agua.admin;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

/** Smoke test del contexto con MySQL real, sin SpringExtension (requiere JUnit 6 en Spring 7). */
class BackendAdminApplicationIT {
  @Test
  void contextLoads() {
    try (var context =
        new SpringApplicationBuilder(BackendAdminApplication.class)
            .web(WebApplicationType.NONE)
            .run("--app.jwt.secret=" + TestJwtSecret.VALUE)) {
      assertTrue(context.isActive());
      assertNotNull(context.getBean(jakarta.persistence.EntityManagerFactory.class));
    }
  }
}
