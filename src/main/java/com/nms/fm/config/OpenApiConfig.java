package com.nms.fm.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger UI configuration.
 * Accessible at: http://localhost:8080/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI faultManagementOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Fault Management NBI Flow REST API")
                        .description("""
                                Network Management System (NMS) — Fault Management (FM) NBI Flow API.
                                
                                Provides endpoints to:
                                - Log network fault events
                                - Query, filter, and clear faults
                                - Monitor active faults and severity distribution
                                - Auto-simulate fault events every 30 seconds
                                
                                Built with Spring Boot 3, H2 in-memory database, and SpringDoc OpenAPI.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("NMS Engineering Team")
                                .email("nms-support@example.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
