package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка життєвого циклу заявки: створення, призначення, переходи станів, дедуплікація.
 */
class TicketApiTest extends AbstractIntegrationTest {

    private Map<String, Object> ticketBody(String postId) {
        return Map.of("postId", postId, "type", "MANUAL", "priority", "HIGH",
                "title", "Тестова заявка", "description", "Опис", "targetResponseMinutes", 60);
    }

    private String createTicket(String token, String postId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(ticketBody(postId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEW"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private void changeStatus(String token, String id, String target, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/v1/tickets/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", target))))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void fullLifecycle() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicket(token, POST_1);

        mockMvc.perform(post("/api/v1/tickets/" + id + "/assign")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assigneeId").value(TECHNICIAN_ID));

        changeStatus(token, id, "SCHEDULED", 200);
        changeStatus(token, id, "IN_PROGRESS", 200);
        changeStatus(token, id, "AWAITING_VERIFICATION", 200);
        // без перевірки відновлення DONE не ставиться — заявка повертається в IN_PROGRESS
        mockMvc.perform(post("/api/v1/tickets/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DONE"))))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/tickets/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void invalidTransitionIsRejected() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicket(token, POST_1);
        changeStatus(token, id, "DONE", 409);
    }

    @Test
    void duplicateOpenTicketIsRejected() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        createTicket(token, POST_1);
        mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(ticketBody(POST_1))))
                .andExpect(status().isConflict());
    }

    @Test
    void assigneeMustBeTechnician() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicket(token, POST_1);
        mockMvc.perform(post("/api/v1/tickets/" + id + "/assign")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", "22222222-2222-2222-2222-222222222222"))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void cannotAssignTwoTechnicians() throws Exception {
        String adminToken = tokenFor("admin@sensordesk.local");
        String dispatcherToken = tokenFor("dispatcher@sensordesk.local");
        String newTech = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "tech2@sensordesk.local", "password", PASSWORD,
                                "fullName", "Другий Технік", "role", "TECHNICIAN"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String tech2Id = objectMapper.readTree(newTech).get("id").asText();

        String id = createTicket(dispatcherToken, POST_1);
        mockMvc.perform(post("/api/v1/tickets/" + id + "/assign")
                        .header("Authorization", "Bearer " + dispatcherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/tickets/" + id + "/assign")
                        .header("Authorization", "Bearer " + dispatcherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", tech2Id))))
                .andExpect(status().isConflict());
    }

    @Test
    void searchFiltersByStatus() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/tickets").param("status", "ASSIGNED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(TICKET_2));
    }
}
