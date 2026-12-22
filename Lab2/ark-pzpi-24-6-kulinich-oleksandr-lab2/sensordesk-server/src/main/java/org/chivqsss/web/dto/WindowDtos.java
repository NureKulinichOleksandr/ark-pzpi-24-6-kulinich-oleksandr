package org.chivqsss.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.chivqsss.domains.ServiceWindow;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * DTO сервісних вікон об'єкта.
 */
public final class WindowDtos {

    private WindowDtos() {
    }

    public record WindowRequest(
            @Min(1) @Max(7) short dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            LocalDate validFrom,
            LocalDate validTo) {
    }

    public record WindowResponse(
            UUID id,
            UUID siteId,
            short dayOfWeek,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate validFrom,
            LocalDate validTo,
            Instant createdAt) {

        public static WindowResponse from(ServiceWindow window) {
            return new WindowResponse(window.getId(), window.getSiteId(), window.getDayOfWeek(),
                    window.getStartTime(), window.getEndTime(), window.getValidFrom(),
                    window.getValidTo(), window.getCreatedAt());
        }
    }
}
