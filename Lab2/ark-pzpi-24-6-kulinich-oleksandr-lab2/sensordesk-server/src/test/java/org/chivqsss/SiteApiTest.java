package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка CRUD об'єктів, ролевих обмежень та ізоляції даних замовників.
 */
class SiteApiTest extends AbstractIntegrationTest {

    private Map<String, Object> siteBody(String name) {
        return Map.of("name", name, "address", "вул. Тестова, 1",
                "criticality", "HIGH", "timeZone", "Europe/Kyiv");
    }

    @Test
    void dispatcherCrudLifecycle() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");

        String created = mockMvc.perform(post("/api/v1/sites")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(siteBody("Новий об'єкт"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(created).get("id").asText();

        mockMvc.perform(get("/api/v1/sites/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новий об'єкт"));

        mockMvc.perform(put("/api/v1/sites/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(siteBody("Оновлений об'єкт"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Оновлений об'єкт"));

        mockMvc.perform(delete("/api/v1/sites/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/sites/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void customerCannotCreateSite() throws Exception {
        String token = tokenFor("customer@sensordesk.local");
        mockMvc.perform(post("/api/v1/sites")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(siteBody("Заборонений об'єкт"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCanReadSites() throws Exception {
        String token = tokenFor("customer@sensordesk.local");
        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void tenantDataIsIsolated() throws Exception {
        String otherToken = tokenFor("other@sensordesk.local");
        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value("33333333-3333-3333-3333-333333333332"));

        mockMvc.perform(get("/api/v1/sites/" + SITE_ID).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void validationRejectsBlankName() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/sites")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "", "criticality", "LOW"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }
}
