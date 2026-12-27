package org.chivqsss;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.domains.TicketType;
import org.chivqsss.repository.TicketRepository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка налаштувань бізнес-логіки: матриця пріоритетів і SLA-хвилини.
 */
class BusinessSettingsTest extends AbstractIntegrationTest {

    @Autowired
    private TicketRepository ticketRepository;

    private JsonNode getSettings(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/admin/settings/rules")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private void updateSettings(String token, JsonNode settings, int expectedStatus) throws Exception {
        mockMvc.perform(put("/api/v1/admin/settings/rules")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(settings)))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void adminGetsDefaultRuleSettings() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        mockMvc.perform(get("/api/v1/admin/settings/rules").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priorities.OVERHEAT.CRITICAL").value("CRITICAL"))
                .andExpect(jsonPath("$.priorities.UNDERVOLTAGE.CRITICAL").value("HIGH"))
                .andExpect(jsonPath("$.priorities.OFFLINE.LOW").value("MEDIUM"))
                .andExpect(jsonPath("$.responseMinutes.CRITICAL").value(15))
                .andExpect(jsonPath("$.responseMinutes.HIGH").value(60))
                .andExpect(jsonPath("$.responseMinutes.MEDIUM").value(240))
                .andExpect(jsonPath("$.responseMinutes.LOW").value(480));
    }

    @Test
    void adminUpdatesSettingsAndRulesEngineUsesThem() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        ObjectNode settings = (ObjectNode) getSettings(admin);
        ((ObjectNode) settings.get("priorities").get("OVERHEAT")).put("CRITICAL", "HIGH");
        ((ObjectNode) settings.get("responseMinutes")).put("HIGH", 30);
        updateSettings(admin, settings, 200);

        mockMvc.perform(get("/api/v1/admin/settings/rules").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.priorities.OVERHEAT.CRITICAL").value("HIGH"))
                .andExpect(jsonPath("$.responseMinutes.HIGH").value(30));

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

        Ticket ticket = ticketRepository
                .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                        UUID.fromString(DEMO_TENANT), UUID.fromString(POST_1), TicketType.OVERHEAT,
                        List.of(TicketStatus.DONE, TicketStatus.CANCELLED))
                .orElseThrow();
        assertEquals(TicketPriority.HIGH, ticket.getPriority());
        assertEquals(30, ticket.getTargetResponseMinutes());
    }

    @Test
    void invalidSettingsAreRejected() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        String invalid = """
                {"priorities": {}, "responseMinutes": {}}
                """;
        mockMvc.perform(put("/api/v1/admin/settings/rules")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    void dispatcherCannotViewOrChangeSettings() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/admin/settings/rules")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/admin/settings/rules")
                        .header("Authorization", "Bearer " + dispatcher)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }
}
