package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Notification;
import org.chivqsss.domains.Role;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.NotificationRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.security.AuthPrincipal;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.NotificationDtos.NotificationResponse;
import org.chivqsss.web.dto.PageResponse;

import java.time.Instant;
import java.util.UUID;

/**
 * Push-сповіщення користувачів: події заявок, призначення, перевірка відновлення.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository,
                               SecurityUtils securityUtils) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional
    public void notifyUser(UUID tenantId, UUID userId, String type, String title, String message,
                           String entityType, UUID entityId) {
        Notification notification = new Notification();
        notification.setId(UUID.randomUUID());
        notification.setTenantId(tenantId);
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setEntityType(entityType);
        notification.setEntityId(entityId);
        notification.setCreatedAt(Instant.now());
        notificationRepository.save(notification);
    }

    @Transactional
    public void notifyRole(UUID tenantId, Role role, String type, String title, String message,
                           String entityType, UUID entityId) {
        userRepository.findAllByTenantId(tenantId, Pageable.unpaged()).getContent().stream()
                .filter(user -> user.getRole() == role && user.isEnabled())
                .forEach(user -> notifyUser(tenantId, user.getId(), type, title, message, entityType, entityId));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Pageable pageable) {
        AuthPrincipal.User user = securityUtils.requireUser();
        return PageResponse.from(notificationRepository
                .findAllByTenantIdAndUserIdOrderByCreatedAtDesc(user.tenantId(), user.userId(), pageable)
                .map(NotificationResponse::from));
    }

    @Transactional
    public NotificationResponse markRead(UUID id) {
        AuthPrincipal.User user = securityUtils.requireUser();
        Notification notification = notificationRepository
                .findByIdAndTenantIdAndUserId(id, user.tenantId(), user.userId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "notification.notFound"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }
}
