package org.chivqsss.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.config.AppProperties;
import org.chivqsss.domains.User;
import org.chivqsss.repository.AuditLogRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.web.dto.AdminDtos.RetentionResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Політика зберігання персональних даних (GDPR): видалення застарілих записів аудиту
 * та анонімізація давно вимкнених користувачів.
 */
@Service
public class RetentionService {

    private final AppProperties properties;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RetentionService(AppProperties properties, AuditLogRepository auditLogRepository,
                            UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public RetentionResult run() {
        Instant now = Instant.now();
        Instant auditCutoff = now.minus(properties.retention().auditDays(), ChronoUnit.DAYS);
        int deleted = auditLogRepository.deleteOlderThan(auditCutoff);

        Instant userCutoff = now.minus(properties.retention().anonymizeDisabledUserDays(), ChronoUnit.DAYS);
        int anonymized = 0;
        for (User user : userRepository.findAllByEnabledFalseAndUpdatedAtBefore(userCutoff)) {
            if (user.getEmail().startsWith("anonymized-")) {
                continue;
            }
            user.setEmail("anonymized-" + user.getId() + "@removed.local");
            user.setFullName("Анонімізовано");
            user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setUpdatedAt(now);
            userRepository.save(user);
            anonymized++;
        }
        return new RetentionResult(deleted, anonymized);
    }

    @Scheduled(cron = "${sensordesk.retention.cron:0 30 2 * * *}")
    public void scheduledRun() {
        run();
    }
}
