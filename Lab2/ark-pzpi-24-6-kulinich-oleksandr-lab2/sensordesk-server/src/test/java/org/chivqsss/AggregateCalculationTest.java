package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка розрахунку добових агрегатів телеметрії та простоїв.
 */
class AggregateCalculationTest extends AbstractIntegrationTest {

    private Map<String, Object> measurement(Instant measuredAt, double temperature, double voltage, boolean online) {
        return Map.of(
                "measuredAt", measuredAt.toString(),
                "temperatureC", temperature,
                "voltageV", voltage,
                "rssi", -50,
                "online", online);
    }

    @Test
    void recalculateBuildsAggregateWithDowntime() throws Exception {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).minusDays(2);
        Instant base = date.atTime(10, 0).toInstant(ZoneOffset.UTC);
        Map<String, Object> batch = Map.of(
                "batchId", UUID.randomUUID().toString(),
                "deviceSentAt", base.plus(20, ChronoUnit.MINUTES).toString(),
                "measurements", List.of(
                        measurement(base, 20.0, 12.0, true),
                        measurement(base.plus(5, ChronoUnit.MINUTES), 21.0, 11.9, false),
                        measurement(base.plus(15, ChronoUnit.MINUTES), 22.0, 12.1, true)));
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batch)))
                .andExpect(status().isCreated());

        String admin = tokenFor("admin@sensordesk.local");
        mockMvc.perform(post("/api/v1/admin/aggregates/recalculate")
                        .param("date", date.toString())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(date.toString()))
                .andExpect(jsonPath("$.posts").value(greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/v1/posts/" + POST_1 + "/aggregates")
                        .param("from", date.toString())
                        .param("to", date.toString())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].aggregateDate").value(date.toString()))
                .andExpect(jsonPath("$[0].avgTempC", closeTo(21.0, 0.01)))
                .andExpect(jsonPath("$[0].minTempC", closeTo(20.0, 0.01)))
                .andExpect(jsonPath("$[0].maxTempC", closeTo(22.0, 0.01)))
                .andExpect(jsonPath("$[0].avgVoltageV", closeTo(12.0, 0.01)))
                .andExpect(jsonPath("$[0].minVoltageV", closeTo(11.9, 0.01)))
                .andExpect(jsonPath("$[0].maxVoltageV", closeTo(12.1, 0.01)))
                .andExpect(jsonPath("$[0].sampleCount").value(3))
                .andExpect(jsonPath("$[0].downtimeMinutes").value(10));

        // повторний перерахунок оновлює той самий рядок (unique post_id + aggregate_date)
        mockMvc.perform(post("/api/v1/admin/aggregates/recalculate")
                        .param("date", date.toString())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/posts/" + POST_1 + "/aggregates")
                        .param("from", date.toString())
                        .param("to", date.toString())
                        .header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void recalculateIsForbiddenForDispatcher() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/admin/aggregates/recalculate")
                        .param("date", LocalDate.now(ZoneOffset.UTC).toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
