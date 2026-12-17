package org.chivqsss.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.TelemetryMeasurement;

import java.time.Instant;
import java.util.UUID;

public interface TelemetryMeasurementRepository extends JpaRepository<TelemetryMeasurement, Long> {

    Page<TelemetryMeasurement> findAllByTenantIdAndPostIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(
            UUID tenantId, UUID postId, Instant from, Instant to, Pageable pageable);

    long countByBatchId(UUID batchId);
}
