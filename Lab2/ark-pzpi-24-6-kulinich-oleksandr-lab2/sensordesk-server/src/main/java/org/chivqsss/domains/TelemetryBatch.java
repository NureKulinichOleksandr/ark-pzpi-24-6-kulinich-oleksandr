package org.chivqsss.domains;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Пакет телеметрії. Ідентифікатор (batchId) генерує пристрій;
 * повторне надсилання того самого пакета не дублює вимірювання (ідемпотентність).
 */
@Entity
@Table(name = "telemetry_batches")
public class TelemetryBatch {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "device_sent_at")
    private Instant deviceSentAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "measurement_count", nullable = false)
    private int measurementCount;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public UUID getPostId() {
        return postId;
    }

    public void setPostId(UUID postId) {
        this.postId = postId;
    }

    public Instant getDeviceSentAt() {
        return deviceSentAt;
    }

    public void setDeviceSentAt(Instant deviceSentAt) {
        this.deviceSentAt = deviceSentAt;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(Instant receivedAt) {
        this.receivedAt = receivedAt;
    }

    public int getMeasurementCount() {
        return measurementCount;
    }

    public void setMeasurementCount(int measurementCount) {
        this.measurementCount = measurementCount;
    }
}
