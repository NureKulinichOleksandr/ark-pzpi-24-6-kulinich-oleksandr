package org.chivqsss.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Налаштування застосунку SensorDesk (префікс {@code sensordesk}).
 *
 * @param jwt       параметри JWT-токенів
 * @param telemetry обмеження приймання телеметрії
 */
@ConfigurationProperties(prefix = "sensordesk")
public record AppProperties(Jwt jwt, Telemetry telemetry) {

    public record Jwt(String secret, long accessTokenTtlMinutes, long refreshTokenTtlDays) {
    }

    public record Telemetry(int maxBatchSize) {
    }
}
