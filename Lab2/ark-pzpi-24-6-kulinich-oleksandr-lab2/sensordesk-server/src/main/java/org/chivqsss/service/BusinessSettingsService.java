package org.chivqsss.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.BusinessSettings;
import org.chivqsss.domains.Criticality;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketType;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.BusinessSettingsRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AdminDtos.RuleSettings;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/**
 * Налаштування бізнес-логіки замовника: матриця пріоритетів і цільовий час реакції.
 * Зберігаються в business_settings (JSONB); за замовчуванням використовуються defaults.
 */
@Service
public class BusinessSettingsService {

    private static final Logger log = LoggerFactory.getLogger(BusinessSettingsService.class);
    private static final int DEFAULT_RESPONSE_MINUTES = 240;

    private final BusinessSettingsRepository repository;
    private final ObjectMapper objectMapper;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public BusinessSettingsService(BusinessSettingsRepository repository, ObjectMapper objectMapper,
                                   SecurityUtils securityUtils, AuditService auditService) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    /**
     * Матриця пріоритетів і SLA за замовчуванням.
     */
    public static RuleSettings defaults() {
        Map<TicketType, Map<Criticality, TicketPriority>> priorities = new EnumMap<>(TicketType.class);
        priorities.put(TicketType.OFFLINE, criticalityMap(
                TicketPriority.MEDIUM, TicketPriority.HIGH, TicketPriority.CRITICAL, TicketPriority.CRITICAL));
        priorities.put(TicketType.OVERHEAT, criticalityMap(
                TicketPriority.MEDIUM, TicketPriority.MEDIUM, TicketPriority.HIGH, TicketPriority.CRITICAL));
        priorities.put(TicketType.UNDERVOLTAGE, criticalityMap(
                TicketPriority.LOW, TicketPriority.MEDIUM, TicketPriority.HIGH, TicketPriority.HIGH));
        priorities.put(TicketType.MANUAL, criticalityMap(
                TicketPriority.MEDIUM, TicketPriority.MEDIUM, TicketPriority.MEDIUM, TicketPriority.MEDIUM));

        Map<TicketPriority, Integer> responseMinutes = new EnumMap<>(TicketPriority.class);
        responseMinutes.put(TicketPriority.CRITICAL, 15);
        responseMinutes.put(TicketPriority.HIGH, 60);
        responseMinutes.put(TicketPriority.MEDIUM, 240);
        responseMinutes.put(TicketPriority.LOW, 480);
        return new RuleSettings(priorities, responseMinutes);
    }

    public RuleSettings forTenant(UUID tenantId) {
        return repository.findById(tenantId)
                .map(this::parse)
                .orElseGet(BusinessSettingsService::defaults);
    }

    @Transactional(readOnly = true)
    public RuleSettings getCurrent() {
        return forTenant(securityUtils.currentTenantId());
    }

    @Transactional
    public RuleSettings update(RuleSettings request) {
        validate(request);
        UUID tenantId = securityUtils.currentTenantId();
        BusinessSettings entity = repository.findById(tenantId).orElseGet(() -> {
            BusinessSettings created = new BusinessSettings();
            created.setTenantId(tenantId);
            return created;
        });
        entity.setSettings(serialize(request));
        entity.setUpdatedAt(Instant.now());
        repository.save(entity);
        auditService.log("UPDATE", "BUSINESS_SETTINGS", tenantId, null);
        return request;
    }

    /**
     * Пріоритет заявки за налаштуваннями (з запасним значенням MEDIUM).
     */
    public static TicketPriority priorityFor(RuleSettings settings, Criticality criticality, TicketType type) {
        Map<Criticality, TicketPriority> byCriticality = settings.priorities().get(type);
        TicketPriority priority = byCriticality == null ? null : byCriticality.get(criticality);
        return priority == null ? TicketPriority.MEDIUM : priority;
    }

    /**
     * Цільовий час реакції (хвилини) для пріоритету (з запасним значенням).
     */
    public static int responseMinutesFor(RuleSettings settings, TicketPriority priority) {
        Integer minutes = settings.responseMinutes().get(priority);
        return minutes == null || minutes <= 0 ? DEFAULT_RESPONSE_MINUTES : minutes;
    }

    private static Map<Criticality, TicketPriority> criticalityMap(TicketPriority low, TicketPriority medium,
                                                                   TicketPriority high, TicketPriority critical) {
        Map<Criticality, TicketPriority> map = new EnumMap<>(Criticality.class);
        map.put(Criticality.LOW, low);
        map.put(Criticality.MEDIUM, medium);
        map.put(Criticality.HIGH, high);
        map.put(Criticality.CRITICAL, critical);
        return map;
    }

    private static void validate(RuleSettings request) {
        if (request == null || request.priorities() == null || request.responseMinutes() == null) {
            throw invalid();
        }
        for (TicketType type : TicketType.values()) {
            Map<Criticality, TicketPriority> byCriticality = request.priorities().get(type);
            if (byCriticality == null) {
                throw invalid();
            }
            for (Criticality criticality : Criticality.values()) {
                if (byCriticality.get(criticality) == null) {
                    throw invalid();
                }
            }
        }
        for (TicketPriority priority : TicketPriority.values()) {
            Integer minutes = request.responseMinutes().get(priority);
            if (minutes == null || minutes <= 0) {
                throw invalid();
            }
        }
    }

    private RuleSettings parse(BusinessSettings entity) {
        try {
            return objectMapper.readValue(entity.getSettings(), RuleSettings.class);
        } catch (JsonProcessingException ex) {
            log.warn("Не вдалося прочитати business_settings для {}: {}", entity.getTenantId(), ex.getMessage());
            return defaults();
        }
    }

    private String serialize(RuleSettings settings) {
        try {
            return objectMapper.writeValueAsString(settings);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Не вдалося серіалізувати налаштування", ex);
        }
    }

    private static ApiException invalid() {
        return new ApiException(ErrorCode.VALIDATION, "settings.invalid");
    }
}
