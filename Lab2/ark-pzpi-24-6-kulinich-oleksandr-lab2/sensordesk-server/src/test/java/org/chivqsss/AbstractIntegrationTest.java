package org.chivqsss;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Базовий клас інтеграційних тестів: спільний контейнер PostgreSQL,
 * скидання бази до демо-стану перед кожним тестом (Flyway clean + migrate).
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    protected static final String DEMO_TENANT = "11111111-1111-1111-1111-111111111111";
    protected static final String OTHER_TENANT = "11111111-1111-1111-1111-111111111112";
    protected static final String SITE_ID = "33333333-3333-3333-3333-333333333331";
    protected static final String PROFILE_ID = "44444444-4444-4444-4444-444444444441";
    protected static final String POST_1 = "55555555-5555-5555-5555-555555555551";
    protected static final String POST_2 = "55555555-5555-5555-5555-555555555552";
    protected static final String POST_3 = "55555555-5555-5555-5555-555555555553";
    protected static final String TECHNICIAN_ID = "22222222-2222-2222-2222-222222222223";
    protected static final String TICKET_2 = "88888888-8888-8888-8888-888888888882";
    protected static final String VISIT_1 = "99999999-9999-9999-9999-999999999991";
    protected static final String DEVICE_KEY_1 = "sensordesk-demo-key-001";
    protected static final String PASSWORD = "Passw0rd!";

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static final Path BACKUP_DIR;

    static {
        POSTGRES.start();
        try {
            BACKUP_DIR = Files.createTempDirectory("sensordesk-backups-");
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.clean-disabled", () -> "false");
        registry.add("sensordesk.backup.dir", BACKUP_DIR::toString);
        registry.add("sensordesk.backup.container", POSTGRES::getContainerId);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    private Flyway flyway;

    @BeforeEach
    void resetDatabase() {
        flyway.clean();
        flyway.migrate();
    }

    /**
     * Виконує вхід і повертає access-токен користувача.
     */
    protected String tokenFor(String email) throws Exception {
        String body = objectMapper.writeValueAsString(new LoginBody(email, PASSWORD));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("accessToken").asText();
    }

    protected String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    protected UUID newId() {
        return UUID.randomUUID();
    }

    private record LoginBody(String email, String password) {
    }
}
