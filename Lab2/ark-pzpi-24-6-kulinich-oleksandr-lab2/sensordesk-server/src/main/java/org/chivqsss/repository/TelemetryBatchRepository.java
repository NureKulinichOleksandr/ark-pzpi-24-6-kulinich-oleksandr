package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.TelemetryBatch;

import java.util.UUID;

public interface TelemetryBatchRepository extends JpaRepository<TelemetryBatch, UUID> {
}
