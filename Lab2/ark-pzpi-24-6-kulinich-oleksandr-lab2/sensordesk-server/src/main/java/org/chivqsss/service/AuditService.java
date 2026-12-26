package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.AuditLog;
import org.chivqsss.repository.AuditLogRepository;
import org.chivqsss.security.AuthPrincipal;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AuditDtos.AuditResponse;
import org.chivqsss.web.dto.PageResponse;

import java.time.Instant;
import java.util.UUID;

/**
 * Сервіс журналу аудиту. Фіксує дії користувачів і пристроїв над сутностями.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final SecurityUtils securityUtils;

    public AuditService(AuditLogRepository auditLogRepository, SecurityUtils securityUtils) {
        this.auditLogRepository = auditLogRepository;
        this.securityUtils = securityUtils;
    }

    /**
     * Повертає сторінку журналу аудиту поточного замовника.
     */
    @Transactional(readOnly = true)
    public PageResponse<AuditResponse> list(Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        return PageResponse.from(
                auditLogRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId, pageable).map(AuditResponse::from));
    }

    /**
     * Записує подію аудиту в межах поточної транзакції.
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void log(String action, String entityType, UUID entityId, String details) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UUID tenantId = null;
        UUID userId = null;
        if (authentication != null && authentication.getPrincipal() instanceof AuthPrincipal principal) {
            tenantId = principal.tenantId();
            if (principal instanceof AuthPrincipal.User user) {
                userId = user.userId();
            }
        }
        save(tenantId, userId, action, entityType, entityId, details);
    }

    /**
     * Записує системну подію аудиту від імені замовника (без користувача)
     */
    @Transactional(propagation = Propagation.REQUIRED)
    public void logForTenant(UUID tenantId, String action, String entityType, UUID entityId, String details) {
        save(tenantId, null, action, entityType, entityId, details);
    }

    private void save(UUID tenantId, UUID userId, String action, String entityType, UUID entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setTenantId(tenantId);
        entry.setUserId(userId);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setCreatedAt(Instant.now());
        auditLogRepository.save(entry);
    }
}
