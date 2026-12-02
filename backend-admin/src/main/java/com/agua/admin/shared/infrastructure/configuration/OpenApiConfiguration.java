package com.agua.admin.shared.infrastructure.configuration;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;

@Configuration
@ConditionalOnProperty(name = "springdoc.api-docs.enabled", havingValue = "true")
public class OpenApiConfiguration {
  @Bean
  OpenAPI api() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Control de Calidad de Agua")
                .version("1.0")
                .description(
                    "Articulos en texto plano. Turbidez provisional: no certifica potabilidad. API"
                        + " publica exclusivamente GET."))
        .components(
            new Components()
                .addSecuritySchemes(
                    "bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
  }

  @Bean
  OpenApiCustomizer anonimas() {
    return api -> {
      if (api.getPaths() != null)
        api.getPaths()
            .forEach(
                (path, item) -> {
                  if (path.startsWith("/api/public/") || path.equals("/api/auth/login"))
                    item.readOperations().forEach(op -> op.setSecurity(List.of()));
                });
    };
  }
}
