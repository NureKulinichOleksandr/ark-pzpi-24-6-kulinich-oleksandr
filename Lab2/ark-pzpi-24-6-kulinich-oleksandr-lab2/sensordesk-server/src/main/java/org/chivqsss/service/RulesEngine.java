package org.chivqsss.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Criticality;
import org.chivqsss.domains.Post;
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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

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

    public RulesEngine(PostRepository postRepository, SiteRepository siteRepository,
                       ThresholdProfileRepository thresholdProfileRepository,
                       TicketRepository ticketRepository, AuditService auditService) {
        this.postRepository = postRepository;
        this.siteRepository = siteRepository;
        this.thresholdProfileRepository = thresholdProfileRepository;
        this.ticketRepository = ticketRepository;
        this.auditService = auditService;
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
        Instant now = Instant.now();

        // Беремо перше порушення кожного типу в пакеті
        // TODO: перевіряти і temp_min_c, коли з'явиться відповідний тип заявки
        // TODO: для повторних подій не повертати наявну заявку, а оновлювати її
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
            tickets.add(ensureOpenTicket(post, site, type, title(post, type), description, now));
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
        // TODO: прибрати N+1 (профіль і об'єкт тягнуться в циклі) та винести інтервал у application.yml
        for (Post post : postRepository.findAllByStatus(PostStatus.ACTIVE)) {
            if (post.getThresholdProfileId() == null) {
                continue;
            }
            Optional<ThresholdProfile> profileOpt = thresholdProfileRepository.findById(post.getThresholdProfileId());
            if (profileOpt.isEmpty()) {
                continue;
            }
            int offlineMinutes = profileOpt.get().getOfflineMinutes();
            // Якщо пост жодного разу не виходив на зв'язок, точкою відліку вважаємо дату встановлення
            Instant lastActivity = post.getLastSeenAt() != null ? post.getLastSeenAt() : post.getInstalledAt();
            if (lastActivity == null) {
                continue;
            }
            Instant offlineSince = lastActivity.plus(offlineMinutes, ChronoUnit.MINUTES);
            if (offlineSince.isAfter(now)) {
                continue;
            }
            Site site = siteRepository.findById(post.getSiteId()).orElse(null);
            String description = "Пост " + post.getSerialNumber() + ": немає телеметрії з " + lastActivity
                    + " (порог " + offlineMinutes + " хв)";
            ensureOpenTicket(post, site, TicketType.OFFLINE, title(post, TicketType.OFFLINE), description, now);
        }
    }

    private Ticket ensureOpenTicket(Post post, Site site, TicketType type, String title,
                                    String description, Instant now) {
        // Дедуплікація: відкрита заявка (пост, тип) вже є то повертаємо її, нову не створюємо
        Optional<Ticket> existing = ticketRepository
                .findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
                        post.getTenantId(), post.getId(), type, CLOSED_STATUSES);
        if (existing.isPresent()) {
            return existing.get();
        }
        Criticality criticality = site != null ? site.getCriticality() : Criticality.MEDIUM;
        TicketPriority priority = resolvePriority(criticality, type);
        int responseMinutes = targetResponseMinutes(priority);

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
        Ticket saved = ticketRepository.save(ticket);
        auditService.logForTenant(post.getTenantId(), "CREATE", "TICKET", saved.getId(),
                "{\"source\":\"rules\",\"type\":\"" + type + "\"}");
        log.info("Створено автоматичну заявку {} ({}) для поста {}", saved.getId(), type, post.getSerialNumber());
        return saved;
    }

    private static String title(Post post, TicketType type) {
        return switch (type) {
            case OVERHEAT -> "Перегрів поста " + post.getSerialNumber();
            case UNDERVOLTAGE -> "Знижена напруга поста " + post.getSerialNumber();
            case OFFLINE -> "Пост " + post.getSerialNumber() + " недоступний";
            case MANUAL -> "Заявка на пост " + post.getSerialNumber();
        };
    }

    /**
     * Матриця пріоритету: критичність об'єкта × тип відмови
     */
    // TODO: винести матрицю в конфіг/адмін-API, щоб замовник міг її налаштовувати
    private static TicketPriority resolvePriority(Criticality criticality, TicketType type) {
        return switch (type) {
            case OFFLINE -> switch (criticality) {
                case LOW -> TicketPriority.MEDIUM;
                case MEDIUM -> TicketPriority.HIGH;
                case HIGH, CRITICAL -> TicketPriority.CRITICAL;
            };
            case OVERHEAT -> switch (criticality) {
                case LOW, MEDIUM -> TicketPriority.MEDIUM;
                case HIGH -> TicketPriority.HIGH;
                case CRITICAL -> TicketPriority.CRITICAL;
            };
            case UNDERVOLTAGE -> switch (criticality) {
                case LOW -> TicketPriority.LOW;
                case MEDIUM -> TicketPriority.MEDIUM;
                case HIGH, CRITICAL -> TicketPriority.HIGH;
            };
            case MANUAL -> TicketPriority.MEDIUM;
        };
    }

    /**
     * Цільовий час реакції (хвилини) для кожного пріоритету
     */
    // TODO: перенести у налаштування (AppProperties), разом із матрицею пріоритетів
    private static int targetResponseMinutes(TicketPriority priority) {
        return switch (priority) {
            case CRITICAL -> 15;
            case HIGH -> 60;
            case MEDIUM -> 240;
            case LOW -> 480;
        };
    }
}
