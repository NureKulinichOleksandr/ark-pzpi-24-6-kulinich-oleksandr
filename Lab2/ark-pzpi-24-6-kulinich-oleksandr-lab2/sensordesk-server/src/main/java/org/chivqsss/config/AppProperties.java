package org.chivqsss.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Налаштування застосунку SensorDesk (префікс {@code sensordesk}).
 *
 * @param jwt        параметри JWT-токенів
 * @param telemetry  обмеження приймання телеметрії
 * @param backup     параметри резервного копіювання БД
 * @param rules      параметри рушія правил
 * @param aggregates розклад перерахунку добових агрегатів
 * @param retention  строки зберігання персональних даних (GDPR)
 * @param llm        параметри інтеграції з LLM (OpenAI-сумісний API)
 */
@ConfigurationProperties(prefix = "sensordesk")
public record AppProperties(Jwt jwt, Telemetry telemetry, Backup backup,
                            Rules rules, Aggregates aggregates, Retention retention, Llm llm) {

    public record Jwt(String secret, long accessTokenTtlMinutes, long refreshTokenTtlDays) {
    }

    public record Telemetry(int maxBatchSize) {
    }

    public record Backup(String dir, String container, String cron) {
    }

    public record Rules(long offlineCheckIntervalMs, long offlineCheckInitialDelayMs) {
    }

    public record Aggregates(String cron) {
    }

    public record Retention(int auditDays, int anonymizeDisabledUserDays, String cron) {
    }

    public record Llm(String url, String apiKey, String model) {
    }
}
