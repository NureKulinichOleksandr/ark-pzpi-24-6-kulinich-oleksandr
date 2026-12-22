package org.chivqsss.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.chivqsss.domains.TelemetryMeasurement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO приймання та перегляду телеметрії.
 */
public final class TelemetryDtos {

    private TelemetryDtos() {
    }

    public record MeasurementInput(
            @NotNull Instant measuredAt,
            BigDecimal temperatureC,
            BigDecimal voltageV,
            Integer rssi,
            Boolean online) {
    }

    public record BatchRequest(
            @NotNull UUID batchId,
            Instant deviceSentAt,
            @NotEmpty @Valid List<MeasurementInput> measurements) {
    }

    public record BatchResponse(
            UUID batchId,
            boolean accepted,
            boolean duplicate,
            int measurementCount) {
    }

    public record MeasurementResponse(
            Long id,
            Instant measuredAt,
            BigDecimal temperatureC,
            BigDecimal voltageV,
            Integer rssi,
            boolean online) {

        public static MeasurementResponse from(TelemetryMeasurement measurement) {
            return new MeasurementResponse(measurement.getId(), measurement.getMeasuredAt(),
                    measurement.getTemperatureC(), measurement.getVoltageV(),
                    measurement.getRssi(), measurement.isOnline());
        }
    }
}
