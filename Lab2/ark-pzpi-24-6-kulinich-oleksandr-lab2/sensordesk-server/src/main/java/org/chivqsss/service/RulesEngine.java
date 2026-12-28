package org.chivqsss.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Criticality;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.PostStatus;
import org.chivqsss.domains.Site;
import org.chivqsss.domains.TelemetryMeasurement;
import org.chivqsss.domains.ThresholdProfile;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.domains.TicketType;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.SiteRepository;
import org.chivqsss.repository.ThresholdProfileRepository;
import org.chivqsss.repository.TicketRepository;
import org.chivqsss.web.dto.AdminDtos.RuleSettings;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Рушій правил: виявляє відмови постів за телеметрією та створює автоматичні заявки
 * Повторні події того самого поста й типу не створюють нову заявку, поки попередня відкрита
 */
@Service
public class RulesEngine {

    private static final Logger log = LoggerFactory.getLogger(RulesEngine.class);

    // Має збігатися з умовою часткового унікального індексу uq_tickets_open_post_type
    // (WHERE status NOT IN ('DONE', 'CANCELLED')) у V1__schema.sql
    private static final Set<TicketStatus> CLOSED_STATUSES =
            EnumSet.of(TicketStatus.DONE, TicketStatus.CANCELLED);

    private final PostRepository postRepository;
    private final SiteRepository siteRepository;
    private final ThresholdProfileRepository thresholdProfileRepository;
    private final TicketRepository ticketRepository;
    private final AuditService auditService;
    private final BusinessSettingsService settingsService;
    private final RulesTicketWriter ticketWriter;
    private final NotificationService notificationService;

    public RulesEngine(PostRepository postRepository, SiteRepository siteRepository,
                       ThresholdProfileRepository thresholdProfileRepository,
                       TicketRepository ticketRepository, AuditService auditService,
                       BusinessSettingsService settingsService, RulesTicketWriter ticketWriter,
                       NotificationService notificationService) {
        this.postRepository = postRepository;
        this.siteRepository = siteRepository;
        this.thresholdProfileRepository = thresholdProfileRepository;
        this.ticketRepository = ticketRepository;
        this.auditService = auditService;
        this.settingsService = settingsService;
        this.ticketWriter = ticketWriter;
        this.notificationService = notificationService;
    }

    /**
     * Оцінює вимірювання пакета телеметрії за профілем порогів поста
     * і гарантує відкриту заявку для кожного виявленого порушення
     */
    @Transactional
    public List<Ticket> evaluateTelemetry(UUID tenantId, UUID postId, List<TelemetryMeasurement> measurements) {
        Optional<Post> postOpt = postRepository.findByIdAndTenantId(postId, tenantId);
        if (postOpt.isEmpty() || postOpt.get().getThresholdProfileId() == null) {
            return List.of();
        }
        Post post = postOpt.get();
        Optional<ThresholdProfile> profileOpt = thresholdProfileRepository
                .findByIdAndTenantId(post.getThresholdProfileId(), tenantId);
        if (profileOpt.isEmpty()) {
            return List.of();
        }
        ThresholdProfile profile = profileOpt.get();
        Site site = siteRepository.findByIdAndTenantId(post.getSiteId(), tenantId).orElse(null);
        RuleSettings settings = settingsService.forTenant(tenantId);
        Instant now = Instant.now();

        // Беремо перше порушення кожного типу в пакеті
        // TODO: перевіряти і temp_min_c, коли з'явиться відповідний тип заявки
        Map<TicketType, TelemetryMeasurement> violations = new EnumMap<>(TicketType.class);
        for (TelemetryMeasurement measurement : measurements) {
            if (measurement.getTemperatureC() != null
                    && measurement.getTemperatureC().compareTo(profile.getTempMaxC()) > 0) {
                violations.putIfAbsent(TicketType.OVERHEAT, measurement);
            }
            if (measurement.getVoltageV() != null
                    && measurement.getVoltageV().compareTo(profile.getVoltageMinV()) < 0) {
                violations.putIfAbsent(TicketType.UNDERVOLTAGE, measurement);
            }
        }

        List<Ticket> tickets = new ArrayList<>(violations.size());
        for (Map.Entry<TicketType, TelemetryMeasurement> violation : violations.entrySet()) {
            TicketType type = violation.getKey();
            TelemetryMeasurement measurement = violation.getValue();
            String description = switch (type) {
                case OVERHEAT -> "Пост " + post.getSerialNumber() + ": температура "
                        + measurement.getTemperatureC().toPlainString() + " °C вище порогу "
                        + profile.getTempMaxC().toPlainString() + " °C";
                case UNDERVOLTAGE -> "Пост " + post.getSerialNumber() + ": напруга "
                        + measurement.getVoltageV().toPlainString() + " В нижче порогу "
                        + profile.getVoltageMinV().toPlainString() + " В";
                default -> "";
            };
            tickets.add(ensureOpenTicket(post, site, type, title(post, type), description, now, settings));
        }
        return tickets;
    }

