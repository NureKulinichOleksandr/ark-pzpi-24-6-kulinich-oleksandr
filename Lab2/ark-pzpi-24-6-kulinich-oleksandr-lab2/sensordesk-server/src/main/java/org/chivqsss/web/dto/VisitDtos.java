package org.chivqsss.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.Visit;
import org.chivqsss.domains.VisitStatus;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO візитів техніка.
 */
public final class VisitDtos {

    private VisitDtos() {
    }

    public record VisitRequest(
            @NotNull UUID ticketId,
            @NotNull UUID postId,
            @NotNull UUID technicianId,
            Instant scheduledStart,
            Instant scheduledEnd,
            String notes,
            @Size(max = 500) String photoUrl) {
    }

    public record VisitCompleteRequest(
            @Size(max = 500) String photoUrl,
            String notes) {
    }

    public record VisitResponse(
            UUID id,
            UUID ticketId,
            UUID postId,
            UUID technicianId,
            VisitStatus status,
            Instant scheduledStart,
            Instant scheduledEnd,
            Instant startedAt,
            Instant completedAt,
            String notes,
            String photoUrl,
            Instant createdAt,
            Instant updatedAt) {

        public static VisitResponse from(Visit visit) {
            return new VisitResponse(visit.getId(), visit.getTicketId(), visit.getPostId(),
                    visit.getTechnicianId(), visit.getStatus(), visit.getScheduledStart(),
                    visit.getScheduledEnd(), visit.getStartedAt(), visit.getCompletedAt(),
                    visit.getNotes(), visit.getPhotoUrl(), visit.getCreatedAt(), visit.getUpdatedAt());
        }
    }
}
