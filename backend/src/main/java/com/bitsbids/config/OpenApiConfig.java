package com.bitsbids.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bitsbidsOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BITSbids API")
                        .description("Student-to-student bidding platform API")
                        .version("0.0.1")
                        .contact(new Contact().name("BITSbids Team")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Auth"))
                .schemaRequirement("Bearer Auth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT"));
    }
}
