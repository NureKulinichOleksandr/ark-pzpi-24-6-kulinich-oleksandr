package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.chivqsss.domains.DailyAggregate;
import org.chivqsss.domains.Ticket;
import org.chivqsss.repository.DailyAggregateRepository;
import org.chivqsss.repository.TicketRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка зведеного звіту: SLA, простої, повторні звернення, виконання заявок.
 */
class ReportApiTest extends AbstractIntegrationTest {

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private DailyAggregateRepository aggregateRepository;

    private String createTicket(String token, String type) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("postId", POST_1, "type", type, "priority", "HIGH",
                                "title", "Звіт-тест", "targetResponseMinutes", 60))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    @Test
    void summaryContainsSlaDowntimeAndRepeatMetrics() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String metId = createTicket(token, "MANUAL");
        mockMvc.perform(post("/api/v1/tickets/" + metId + "/assign")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk());
        String breachedId = createTicket(token, "UNDERVOLTAGE");
        Ticket breached = ticketRepository.findById(UUID.fromString(breachedId)).orElseThrow();
        breached.setDueAt(Instant.now().minus(5, ChronoUnit.MINUTES));
        ticketRepository.save(breached);

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailyAggregate aggregate = aggregateRepository
                .findByPostIdAndAggregateDate(UUID.fromString(POST_1), today).orElseThrow();
        aggregate.setDowntimeMinutes(7);
        aggregateRepository.save(aggregate);

        String from = today.minusDays(1).toString();
        String to = today.plusDays(1).toString();
        mockMvc.perform(get("/api/v1/reports/summary")
                        .param("from", from).param("to", to)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from").value(from))
                .andExpect(jsonPath("$.to").value(to))
                .andExpect(jsonPath("$.ticketsCreated").value(4))
                .andExpect(jsonPath("$.ticketsCompleted").value(0))
                .andExpect(jsonPath("$.slaMet").value(2))
                .andExpect(jsonPath("$.slaBreached").value(1))
                .andExpect(jsonPath("$.slaPending").value(1))
                .andExpect(jsonPath("$.avgResponseMinutes", closeTo(0.0, 1.0)))
                .andExpect(jsonPath("$.repeatIncidents").value(1))
                .andExpect(jsonPath("$.downtimeMinutes").value(7));
    }

    @Test
    void invalidPeriodIsRejected() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/reports/summary")
                        .param("from", "2026-12-10").param("to", "2026-12-01")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    void customerCannotReadReports() throws Exception {
        String token = tokenFor("customer@sensordesk.local");
        mockMvc.perform(get("/api/v1/reports/summary").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
