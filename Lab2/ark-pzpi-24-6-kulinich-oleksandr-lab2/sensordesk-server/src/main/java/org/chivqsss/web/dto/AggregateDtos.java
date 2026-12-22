package org.chivqsss.web.dto;

import org.chivqsss.domains.DailyAggregate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO добових агрегатів телеметрії.
 */
public final class AggregateDtos {

    private AggregateDtos() {
    }

    public record AggregateResponse(
            UUID id,
            UUID postId,
            LocalDate aggregateDate,
            BigDecimal avgTempC,
            BigDecimal minTempC,
            BigDecimal maxTempC,
            BigDecimal avgVoltageV,
            BigDecimal minVoltageV,
            BigDecimal maxVoltageV,
            int sampleCount,
            int downtimeMinutes) {

        public static AggregateResponse from(DailyAggregate aggregate) {
            return new AggregateResponse(aggregate.getId(), aggregate.getPostId(),
                    aggregate.getAggregateDate(), aggregate.getAvgTempC(), aggregate.getMinTempC(),
                    aggregate.getMaxTempC(), aggregate.getAvgVoltageV(), aggregate.getMinVoltageV(),
                    aggregate.getMaxVoltageV(), aggregate.getSampleCount(), aggregate.getDowntimeMinutes());
        }
    }
}
