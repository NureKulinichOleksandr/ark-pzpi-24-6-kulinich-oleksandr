package org.chivqsss.web.dto;

import org.chivqsss.domains.AuditLog;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO записів журналу аудиту.
 */
public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditResponse(
            Long id,
            UUID userId,
            String action,
            String entityType,
            UUID entityId,
            String details,
            Instant createdAt) {

        public static AuditResponse from(AuditLog log) {
            return new AuditResponse(log.getId(), log.getUserId(), log.getAction(),
                    log.getEntityType(), log.getEntityId(), log.getDetails(), log.getCreatedAt());
        }
    }
}
