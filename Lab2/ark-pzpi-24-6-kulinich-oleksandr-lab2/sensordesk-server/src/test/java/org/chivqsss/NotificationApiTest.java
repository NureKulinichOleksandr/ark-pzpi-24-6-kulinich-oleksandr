package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка push-сповіщень: автоматичні заявки, призначення техніка, невдала перевірка.
 */
class NotificationApiTest extends AbstractIntegrationTest {

    private String createTicket(String token) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("postId", POST_1, "type", "MANUAL", "priority", "HIGH",
                                "title", "Сповіщення-тест"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    @Test
    void autoTicketNotifiesDispatchers() throws Exception {
        Map<String, Object> batch = Map.of(
                "batchId", UUID.randomUUID().toString(),
                "deviceSentAt", Instant.now().toString(),
                "measurements", List.of(Map.of(
                        "measuredAt", Instant.now().toString(),
                        "temperatureC", 55.0,
                        "voltageV", 12.1,
                        "rssi", -50,
                        "online", true)));
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batch)))
                .andExpect(status().isCreated());

        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/notifications").header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.content[*].type", hasItem("TICKET_CREATED")));
    }

    @Test
    void assignmentNotifiesTechnicianAndMarkRead() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        String ticketId = createTicket(dispatcher);
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/assign")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk());

        String technician = tokenFor("technician@sensordesk.local");
        String response = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + technician))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].type").value("TICKET_ASSIGNED"))
                .andReturn().getResponse().getContentAsString();
        String notificationId = objectMapper.readTree(response).get("content").get(0).get("id").asText();

        mockMvc.perform(post("/api/v1/notifications/" + notificationId + "/read")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/notifications/" + notificationId + "/read")
                        .header("Authorization", "Bearer " + technician))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.readAt").exists());
    }

    @Test
    void verificationFailureNotifiesAssignee() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        String ticketId = createTicket(dispatcher);
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/assign")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk());
        for (String status : List.of("SCHEDULED", "IN_PROGRESS", "AWAITING_VERIFICATION")) {
            mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/status")
                            .header("Authorization", "Bearer " + dispatcher)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("status", status))))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DONE"))))
                .andExpect(status().isConflict());

        String technician = tokenFor("technician@sensordesk.local");
        mockMvc.perform(get("/api/v1/notifications").header("Authorization", "Bearer " + technician))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].type", hasItem("VERIFICATION_FAILED")));
    }
}
