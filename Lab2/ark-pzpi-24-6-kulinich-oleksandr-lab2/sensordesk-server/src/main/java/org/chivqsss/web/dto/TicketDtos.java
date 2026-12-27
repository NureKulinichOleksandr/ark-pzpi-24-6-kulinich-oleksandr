package org.chivqsss.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.SlaStatus;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.domains.TicketType;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO заявок на обслуговування.
 */
public final class TicketDtos {

    private TicketDtos() {
    }

    public record TicketRequest(
            @NotNull UUID postId,
            @NotNull TicketType type,
            TicketPriority priority,
            @NotBlank @Size(max = 300) String title,
            String description,
            @Positive Integer targetResponseMinutes) {
    }

    public record AssignRequest(@NotNull UUID technicianId) {
    }

    public record StatusRequest(@NotNull TicketStatus status) {
    }

    public record TicketResponse(
            UUID id,
            UUID postId,
            UUID siteId,
            TicketType type,
            TicketStatus status,
            TicketPriority priority,
            String title,
            String description,
            UUID createdBy,
            UUID assigneeId,
            Integer targetResponseMinutes,
            Instant dueAt,
            Instant firstResponseAt,
            SlaStatus slaStatus,
            Instant createdAt,
            Instant updatedAt,
            Instant closedAt) {

        public static TicketResponse from(Ticket ticket) {
            return new TicketResponse(ticket.getId(), ticket.getPostId(), ticket.getSiteId(),
                    ticket.getType(), ticket.getStatus(), ticket.getPriority(), ticket.getTitle(),
                    ticket.getDescription(), ticket.getCreatedBy(), ticket.getAssigneeId(),
                    ticket.getTargetResponseMinutes(), ticket.getDueAt(), ticket.getFirstResponseAt(),
                    slaStatus(ticket), ticket.getCreatedAt(), ticket.getUpdatedAt(), ticket.getClosedAt());
        }

        private static SlaStatus slaStatus(Ticket ticket) {
            if (ticket.getFirstResponseAt() != null) {
                if (ticket.getDueAt() == null || !ticket.getFirstResponseAt().isAfter(ticket.getDueAt())) {
                    return SlaStatus.MET;
                }
                return SlaStatus.BREACHED;
            }
            if (ticket.getDueAt() != null && Instant.now().isAfter(ticket.getDueAt())) {
                return SlaStatus.BREACHED;
            }
            return SlaStatus.PENDING;
        }
    }

    public record AssigneeSuggestion(
            UUID technicianId,
            String fullName,
            int score,
            long activeVisits,
            long windowConflicts,
            Instant windowStart,
            Instant windowEnd) {
    }
}
