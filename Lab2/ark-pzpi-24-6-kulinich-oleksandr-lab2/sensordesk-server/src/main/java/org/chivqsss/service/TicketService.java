package org.chivqsss.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.domains.User;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.TicketDtos.AssignRequest;
import org.chivqsss.web.dto.TicketDtos.TicketRequest;
import org.chivqsss.web.dto.TicketDtos.TicketResponse;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Сервіс заявок: CRUD, призначення техніка та керування життєвим циклом.
 * Допустимі переходи станів обмежені таблицею переходів.
 */
@Service
public class TicketService {

    /**
     * Таблиця допустимих переходів станів заявки.
     * Повна перевірка відновлення (самотест + стабільна телеметрія) реалізується в ЛР3;
     * у ЛР2 перехід до DONE дозволено з стану AWAITING_VERIFICATION.
     */
    private static final Map<TicketStatus, Set<TicketStatus>> TRANSITIONS = new EnumMap<>(TicketStatus.class);

    static {
        TRANSITIONS.put(TicketStatus.NEW, EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.CANCELLED));
        TRANSITIONS.put(TicketStatus.ASSIGNED,
                EnumSet.of(TicketStatus.SCHEDULED, TicketStatus.IN_PROGRESS, TicketStatus.NEW, TicketStatus.CANCELLED));
        TRANSITIONS.put(TicketStatus.SCHEDULED, EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
        TRANSITIONS.put(TicketStatus.IN_PROGRESS,
                EnumSet.of(TicketStatus.AWAITING_VERIFICATION, TicketStatus.CANCELLED));
        TRANSITIONS.put(TicketStatus.AWAITING_VERIFICATION, EnumSet.of(TicketStatus.DONE, TicketStatus.IN_PROGRESS));
        TRANSITIONS.put(TicketStatus.DONE, EnumSet.noneOf(TicketStatus.class));
        TRANSITIONS.put(TicketStatus.CANCELLED, EnumSet.noneOf(TicketStatus.class));
    }

    private final TicketRepository ticketRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;
    private final RecoveryVerificationService recoveryVerificationService;
    private final NotificationService notificationService;

