package org.chivqsss.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.ThresholdProfile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO профілів порогів.
 */
public final class ProfileDtos {

    private ProfileDtos() {
    }

    public record ProfileRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull BigDecimal tempMinC,
            @NotNull BigDecimal tempMaxC,
            @NotNull BigDecimal voltageMinV,
            @Positive int offlineMinutes,
            @Positive int stableMinutes) {
    }

    public record ProfileResponse(
            UUID id,
            String name,
            BigDecimal tempMinC,
            BigDecimal tempMaxC,
            BigDecimal voltageMinV,
            int offlineMinutes,
            int stableMinutes,
            Instant createdAt,
            Instant updatedAt) {

        public static ProfileResponse from(ThresholdProfile profile) {
            return new ProfileResponse(profile.getId(), profile.getName(), profile.getTempMinC(),
                    profile.getTempMaxC(), profile.getVoltageMinV(), profile.getOfflineMinutes(),
                    profile.getStableMinutes(), profile.getCreatedAt(), profile.getUpdatedAt());
        }
    }
}
