package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.chivqsss.domains.Ticket;
import org.chivqsss.repository.TicketRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка SLA-трекінгу заявки та рекомендації виконавця.
 */
class SlaAndAssignmentTest extends AbstractIntegrationTest {

    @Autowired
    private TicketRepository ticketRepository;

    private String createTicket(String token, int targetResponseMinutes) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("postId", POST_1, "type", "MANUAL", "priority", "HIGH",
                                "title", "SLA тест", "targetResponseMinutes", targetResponseMinutes))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    @Test
    void slaIsPendingThenMetAfterAssign() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicket(token, 60);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slaStatus").value("PENDING"))
                .andExpect(jsonPath("$.dueAt").exists());

        mockMvc.perform(post("/api/v1/tickets/" + id + "/assign")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("technicianId", TECHNICIAN_ID))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slaStatus").value("MET"))
                .andExpect(jsonPath("$.firstResponseAt").exists());
    }

    @Test
    void slaIsBreachedWhenDuePassedWithoutResponse() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        String id = createTicket(token, 60);
        Ticket ticket = ticketRepository.findById(UUID.fromString(id)).orElseThrow();
        ticket.setDueAt(Instant.now().minus(5, ChronoUnit.MINUTES));
        ticketRepository.save(ticket);

        mockMvc.perform(get("/api/v1/tickets/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slaStatus").value("BREACHED"))
                .andExpect(jsonPath("$.firstResponseAt").doesNotExist());
    }

    @Test
    void suggestAssigneePrefersLessLoadedTechnician() throws Exception {
        String adminToken = tokenFor("admin@sensordesk.local");
        String dispatcherToken = tokenFor("dispatcher@sensordesk.local");
        String created = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "tech4@sensordesk.local", "password", PASSWORD,
                                "fullName", "Четвертий Технік", "role", "TECHNICIAN"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String newTechId = objectMapper.readTree(created).get("id").asText();

        String ticketId = createTicket(dispatcherToken, 60);

        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/suggest-assignee")
                        .header("Authorization", "Bearer " + dispatcherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].technicianId").value(newTechId))
                .andExpect(jsonPath("$[0].activeVisits").value(0))
                .andExpect(jsonPath("$[1].technicianId").value(TECHNICIAN_ID))
                .andExpect(jsonPath("$[0].score").isNumber())
                .andExpect(jsonPath("$[0].windowStart").exists());
    }

    @Test
    void technicianCannotSuggestAssignee() throws Exception {
        String token = tokenFor("technician@sensordesk.local");
        mockMvc.perform(get("/api/v1/tickets/" + TICKET_2 + "/suggest-assignee")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void suggestAssigneeForUnknownTicketReturnsNotFound() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/tickets/" + UUID.randomUUID() + "/suggest-assignee")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
