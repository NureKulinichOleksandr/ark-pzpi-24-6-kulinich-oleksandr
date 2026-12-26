package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка адміністрування користувачів і анонімізації (GDPR).
 */
class UserApiTest extends AbstractIntegrationTest {

    @Test
    void adminCreatesUser() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "newuser@sensordesk.local", "password", PASSWORD,
                                "fullName", "Новий Користувач", "role", "DISPATCHER"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("DISPATCHER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void dispatcherCannotManageUsers() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "admin@sensordesk.local", "password", PASSWORD,
                                "fullName", "Дублікат", "role", "TECHNICIAN"))))
                .andExpect(status().isConflict());
    }

    @Test
    void deleteAnonymizesUser() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        mockMvc.perform(delete("/api/v1/users/" + TECHNICIAN_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/users/" + TECHNICIAN_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", startsWith("anonymized-")))
                .andExpect(jsonPath("$.enabled").value(false));
    }
}
