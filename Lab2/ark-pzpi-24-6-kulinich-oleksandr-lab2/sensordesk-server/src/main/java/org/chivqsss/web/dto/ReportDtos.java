package org.chivqsss.web.dto;

import java.time.LocalDate;

/**
 * DTO звітів і показників серверної частини.
 */
public final class ReportDtos {

    private ReportDtos() {
    }

    public record ReportSummary(
            LocalDate from,
            LocalDate to,
            int ticketsCreated,
            int ticketsCompleted,
            int ticketsCancelled,
            int slaMet,
            int slaBreached,
            int slaPending,
            Double avgResponseMinutes,
            int repeatIncidents,
            long downtimeMinutes) {
    }
}
