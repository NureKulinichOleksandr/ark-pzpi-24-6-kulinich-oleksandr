package org.chivqsss.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Налаштування застосунку SensorDesk (префікс {@code sensordesk}).
 *
 * @param jwt       параметри JWT-токенів
 * @param telemetry обмеження приймання телеметрії
 * @param backup    параметри резервного копіювання БД
 */
@ConfigurationProperties(prefix = "sensordesk")
public record AppProperties(Jwt jwt, Telemetry telemetry, Backup backup) {

    public record Jwt(String secret, long accessTokenTtlMinutes, long refreshTokenTtlDays) {
    }

    public record Telemetry(int maxBatchSize) {
    }

    public record Backup(String dir, String container) {
    }
}
