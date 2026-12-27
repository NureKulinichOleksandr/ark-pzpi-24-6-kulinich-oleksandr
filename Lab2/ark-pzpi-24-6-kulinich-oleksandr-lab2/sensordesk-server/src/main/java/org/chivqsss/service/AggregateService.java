package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.DailyAggregate;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.TelemetryMeasurement;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.DailyAggregateRepository;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.TelemetryMeasurementRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AggregateDtos.AggregateResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Сервіс добових агрегатів телеметрії: перегляд, розрахунок та перерахунок.
 */
@Service
public class AggregateService {

    private final DailyAggregateRepository aggregateRepository;
    private final PostRepository postRepository;
    private final TelemetryMeasurementRepository measurementRepository;
    private final SecurityUtils securityUtils;

    public AggregateService(DailyAggregateRepository aggregateRepository, PostRepository postRepository,
                            TelemetryMeasurementRepository measurementRepository, SecurityUtils securityUtils) {
        this.aggregateRepository = aggregateRepository;
        this.postRepository = postRepository;
        this.measurementRepository = measurementRepository;
        this.securityUtils = securityUtils;
    }

    @Transactional(readOnly = true)
    public List<AggregateResponse> list(UUID postId, LocalDate from, LocalDate to) {
        UUID tenantId = securityUtils.currentTenantId();
        postRepository.findByIdAndTenantId(postId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
        LocalDate effectiveTo = (to == null) ? LocalDate.now() : to;
        LocalDate effectiveFrom = (from == null) ? effectiveTo.minusDays(30) : from;
        return aggregateRepository
                .findAllByTenantIdAndPostIdAndAggregateDateBetweenOrderByAggregateDateAsc(
                        tenantId, postId, effectiveFrom, effectiveTo)
                .stream().map(AggregateResponse::from).toList();
    }

    /**
     * Розраховує (або перераховує) добові агрегати всіх постів за вказану добу (UTC).
     */
    @Transactional
    public int recalculate(LocalDate date) {
        Instant dayStart = date.atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        int recalculated = 0;
        for (Post post : postRepository.findAll()) {
            List<TelemetryMeasurement> measurements = measurementRepository
                    .findAllByTenantIdAndPostIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(
                            post.getTenantId(), post.getId(), dayStart, dayEnd, Pageable.unpaged())
                    .getContent();
            if (measurements.isEmpty()) {
                continue;
            }
            DailyAggregate aggregate = aggregateRepository.findByPostIdAndAggregateDate(post.getId(), date)
                    .orElseGet(() -> {
                        DailyAggregate created = new DailyAggregate();
                        created.setId(UUID.randomUUID());
                        created.setPostId(post.getId());
                        created.setTenantId(post.getTenantId());
                        created.setAggregateDate(date);
                        return created;
                    });
            List<BigDecimal> temperatures = measurements.stream()
                    .map(TelemetryMeasurement::getTemperatureC).filter(Objects::nonNull).toList();
            List<BigDecimal> voltages = measurements.stream()
                    .map(TelemetryMeasurement::getVoltageV).filter(Objects::nonNull).toList();
            aggregate.setAvgTempC(average(temperatures));
            aggregate.setMinTempC(temperatures.stream().min(Comparator.naturalOrder()).orElse(null));
            aggregate.setMaxTempC(temperatures.stream().max(Comparator.naturalOrder()).orElse(null));
            aggregate.setAvgVoltageV(average(voltages));
            aggregate.setMinVoltageV(voltages.stream().min(Comparator.naturalOrder()).orElse(null));
            aggregate.setMaxVoltageV(voltages.stream().max(Comparator.naturalOrder()).orElse(null));
            aggregate.setSampleCount(measurements.size());
            aggregate.setDowntimeMinutes(downtimeMinutes(measurements, dayEnd));
            aggregateRepository.save(aggregate);
            recalculated++;
        }
        return recalculated;
    }

    /**
     * Щоденний розрахунок агрегатів за попередню добу (UTC).
     */
    @Scheduled(cron = "${sensordesk.aggregates.cron:0 10 0 * * *}")
    public void scheduledRecalculate() {
        recalculate(LocalDate.now(ZoneOffset.UTC).minusDays(1));
    }

    private static BigDecimal average(List<BigDecimal> values) {
        if (values.isEmpty()) {
            return null;
        }
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }

    private static int downtimeMinutes(List<TelemetryMeasurement> measurements, Instant dayEnd) {
        long downtimeSeconds = 0;
        Instant now = Instant.now();
        for (int i = 0; i < measurements.size(); i++) {
            TelemetryMeasurement measurement = measurements.get(i);
            if (measurement.isOnline()) {
                continue;
            }
            Instant until;
            if (i + 1 < measurements.size()) {
                until = measurements.get(i + 1).getMeasuredAt();
            } else {
                until = dayEnd.isBefore(now) ? dayEnd : now;
            }
            long seconds = Duration.between(measurement.getMeasuredAt(), until).getSeconds();
            if (seconds > 0) {
                downtimeSeconds += seconds;
            }
        }
        return (int) Math.round(downtimeSeconds / 60.0);
    }
}
