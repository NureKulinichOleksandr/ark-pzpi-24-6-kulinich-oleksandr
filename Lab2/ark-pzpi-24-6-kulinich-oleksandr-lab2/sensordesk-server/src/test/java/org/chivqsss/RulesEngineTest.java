package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.domains.TicketType;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.service.RulesEngine;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка рушія правил: автоматичні заявки за телеметрією, дедуплікація, OFFLINE.
 */
class RulesEngineTest extends AbstractIntegrationTest {

    private static final List<TicketStatus> CLOSED = List.of(TicketStatus.DONE, TicketStatus.CANCELLED);

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private RulesEngine rulesEngine;

    private Map<String, Object> batchBody(UUID batchId, double temperature, double voltage) {
        return Map.of(
                "batchId", batchId.toString(),
                "deviceSentAt", Instant.now().toString(),
                "measurements", List.of(Map.of(
                        "measuredAt", Instant.now().toString(),
                        "temperatureC", temperature,
                        "voltageV", voltage,
                        "rssi", -50,
                        "online", true)));
    }

    private void sendTelemetry(double temperature, double voltage) throws Exception {
        mockMvc.perform(post("/api/v1/telemetry/batches")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(batchBody(newId(), temperature, voltage))))
                .andExpect(status().isCreated());
    }

    private long openTickets(UUID postId, TicketType type) {
        return ticketRepository.findAll().stream()
                .filter(t -> t.getTenantId().equals(UUID.fromString(DEMO_TENANT)))
                .filter(t -> t.getPostId().equals(postId) && t.getType() == type)
                .filter(t -> !CLOSED.contains(t.getStatus()))
                .count();
    }

    @Test
    void overheatTelemetryCreatesCriticalTicket() throws Exception {
        sendTelemetry(55.0, 12.1);

        Ticket ticket = ticketRepository
                .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                        UUID.fromString(DEMO_TENANT), UUID.fromString(POST_1), TicketType.OVERHEAT, CLOSED)
                .orElseThrow();
        assertEquals(TicketStatus.NEW, ticket.getStatus());
        assertEquals(TicketPriority.CRITICAL, ticket.getPriority());
        assertEquals(15, ticket.getTargetResponseMinutes());
        assertNotNull(ticket.getDueAt());
        assertEquals(UUID.fromString(SITE_ID), ticket.getSiteId());
    }

    @Test
    void repeatedOverheatDoesNotCreateDuplicate() throws Exception {
        sendTelemetry(55.0, 12.1);
        sendTelemetry(70.0, 12.1);

        assertEquals(1, openTickets(UUID.fromString(POST_1), TicketType.OVERHEAT));
    }

    @Test
    void undervoltageTelemetryCreatesTicket() throws Exception {
        sendTelemetry(25.0, 10.0);

        Ticket ticket = ticketRepository
                .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                        UUID.fromString(DEMO_TENANT), UUID.fromString(POST_1), TicketType.UNDERVOLTAGE, CLOSED)
                .orElseThrow();
        assertEquals(TicketPriority.HIGH, ticket.getPriority());
        assertEquals(60, ticket.getTargetResponseMinutes());
        assertEquals(0, openTickets(UUID.fromString(POST_1), TicketType.OVERHEAT));
    }

    @Test
    void normalTelemetryDoesNotCreateTickets() throws Exception {
        sendTelemetry(25.0, 12.1);

        assertTrue(Stream.of(TicketType.OVERHEAT, TicketType.UNDERVOLTAGE)
                .allMatch(type -> openTickets(UUID.fromString(POST_1), type) == 0));
    }

    @Test
    void offlinePostCreatesSingleOfflineTicket() throws Exception {
        Post post = postRepository.findById(UUID.fromString(POST_1)).orElseThrow();
        post.setLastSeenAt(Instant.now().minus(2, ChronoUnit.HOURS));
        postRepository.save(post);

        rulesEngine.checkOfflinePosts();
        rulesEngine.checkOfflinePosts();

        Ticket ticket = ticketRepository
                .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                        UUID.fromString(DEMO_TENANT), UUID.fromString(POST_1), TicketType.OFFLINE, CLOSED)
                .orElseThrow();
        assertEquals(TicketStatus.NEW, ticket.getStatus());
        assertEquals(TicketPriority.CRITICAL, ticket.getPriority());
        assertEquals(15, ticket.getTargetResponseMinutes());
        assertEquals(1, openTickets(UUID.fromString(POST_1), TicketType.OFFLINE));
    }
}
