package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка приймання телеметрії: ідемпотентність, автентифікація пристрою, валідація.
 */
class TelemetryApiTest extends AbstractIntegrationTest {

    private Map<String, Object> batchBody(UUID batchId, double temperature) {
        return Map.of(
                "batchId", batchId.toString(),
                "deviceSentAt", Instant.now().toString(),
                "measurements", List.of(Map.of(
                        "measuredAt", Instant.now().toString(),
                        "temperatureC", temperature,
                        "voltageV", 12.1,
                        "rssi", -50,
                        "online", true)));
    }

    @Test
    void ingestNewBatch() throws Exception {
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(newId(), 25.0))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.duplicate").value(false))
                .andExpect(jsonPath("$.measurementCount").value(1));
    }

    @Test
    void duplicateBatchIsIdempotent() throws Exception {
        UUID batchId = newId();
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(batchId, 25.0))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(batchId, 25.0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicate").value(true));

        String token = tokenFor("dispatcher@sensordesk.local");
        String from = Instant.now().minus(1, ChronoUnit.HOURS).toString();
        String to = Instant.now().plus(1, ChronoUnit.HOURS).toString();
        mockMvc.perform(get("/api/v1/posts/" + POST_1 + "/telemetry")
                        .param("from", from).param("to", to)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4));
    }

    @Test
    void invalidDeviceKeyIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(newId(), 25.0))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingDeviceKeyIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(newId(), 25.0))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void outOfRangeMeasurementIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(newId(), 500.0))))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void userCannotIngestTelemetry() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(newId(), 25.0))))
                .andExpect(status().isForbidden());
    }
}
