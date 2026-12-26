package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка CRUD постів, інструкцій і захисту ключа пристрою.
 */
class PostApiTest extends AbstractIntegrationTest {

    private Map<String, Object> postBody(String serial) {
        return Map.of("siteId", SITE_ID, "thresholdProfileId", PROFILE_ID,
                "name", "Тестовий пост", "serialNumber", serial, "model", "ESP32",
                "deviceKey", "test-device-key");
    }

    @Test
    void dispatcherCreatesPostWithoutExposingKey() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(postBody("SD-TEST-" + newId()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.deviceKeyHash").doesNotExist())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void duplicateSerialIsRejected() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(postBody("SD-001"))))
                .andExpect(status().isConflict());
    }

    @Test
    void instructionIsVersioned() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(put("/api/v1/posts/" + POST_1 + "/instruction")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "Оновлена інструкція"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));
        mockMvc.perform(get("/api/v1/posts/" + POST_1 + "/instruction")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Оновлена інструкція"));
    }

    @Test
    void customerCannotCreatePost() throws Exception {
        String token = tokenFor("customer@sensordesk.local");
        mockMvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(postBody("SD-CUST"))))
                .andExpect(status().isForbidden());
    }
}
