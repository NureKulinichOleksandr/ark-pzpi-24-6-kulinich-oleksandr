package org.chivqsss.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.SlaStatus;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.DailyAggregateRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.ReportDtos.ReportSummary;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Звіти та показники: простої, SLA-реакція, повторні звернення, виконання заявок.
 */
@Service
public class ReportService {

    private final TicketRepository ticketRepository;
    private final DailyAggregateRepository aggregateRepository;
    private final SecurityUtils securityUtils;

    public ReportService(TicketRepository ticketRepository, DailyAggregateRepository aggregateRepository,
                         SecurityUtils securityUtils) {
        this.ticketRepository = ticketRepository;
        this.aggregateRepository = aggregateRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional(readOnly = true)
    public ReportSummary summary(LocalDate from, LocalDate to) {
        UUID tenantId = securityUtils.currentTenantId();
        LocalDate effectiveTo = to == null ? LocalDate.now(ZoneOffset.UTC) : to;
        LocalDate effectiveFrom = from == null ? effectiveTo.minusDays(30) : from;
        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new ApiException(ErrorCode.VALIDATION, "report.invalidPeriod");
        }
        Instant start = effectiveFrom.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant end = effectiveTo.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();

        List<Ticket> tickets = ticketRepository.findAllByTenantIdAndCreatedAtBetween(tenantId, start, end);
        Instant now = Instant.now();
        int completed = 0;
        int cancelled = 0;
        int slaMet = 0;
        int slaBreached = 0;
        int slaPending = 0;
        long responseSeconds = 0;
        int respondedCount = 0;
        Map<UUID, Integer> ticketsByPost = new HashMap<>();

        for (Ticket ticket : tickets) {
            SlaStatus sla = SlaStatus.evaluate(ticket.getDueAt(), ticket.getFirstResponseAt(), now);
            switch (sla) {
                case MET -> slaMet++;
                case BREACHED -> slaBreached++;
                case PENDING -> slaPending++;
            }
            if (ticket.getFirstResponseAt() != null) {
                responseSeconds += Math.max(0,
                        Duration.between(ticket.getCreatedAt(), ticket.getFirstResponseAt()).getSeconds());
                respondedCount++;
            }
            if (ticket.getStatus() == TicketStatus.DONE) {
                completed++;
            } else if (ticket.getStatus() == TicketStatus.CANCELLED) {
                cancelled++;
            }
            ticketsByPost.merge(ticket.getPostId(), 1, Integer::sum);
        }

        int repeatIncidents = ticketsByPost.values().stream()
                .mapToInt(count -> Math.max(0, count - 1))
                .sum();
        Double avgResponseMinutes = respondedCount == 0 ? null
                : Math.round(responseSeconds / 60.0 / respondedCount * 10.0) / 10.0;
        long downtimeMinutes = aggregateRepository.sumDowntimeMinutes(tenantId, effectiveFrom, effectiveTo);

        return new ReportSummary(effectiveFrom, effectiveTo, tickets.size(), completed, cancelled,
                slaMet, slaBreached, slaPending, avgResponseMinutes, repeatIncidents, downtimeMinutes);
    }
}
