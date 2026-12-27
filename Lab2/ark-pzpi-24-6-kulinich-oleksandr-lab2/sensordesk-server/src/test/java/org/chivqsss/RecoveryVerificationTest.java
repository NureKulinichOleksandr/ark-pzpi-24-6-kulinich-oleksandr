package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка відновлення: закриття заявки (DONE) лише після самотесту візиту,
 * стабільної телеметрії та фото-підтвердження техніка.
 */
class RecoveryVerificationTest extends AbstractIntegrationTest {

    private String createTicketAwaitingVerification(String token) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("postId", POST_1, "type", "MANUAL", "priority", "HIGH",
                                "title", "Заявка на перевірку відновлення"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(response).get("id").asText();
        mockMvc.perform(post("/api/v1/tickets/" + id + "/assign")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk());
        for (String status : List.of("SCHEDULED", "IN_PROGRESS", "AWAITING_VERIFICATION")) {
            mockMvc.perform(post("/api/v1/tickets/" + id + "/status")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("status", status))))
                    .andExpect(status().isOk());
        }
        return id;
    }

    private String createVisit(String token, String ticketId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/visits")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("ticketId", ticketId, "postId", POST_1,
                                "technicianId", TECHNICIAN_ID))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    private void completeVisit(String visitId, boolean withPhoto) throws Exception {
        String techToken = tokenFor("technician@sensordesk.local");
        mockMvc.perform(post("/api/v1/visits/" + visitId + "/start")
                        .header("Authorization", "Bearer " + techToken))
                .andExpect(status().isOk());
        if (withPhoto) {
            mockMvc.perform(post("/api/v1/visits/" + visitId + "/complete")
                            .header("Authorization", "Bearer " + techToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("photoUrl", "https://example.com/photo.jpg"))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.photoUrl").value("https://example.com/photo.jpg"));
        } else {
            mockMvc.perform(post("/api/v1/visits/" + visitId + "/complete")
                            .header("Authorization", "Bearer " + techToken))
                    .andExpect(status().isOk());
        }
    }

    private void sendSelfTest(String visitId, String result) throws Exception {
        String body = json(Map.of(
                "testId", newId().toString(),
                "visitId", visitId,
                "triggerSource", "BUTTON",
                "startedAt", Instant.now().toString(),
                "finishedAt", Instant.now().toString(),
                "checks", List.of(Map.of("name", "identity", "result", result, "critical", true))));
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    private void sendTelemetry(double... temperatures) throws Exception {
        Instant now = Instant.now();
        List<Map<String, Object>> measurements = new ArrayList<>();
        long[] offsetsSeconds = {540, 270, 0};
        for (int i = 0; i < temperatures.length; i++) {
            measurements.add(Map.of(
                    "measuredAt", now.minus(offsetsSeconds[i], ChronoUnit.SECONDS).toString(),
                    "temperatureC", temperatures[i],
                    "voltageV", 12.1,
                    "rssi", -50,
                    "online", true));
        }
        Map<String, Object> body = Map.of(
                "batchId", UUID.randomUUID().toString(),
                "deviceSentAt", now.toString(),
                "measurements", measurements);
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(body)))
                .andExpect(status().isCreated());
    }

    private void closeTicket(String token, String id, int expectedStatus) throws Exception {
        mockMvc.perform(post("/api/v1/tickets/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "DONE"))))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void closingWithoutVerificationIsRejectedAndReverts() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicketAwaitingVerification(token);

        closeTicket(token, id, 409);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void closingSucceedsWithFullVerification() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicketAwaitingVerification(token);
        String visitId = createVisit(token, id);
        completeVisit(visitId, true);
        sendSelfTest(visitId, "PASS");
        sendTelemetry(25.0, 25.2, 25.4);

        closeTicket(token, id, 200);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.closedAt").exists());
    }

    @Test
    void failedSelfTestBlocksClosing() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicketAwaitingVerification(token);
        String visitId = createVisit(token, id);
        completeVisit(visitId, true);
        sendSelfTest(visitId, "FAIL");
        sendTelemetry(25.0, 25.2, 25.4);

        closeTicket(token, id, 409);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void unstableTelemetryBlocksClosing() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicketAwaitingVerification(token);
        String visitId = createVisit(token, id);
        completeVisit(visitId, true);
        sendSelfTest(visitId, "PASS");
        sendTelemetry(25.0, 80.0, 25.4);

        closeTicket(token, id, 409);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void missingPhotoBlocksClosing() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicketAwaitingVerification(token);
        String visitId = createVisit(token, id);
        completeVisit(visitId, false);
        sendSelfTest(visitId, "PASS");
        sendTelemetry(25.0, 25.2, 25.4);

        closeTicket(token, id, 409);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }
}
