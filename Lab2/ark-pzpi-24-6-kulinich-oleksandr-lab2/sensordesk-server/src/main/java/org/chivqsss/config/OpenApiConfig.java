package org.chivqsss.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Конфігурація специфікації OpenAPI та інтерфейсу Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";
    private static final String DEVICE_SCHEME = "deviceKey";

    @Bean
    public OpenAPI sensorDeskOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SensorDesk API")
                        .version("1.0.0")
                        .description("REST API серверної частини системи моніторингу та обслуговування сенсорних постів. "
                                + "Автентифікація користувачів — JWT (Bearer), пристроїв — ключ поста (X-Device-Key).")
                        .contact(new Contact().name("Кулініч Олександр").email("admin@sensordesk.local")))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT"))
                        .addSecuritySchemes(DEVICE_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Device-Key")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
