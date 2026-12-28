/*
 * ======================================================================
 * FILE: OpenApiConfig.java
 * Configures Swagger / OpenAPI documentation at http://localhost:8080/swagger-ui.html.
 * Adds a "bearer" JWT security scheme so you can click "Authorize", paste a token
 * and try any endpoint from the browser.
 * ======================================================================
 */
package in.lnmiit.grantflow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI at /swagger-ui.html documents IGrantFlowAPI (A7 §3.4). */
@Configuration
public class OpenApiConfig {

    /** Builds the API title/description and the JWT security scheme shown in Swagger. */
    @Bean
    public OpenAPI grantFlowOpenApi() {
        return new OpenAPI()
                .info(new Info().title("GrantFlow API").version("1.0")
                        .description("Seed Grant Management System - CS314 Team T084"))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
