package org.chivqsss.web.dto;

import org.chivqsss.domains.Notification;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO push-сповіщень користувача.
 */
public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record NotificationResponse(
            UUID id,
            String type,
            String title,
            String message,
            String entityType,
            UUID entityId,
            Instant createdAt,
            Instant readAt) {

        public static NotificationResponse from(Notification notification) {
            return new NotificationResponse(notification.getId(), notification.getType(),
                    notification.getTitle(), notification.getMessage(), notification.getEntityType(),
                    notification.getEntityId(), notification.getCreatedAt(), notification.getReadAt());
        }
    }
}
