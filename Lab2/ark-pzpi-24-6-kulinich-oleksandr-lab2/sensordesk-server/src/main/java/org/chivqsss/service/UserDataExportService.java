package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.User;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.AuditLogRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.repository.VisitRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AuditDtos.AuditResponse;
import org.chivqsss.web.dto.AuthDtos.UserResponse;
import org.chivqsss.web.dto.GdprDtos.UserDataExport;
import org.chivqsss.web.dto.TicketDtos.TicketResponse;
import org.chivqsss.web.dto.VisitDtos.VisitResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Експорт персональних даних користувача (GDPR, право на доступ до даних).
 */
@Service
public class UserDataExportService {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final VisitRepository visitRepository;
    private final TicketRepository ticketRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public UserDataExportService(UserRepository userRepository, AuditLogRepository auditLogRepository,
                                 VisitRepository visitRepository, TicketRepository ticketRepository,
                                 SecurityUtils securityUtils, AuditService auditService) {
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
        this.visitRepository = visitRepository;
        this.ticketRepository = ticketRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional
    public UserDataExport export(UUID userId) {
        UUID tenantId = securityUtils.currentTenantId();
        User user = userRepository.findByIdAndTenantId(userId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user.notFound"));
        List<AuditResponse> auditLog = auditLogRepository
                .findAllByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, userId)
                .stream().map(AuditResponse::from).toList();
        List<VisitResponse> visits = visitRepository
                .findAllByTenantIdAndTechnicianId(tenantId, userId, Pageable.unpaged())
                .getContent().stream().map(VisitResponse::from).toList();
        List<TicketResponse> createdTickets = ticketRepository
                .findAllByTenantIdAndCreatedBy(tenantId, userId)
                .stream().map(TicketResponse::from).toList();
        List<TicketResponse> assignedTickets = ticketRepository
                .findAllByTenantIdAndAssigneeId(tenantId, userId)
                .stream().map(TicketResponse::from).toList();
        UserDataExport result = new UserDataExport(Instant.now(), UserResponse.from(user),
                auditLog, visits, createdTickets, assignedTickets);
        auditService.log("EXPORT", "USER_DATA", userId, null);
        return result;
    }
}
