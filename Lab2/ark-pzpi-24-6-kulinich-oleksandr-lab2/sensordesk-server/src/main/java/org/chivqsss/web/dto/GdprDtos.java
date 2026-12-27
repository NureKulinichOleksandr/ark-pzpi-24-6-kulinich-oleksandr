package org.chivqsss.web.dto;

import org.chivqsss.web.dto.AuditDtos.AuditResponse;
import org.chivqsss.web.dto.AuthDtos.UserResponse;
import org.chivqsss.web.dto.TicketDtos.TicketResponse;
import org.chivqsss.web.dto.VisitDtos.VisitResponse;

import java.time.Instant;
import java.util.List;

/**
 * DTO експорту персональних даних суб'єкта (GDPR).
 */
public final class GdprDtos {

    private GdprDtos() {
    }

    public record UserDataExport(
            Instant exportedAt,
            UserResponse profile,
            List<AuditResponse> auditLog,
            List<VisitResponse> visits,
            List<TicketResponse> createdTickets,
            List<TicketResponse> assignedTickets) {
    }
}