    public TicketService(TicketRepository ticketRepository, PostRepository postRepository,
                         UserRepository userRepository, SecurityUtils securityUtils, AuditService auditService,
                         RecoveryVerificationService recoveryVerificationService,
                         NotificationService notificationService) {
        this.ticketRepository = ticketRepository;
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
        this.recoveryVerificationService = recoveryVerificationService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> search(TicketStatus status, TicketPriority priority,
                                               UUID postId, Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        return PageResponse.from(
                ticketRepository.search(tenantId, status, priority, postId, pageable).map(TicketResponse::from));
    }

    @Transactional(readOnly = true)
    public TicketResponse get(UUID id) {
        return TicketResponse.from(requireTicket(id));
    }

    @Transactional
    public TicketResponse create(TicketRequest request) {
        UUID tenantId = securityUtils.currentTenantId();
        Post post = postRepository.findByIdAndTenantId(request.postId(), tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
        Instant now = Instant.now();
        Ticket ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setTenantId(tenantId);
        ticket.setPostId(post.getId());
        ticket.setSiteId(post.getSiteId());
        ticket.setType(request.type());
        ticket.setStatus(TicketStatus.NEW);
        ticket.setPriority(request.priority() == null ? TicketPriority.MEDIUM : request.priority());
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setCreatedBy(securityUtils.requireUser().userId());
        ticket.setTargetResponseMinutes(request.targetResponseMinutes());
        if (request.targetResponseMinutes() != null) {
            ticket.setDueAt(now.plus(request.targetResponseMinutes(), ChronoUnit.MINUTES));
        }
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        Ticket saved = saveDeduplicated(ticket);
        auditService.log("CREATE", "TICKET", saved.getId(), null);
        return TicketResponse.from(saved);
    }

    @Transactional
    public TicketResponse update(UUID id, TicketRequest request) {
        Ticket ticket = requireTicket(id);
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        ticket.setTargetResponseMinutes(request.targetResponseMinutes());
        ticket.setUpdatedAt(Instant.now());
        Ticket saved = ticketRepository.save(ticket);
        auditService.log("UPDATE", "TICKET", saved.getId(), null);
        return TicketResponse.from(saved);
    }

    @Transactional
    public TicketResponse assign(UUID id, AssignRequest request) {
        Ticket ticket = requireTicket(id);
        UUID tenantId = securityUtils.currentTenantId();
        User technician = userRepository.findByIdAndTenantId(request.technicianId(), tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user.notFound"));
        if (technician.getRole() != Role.TECHNICIAN) {
            throw new ApiException(ErrorCode.VALIDATION, "ticket.assigneeNotTechnician");
        }
        if (ticket.getAssigneeId() != null && !ticket.getAssigneeId().equals(request.technicianId())) {
            throw new ApiException(ErrorCode.CONFLICT, "ticket.alreadyAssigned");
        }
        ticket.setAssigneeId(technician.getId());
        if (ticket.getFirstResponseAt() == null) {
            ticket.setFirstResponseAt(Instant.now());
        }
        if (ticket.getStatus() == TicketStatus.NEW) {
            ticket.setStatus(TicketStatus.ASSIGNED);
        }
        ticket.setUpdatedAt(Instant.now());
        Ticket saved = ticketRepository.save(ticket);
        auditService.log("ASSIGN", "TICKET", saved.getId(), null);
        notificationService.notifyUser(tenantId, technician.getId(), "TICKET_ASSIGNED",
                "Вас призначено на заявку: " + saved.getTitle(), saved.getDescription(), "TICKET", saved.getId());
        return TicketResponse.from(saved);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public TicketResponse changeStatus(UUID id, TicketStatus target) {
        Ticket ticket = requireTicket(id);
        TicketStatus current = ticket.getStatus();
        Set<TicketStatus> allowed = TRANSITIONS.getOrDefault(current, EnumSet.noneOf(TicketStatus.class));
        if (!allowed.contains(target)) {
            throw new ApiException(ErrorCode.CONFLICT, "ticket.invalidTransition", current, target);
        }
        if (target == TicketStatus.DONE) {
            RecoveryVerificationService.VerificationResult verification = recoveryVerificationService.verify(ticket);
            if (!verification.verified()) {
                ticket.setStatus(TicketStatus.IN_PROGRESS);
                ticket.setUpdatedAt(Instant.now());
                Ticket saved = ticketRepository.save(ticket);
                auditService.log("STATUS", "TICKET", saved.getId(),
                        "{\"to\":\"IN_PROGRESS\",\"reason\":\"verification_failed\",\"reasons\":\""
                                + String.join(",", verification.reasons()) + "\"}");
                if (ticket.getAssigneeId() != null) {
                    notificationService.notifyUser(ticket.getTenantId(), ticket.getAssigneeId(),
                            "VERIFICATION_FAILED", "Перевірка відновлення не пройдена: " + ticket.getTitle(),
                            String.join(", ", verification.reasons()), "TICKET", saved.getId());
                }
                throw new ApiException(ErrorCode.CONFLICT, "ticket.verificationFailed");
            }
        }
        ticket.setStatus(target);
        ticket.setUpdatedAt(Instant.now());
        if (target == TicketStatus.DONE || target == TicketStatus.CANCELLED) {
            ticket.setClosedAt(Instant.now());
        }
        Ticket saved = ticketRepository.save(ticket);
        auditService.log("STATUS", "TICKET", saved.getId(), "{\"to\":\"" + target + "\"}");
        return TicketResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Ticket ticket = requireTicket(id);
        ticketRepository.delete(ticket);
        auditService.log("DELETE", "TICKET", id, null);
    }

    private Ticket requireTicket(UUID id) {
        return ticketRepository.findByIdAndTenantId(id, securityUtils.currentTenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "ticket.notFound"));
    }

    /**
     * Зберігає заявку; порушення унікального індексу відкритих заявок трактується як конфлікт (дедуплікація).
     */
    private Ticket saveDeduplicated(Ticket ticket) {
        try {
            return ticketRepository.saveAndFlush(ticket);
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(ErrorCode.CONFLICT, "error.conflict");
        }
    }
}
