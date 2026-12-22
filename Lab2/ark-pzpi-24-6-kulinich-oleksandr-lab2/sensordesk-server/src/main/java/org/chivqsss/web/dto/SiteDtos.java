package org.chivqsss.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.Criticality;
import org.chivqsss.domains.Site;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO об'єктів замовника.
 */
public final class SiteDtos {

    private SiteDtos() {
    }

    public record SiteRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 300) String address,
            @NotNull Criticality criticality,
            @Size(max = 50) String timeZone) {
    }

    public record SiteResponse(
            UUID id,
            String name,
            String address,
            Criticality criticality,
            String timeZone,
            Instant createdAt,
            Instant updatedAt) {

        public static SiteResponse from(Site site) {
            return new SiteResponse(site.getId(), site.getName(), site.getAddress(),
                    site.getCriticality(), site.getTimeZone(), site.getCreatedAt(), site.getUpdatedAt());
        }
    }
}
