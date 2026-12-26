package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка візитів: початок/завершення, права техніка, переходи станів.
 */
class VisitApiTest extends AbstractIntegrationTest {

    private Map<String, Object> visitBody(String technicianId) {
        return Map.of("ticketId", TICKET_2, "postId", POST_2, "technicianId", technicianId,
                "scheduledStart", Instant.now().plus(1, ChronoUnit.HOURS).toString(),
                "scheduledEnd", Instant.now().plus(2, ChronoUnit.HOURS).toString(),
                "notes", "Тестовий візит");
    }

    @Test
    void technicianStartsAndCompletesOwnVisit() throws Exception {
        String token = tokenFor("technician@sensordesk.local");
        mockMvc.perform(post("/api/v1/visits/" + VISIT_1 + "/start")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.startedAt").exists());
        mockMvc.perform(post("/api/v1/visits/" + VISIT_1 + "/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void completePlannedVisitIsRejected() throws Exception {
        String token = tokenFor("technician@sensordesk.local");
        mockMvc.perform(post("/api/v1/visits/" + VISIT_1 + "/complete")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void technicianCannotStartAnotherTechnicianVisit() throws Exception {
        String adminToken = tokenFor("admin@sensordesk.local");
        String dispatcherToken = tokenFor("dispatcher@sensordesk.local");
        String tech2 = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "tech3@sensordesk.local", "password", PASSWORD,
                                "fullName", "Третій Технік", "role", "TECHNICIAN"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String tech2Id = objectMapper.readTree(tech2).get("id").asText();

        String visit = mockMvc.perform(post("/api/v1/visits")
                        .header("Authorization", "Bearer " + dispatcherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(visitBody(tech2Id))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String visitId = objectMapper.readTree(visit).get("id").asText();

        String tech1Token = tokenFor("technician@sensordesk.local");
        mockMvc.perform(post("/api/v1/visits/" + visitId + "/start")
                        .header("Authorization", "Bearer " + tech1Token))
                .andExpect(status().isForbidden());
    }

    @Test
    void dispatcherCreatesVisit() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/visits")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(visitBody(TECHNICIAN_ID))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLANNED"));
    }

    @Test
    void technicianSeesOnlyOwnVisits() throws Exception {
        String token = tokenFor("technician@sensordesk.local");
        mockMvc.perform(get("/api/v1/visits").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(VISIT_1));
    }
}
