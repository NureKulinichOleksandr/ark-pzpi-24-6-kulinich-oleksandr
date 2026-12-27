package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.ServiceWindow;
import org.chivqsss.domains.Site;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.User;
import org.chivqsss.domains.Visit;
import org.chivqsss.domains.VisitStatus;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.ServiceWindowRepository;
import org.chivqsss.repository.SiteRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.repository.VisitRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.TicketDtos.AssigneeSuggestion;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Рекомендація виконавця для заявки: оцінка техніків за завантаженням
 * та перетином із найближчим сервісним вікном об'єкта.
 */
@Service
public class AssignmentSuggestionService {

    private static final int BASE_SCORE = 100;
    private static final int LOAD_PENALTY = 15;
    private static final int WINDOW_CONFLICT_PENALTY = 25;
    private static final int NO_WINDOW_PENALTY = 10;

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final VisitRepository visitRepository;
    private final SiteRepository siteRepository;
    private final ServiceWindowRepository serviceWindowRepository;
    private final SecurityUtils securityUtils;

    public AssignmentSuggestionService(TicketRepository ticketRepository, UserRepository userRepository,
                                       VisitRepository visitRepository, SiteRepository siteRepository,
                                       ServiceWindowRepository serviceWindowRepository,
                                       SecurityUtils securityUtils) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.visitRepository = visitRepository;
        this.siteRepository = siteRepository;
        this.serviceWindowRepository = serviceWindowRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional(readOnly = true)
    public List<AssigneeSuggestion> suggest(UUID ticketId) {
        UUID tenantId = securityUtils.currentTenantId();
        Ticket ticket = ticketRepository.findByIdAndTenantId(ticketId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "ticket.notFound"));
        Site site = siteRepository.findByIdAndTenantId(ticket.getSiteId(), tenantId).orElse(null);
        Window window = site == null ? null : nextServiceWindow(site, Instant.now());

        List<AssigneeSuggestion> suggestions = new ArrayList<>();
        for (User user : userRepository.findAllByTenantId(tenantId, Pageable.unpaged()).getContent()) {
            if (user.getRole() != Role.TECHNICIAN || !user.isEnabled()) {
                continue;
            }
            List<Visit> visits = visitRepository
                    .findAllByTenantIdAndTechnicianId(tenantId, user.getId(), Pageable.unpaged())
                    .getContent();
            long activeVisits = visits.stream()
                    .filter(v -> v.getStatus() == VisitStatus.PLANNED || v.getStatus() == VisitStatus.IN_PROGRESS)
                    .count();
            long conflicts = 0;
            if (window != null) {
                conflicts = visits.stream()
                        .filter(v -> v.getStatus() == VisitStatus.PLANNED || v.getStatus() == VisitStatus.IN_PROGRESS)
                        .filter(v -> v.getScheduledStart() != null && v.getScheduledEnd() != null)
                        .filter(v -> v.getScheduledStart().isBefore(window.end())
                                && v.getScheduledEnd().isAfter(window.start()))
                        .count();
            }
            int score = BASE_SCORE - (int) (LOAD_PENALTY * activeVisits)
                    - (int) (WINDOW_CONFLICT_PENALTY * conflicts);
            if (window == null) {
                score -= NO_WINDOW_PENALTY;
            }
            score = Math.max(score, 0);
            suggestions.add(new AssigneeSuggestion(user.getId(), user.getFullName(), score, activeVisits,
                    conflicts, window == null ? null : window.start(), window == null ? null : window.end()));
        }
        suggestions.sort(Comparator.comparingInt(AssigneeSuggestion::score).reversed()
                .thenComparing(AssigneeSuggestion::fullName));
        return suggestions;
    }

    private Window nextServiceWindow(Site site, Instant now) {
        ZoneId zone;
        try {
            zone = ZoneId.of(site.getTimeZone());
        } catch (DateTimeException ex) {
            zone = ZoneOffset.UTC;
        }
        List<ServiceWindow> windows = serviceWindowRepository.findBySiteId(site.getId());
        if (windows.isEmpty()) {
            return null;
        }
        LocalDate today = now.atZone(zone).toLocalDate();
        for (int dayOffset = 0; dayOffset <= 7; dayOffset++) {
            LocalDate date = today.plusDays(dayOffset);
            int dayOfWeek = date.getDayOfWeek().getValue();
            List<ServiceWindow> matching = windows.stream()
                    .filter(w -> w.getDayOfWeek() == dayOfWeek)
                    .filter(w -> w.getValidFrom() == null || !date.isBefore(w.getValidFrom()))
                    .filter(w -> w.getValidTo() == null || !date.isAfter(w.getValidTo()))
                    .sorted(Comparator.comparing(ServiceWindow::getStartTime))
                    .toList();
            for (ServiceWindow window : matching) {
                Instant start = date.atTime(window.getStartTime()).atZone(zone).toInstant();
                Instant end = date.atTime(window.getEndTime()).atZone(zone).toInstant();
                if (end.isAfter(now)) {
                    return new Window(start, end);
                }
            }
        }
        return null;
    }

    private record Window(Instant start, Instant end) {
    }
}
