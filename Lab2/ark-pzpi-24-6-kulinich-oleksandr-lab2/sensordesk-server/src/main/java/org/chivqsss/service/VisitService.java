package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.User;
import org.chivqsss.domains.Visit;
import org.chivqsss.domains.VisitStatus;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.repository.VisitRepository;
import org.chivqsss.security.AuthPrincipal;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.VisitDtos.VisitCompleteRequest;
import org.chivqsss.web.dto.VisitDtos.VisitRequest;
import org.chivqsss.web.dto.VisitDtos.VisitResponse;

import java.time.Instant;
import java.util.UUID;

/**
 * Сервіс візитів техніків: планування, початок і завершення візиту.
 * Технік керує лише власними візитами; диспетчер і адміністратор — усіма.
 */
@Service
public class VisitService {

    private final VisitRepository visitRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public VisitService(VisitRepository visitRepository, TicketRepository ticketRepository,
                        UserRepository userRepository, SecurityUtils securityUtils, AuditService auditService) {
        this.visitRepository = visitRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<VisitResponse> list(Pageable pageable) {
        AuthPrincipal.User user = securityUtils.requireUser();
        var page = (user.role() == Role.TECHNICIAN)
                ? visitRepository.findAllByTenantIdAndTechnicianId(user.tenantId(), user.userId(), pageable)
                : visitRepository.findAllByTenantId(user.tenantId(), pageable);
        return PageResponse.from(page.map(VisitResponse::from));
    }

    @Transactional(readOnly = true)
    public VisitResponse get(UUID id) {
        return VisitResponse.from(requireAccessibleVisit(id));
    }

    @Transactional
    public VisitResponse create(VisitRequest request) {
        UUID tenantId = securityUtils.currentTenantId();
        Ticket ticket = ticketRepository.findByIdAndTenantId(request.ticketId(), tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "ticket.notFound"));
        if (!ticket.getPostId().equals(request.postId())) {
            throw new ApiException(ErrorCode.VALIDATION, "visit.ticketMismatch");
        }
        User technician = userRepository.findByIdAndTenantId(request.technicianId(), tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user.notFound"));
        if (technician.getRole() != Role.TECHNICIAN) {
            throw new ApiException(ErrorCode.VALIDATION, "ticket.assigneeNotTechnician");
        }
        Instant now = Instant.now();
        Visit visit = new Visit();
        visit.setId(UUID.randomUUID());
        visit.setTenantId(tenantId);
        visit.setTicketId(ticket.getId());
        visit.setPostId(request.postId());
        visit.setTechnicianId(technician.getId());
        visit.setStatus(VisitStatus.PLANNED);
        visit.setScheduledStart(request.scheduledStart());
        visit.setScheduledEnd(request.scheduledEnd());
        visit.setNotes(request.notes());
        visit.setPhotoUrl(request.photoUrl());
        visit.setCreatedAt(now);
        visit.setUpdatedAt(now);
        Visit saved = visitRepository.save(visit);
        auditService.log("CREATE", "VISIT", saved.getId(), null);
        return VisitResponse.from(saved);
    }

    @Transactional
    public VisitResponse start(UUID id) {
        Visit visit = requireAccessibleVisit(id);
        requireTransition(visit, VisitStatus.IN_PROGRESS);
        visit.setStatus(VisitStatus.IN_PROGRESS);
        visit.setStartedAt(Instant.now());
        visit.setUpdatedAt(Instant.now());
        Visit saved = visitRepository.save(visit);
        auditService.log("START", "VISIT", saved.getId(), null);
        return VisitResponse.from(saved);
    }

    @Transactional
    public VisitResponse complete(UUID id, VisitCompleteRequest request) {
        Visit visit = requireAccessibleVisit(id);
        requireTransition(visit, VisitStatus.COMPLETED);
        if (request != null) {
            if (request.photoUrl() != null && !request.photoUrl().isBlank()) {
                visit.setPhotoUrl(request.photoUrl().trim());
            }
            if (request.notes() != null) {
                visit.setNotes(request.notes());
            }
        }
        visit.setStatus(VisitStatus.COMPLETED);
        visit.setCompletedAt(Instant.now());
        visit.setUpdatedAt(Instant.now());
        Visit saved = visitRepository.save(visit);
        auditService.log("COMPLETE", "VISIT", saved.getId(), null);
        return VisitResponse.from(saved);
    }

    @Transactional
    public VisitResponse update(UUID id, VisitRequest request) {
        Visit visit = requireAccessibleVisit(id);
        visit.setScheduledStart(request.scheduledStart());
        visit.setScheduledEnd(request.scheduledEnd());
        visit.setNotes(request.notes());
        visit.setPhotoUrl(request.photoUrl());
        visit.setUpdatedAt(Instant.now());
        Visit saved = visitRepository.save(visit);
        auditService.log("UPDATE", "VISIT", saved.getId(), null);
        return VisitResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Visit visit = requireAccessibleVisit(id);
        visitRepository.delete(visit);
        auditService.log("DELETE", "VISIT", id, null);
    }

    private Visit requireAccessibleVisit(UUID id) {
        AuthPrincipal.User user = securityUtils.requireUser();
        Visit visit = visitRepository.findByIdAndTenantId(id, user.tenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "visit.notFound"));
        if (user.role() == Role.TECHNICIAN && !visit.getTechnicianId().equals(user.userId())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "visit.notOwner");
        }
        return visit;
    }

    private void requireTransition(Visit visit, VisitStatus target) {
        boolean valid = (target == VisitStatus.IN_PROGRESS && visit.getStatus() == VisitStatus.PLANNED)
                || (target == VisitStatus.COMPLETED && visit.getStatus() == VisitStatus.IN_PROGRESS);
        if (!valid) {
            throw new ApiException(ErrorCode.CONFLICT, "visit.invalidTransition", visit.getStatus(), target);
        }
    }
}
