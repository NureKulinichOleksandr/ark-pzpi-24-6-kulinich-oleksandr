package org.chivqsss.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.config.AppProperties;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.TelemetryBatch;
import org.chivqsss.domains.TelemetryMeasurement;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.TelemetryBatchRepository;
import org.chivqsss.repository.TelemetryMeasurementRepository;
import org.chivqsss.security.AuthPrincipal;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.TelemetryDtos.BatchRequest;
import org.chivqsss.web.dto.TelemetryDtos.BatchResponse;
import org.chivqsss.web.dto.TelemetryDtos.MeasurementInput;
import org.chivqsss.web.dto.TelemetryDtos.MeasurementResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Сервіс телеметрії: ідемпотентне приймання пакетів від пристроїв і перегляд вимірювань.
 * Повторне надсилання пакета з тим самим batchId не дублює дані.
 */
@Service
public class TelemetryService {

    private static final BigDecimal TEMP_MIN = new BigDecimal("-60");
    private static final BigDecimal TEMP_MAX = new BigDecimal("150");
    private static final BigDecimal VOLTAGE_MAX = new BigDecimal("60");

    private final TelemetryBatchRepository batchRepository;
    private final TelemetryMeasurementRepository measurementRepository;
    private final PostRepository postRepository;
    private final AppProperties properties;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;
    private final RulesEngine rulesEngine;

    public TelemetryService(TelemetryBatchRepository batchRepository,
                            TelemetryMeasurementRepository measurementRepository,
                            PostRepository postRepository, AppProperties properties,
                            SecurityUtils securityUtils, AuditService auditService,
                            RulesEngine rulesEngine) {
        this.batchRepository = batchRepository;
        this.measurementRepository = measurementRepository;
        this.postRepository = postRepository;
        this.properties = properties;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
        this.rulesEngine = rulesEngine;
    }

    /**
     * Приймає пакет телеметрії від автентифікованого пристрою.
     */
    @Transactional
    public BatchResponse ingest(BatchRequest request) {
        AuthPrincipal.Device device = requireDevice();
        Optional<TelemetryBatch> existing = batchRepository.findById(request.batchId());
        if (existing.isPresent()) {
            return duplicateResponse(existing.get());
        }
        List<MeasurementInput> inputs = request.measurements();
        if (inputs.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION, "telemetry.emptyBatch");
        }
        if (inputs.size() > properties.telemetry().maxBatchSize()) {
            throw new ApiException(ErrorCode.VALIDATION, "telemetry.batchTooLarge");
        }
        inputs.forEach(this::validateMeasurement);

        Instant now = Instant.now();
        TelemetryBatch batch = new TelemetryBatch();
        batch.setId(request.batchId());
        batch.setTenantId(device.tenantId());
        batch.setPostId(device.postId());
        batch.setDeviceSentAt(request.deviceSentAt());
        batch.setReceivedAt(now);
        batch.setMeasurementCount(inputs.size());

        List<TelemetryMeasurement> measurements = new ArrayList<>(inputs.size());
        for (MeasurementInput input : inputs) {
            TelemetryMeasurement measurement = new TelemetryMeasurement();
            measurement.setBatchId(batch.getId());
            measurement.setPostId(device.postId());
            measurement.setTenantId(device.tenantId());
            measurement.setMeasuredAt(input.measuredAt());
            measurement.setTemperatureC(input.temperatureC());
            measurement.setVoltageV(input.voltageV());
            measurement.setRssi(input.rssi());
            measurement.setOnline(input.online() == null || input.online());
            measurements.add(measurement);
        }

        try {
            batchRepository.saveAndFlush(batch);
        } catch (DataIntegrityViolationException ex) {
            TelemetryBatch concurrent = batchRepository.findById(request.batchId()).orElseThrow();
            return duplicateResponse(concurrent);
        }
        measurementRepository.saveAll(measurements);
        touchPost(device.postId(), now);
        auditService.log("INGEST", "TELEMETRY_BATCH", batch.getId(), null);
        rulesEngine.evaluateTelemetry(device.tenantId(), device.postId(), measurements);
        return new BatchResponse(batch.getId(), true, false, batch.getMeasurementCount());
    }

    @Transactional(readOnly = true)
    public PageResponse<MeasurementResponse> query(UUID postId, Instant from, Instant to, Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        postRepository.findByIdAndTenantId(postId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
        Instant effectiveTo = (to == null) ? Instant.now() : to;
        Instant effectiveFrom = (from == null) ? effectiveTo.minus(24, ChronoUnit.HOURS) : from;
        var page = measurementRepository
                .findAllByTenantIdAndPostIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(
                        tenantId, postId, effectiveFrom, effectiveTo, pageable)
                .map(MeasurementResponse::from);
        return PageResponse.from(page);
    }

    private BatchResponse duplicateResponse(TelemetryBatch batch) {
        return new BatchResponse(batch.getId(), true, true, batch.getMeasurementCount());
    }

    private void touchPost(UUID postId, Instant now) {
        postRepository.findById(postId).ifPresent(post -> {
            post.setLastSeenAt(now);
            postRepository.save(post);
        });
    }

    private AuthPrincipal.Device requireDevice() {
        AuthPrincipal principal = securityUtils.requirePrincipal();
        if (!(principal instanceof AuthPrincipal.Device device)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "error.forbidden");
        }
        return device;
    }

    private void validateMeasurement(MeasurementInput input) {
        boolean tempInvalid = input.temperatureC() != null
                && (input.temperatureC().compareTo(TEMP_MIN) < 0 || input.temperatureC().compareTo(TEMP_MAX) > 0);
        boolean voltageInvalid = input.voltageV() != null
                && (input.voltageV().signum() < 0 || input.voltageV().compareTo(VOLTAGE_MAX) > 0);
        boolean rssiInvalid = input.rssi() != null && (input.rssi() < -120 || input.rssi() > 0);
        if (tempInvalid || voltageInvalid || rssiInvalid) {
            throw new ApiException(ErrorCode.VALIDATION, "telemetry.invalidMeasurement");
        }
    }
}