    /**
     * Періодично перевіряє активні пости й створює заявку OFFLINE,
     * якщо телеметрії немає довше за offline_minutes профілю порогів
     */
    @Scheduled(fixedDelayString = "${sensordesk.rules.offline-check-interval-ms:60000}",
            initialDelayString = "${sensordesk.rules.offline-check-initial-delay-ms:60000}")
    @Transactional
    public void checkOfflinePosts() {
        Instant now = Instant.now();
        Map<UUID, RuleSettings> settingsByTenant = new HashMap<>();
        Map<UUID, ThresholdProfile> profilesById = thresholdProfileRepository.findAll().stream()
                .collect(Collectors.toMap(ThresholdProfile::getId, profile -> profile));
        Map<UUID, Site> sitesById = siteRepository.findAll().stream()
                .collect(Collectors.toMap(Site::getId, site -> site));
        for (Post post : postRepository.findAllByStatus(PostStatus.ACTIVE)) {
            if (post.getThresholdProfileId() == null) {
                continue;
            }
            ThresholdProfile profile = profilesById.get(post.getThresholdProfileId());
            if (profile == null) {
                continue;
            }
            int offlineMinutes = profile.getOfflineMinutes();
            // Якщо пост жодного разу не виходив на зв'язок, точкою відліку вважаємо дату встановлення
            Instant lastActivity = post.getLastSeenAt() != null ? post.getLastSeenAt() : post.getInstalledAt();
            if (lastActivity == null) {
                continue;
            }
            Instant offlineSince = lastActivity.plus(offlineMinutes, ChronoUnit.MINUTES);
            if (offlineSince.isAfter(now)) {
                continue;
            }
            Site site = sitesById.get(post.getSiteId());
            String description = "Пост " + post.getSerialNumber() + ": немає телеметрії з " + lastActivity
                    + " (порог " + offlineMinutes + " хв)";
            RuleSettings settings = settingsByTenant.computeIfAbsent(post.getTenantId(), settingsService::forTenant);
            ensureOpenTicket(post, site, TicketType.OFFLINE, title(post, TicketType.OFFLINE), description, now,
                    settings);
        }
    }

    private Ticket ensureOpenTicket(Post post, Site site, TicketType type, String title,
                                    String description, Instant now, RuleSettings settings) {
        // Дедуплікація: відкрита заявка (пост, тип) вже є — зливаємо подію в неї, нову не створюємо
        Optional<Ticket> existing = ticketRepository
                .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                        post.getTenantId(), post.getId(), type, CLOSED_STATUSES);
        if (existing.isPresent()) {
            return mergeIntoExisting(existing.get(), description, now);
        }
        Criticality criticality = site != null ? site.getCriticality() : Criticality.MEDIUM;
        TicketPriority priority = BusinessSettingsService.priorityFor(settings, criticality, type);
        int responseMinutes = BusinessSettingsService.responseMinutesFor(settings, priority);

        Ticket ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setTenantId(post.getTenantId());
        ticket.setPostId(post.getId());
        ticket.setSiteId(post.getSiteId());
        ticket.setType(type);
        ticket.setStatus(TicketStatus.NEW);
        ticket.setPriority(priority);
        ticket.setTitle(title);
        ticket.setDescription(description);
        ticket.setTargetResponseMinutes(responseMinutes);
        ticket.setDueAt(now.plus(responseMinutes, ChronoUnit.MINUTES));
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        Ticket saved;
        try {
            // окрема транзакція: порушення unique-індексу не зриває зовнішню транзакцію
            saved = ticketWriter.create(ticket);
        } catch (DataIntegrityViolationException ex) {
            Ticket concurrent = ticketRepository
                    .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                            post.getTenantId(), post.getId(), type, CLOSED_STATUSES)
                    .orElseThrow(() -> ex);
            return mergeIntoExisting(concurrent, description, now);
        }
        auditService.logForTenant(post.getTenantId(), "CREATE", "TICKET", saved.getId(),
                "{\"source\":\"rules\",\"type\":\"" + type + "\"}");
        notificationService.notifyRole(post.getTenantId(), Role.DISPATCHER, "TICKET_CREATED",
                "Автоматична заявка: " + saved.getTitle(), description, "TICKET", saved.getId());
        notificationService.notifyRole(post.getTenantId(), Role.ADMIN, "TICKET_CREATED",
                "Автоматична заявка: " + saved.getTitle(), description, "TICKET", saved.getId());
        log.info("Створено автоматичну заявку {} ({}) для поста {}", saved.getId(), type, post.getSerialNumber());
        return saved;
    }

    private Ticket mergeIntoExisting(Ticket existing, String description, Instant now) {
        if (description != null && !description.equals(existing.getDescription())) {
            existing.setDescription(description);
            existing.setUpdatedAt(now);
            ticketRepository.save(existing);
        }
        return existing;
    }

    private static String title(Post post, TicketType type) {
        return switch (type) {
            case OVERHEAT -> "Перегрів поста " + post.getSerialNumber();
            case UNDERVOLTAGE -> "Знижена напруга поста " + post.getSerialNumber();
            case OFFLINE -> "Пост " + post.getSerialNumber() + " недоступний";
            case MANUAL -> "Заявка на пост " + post.getSerialNumber();
        };
    }
}
