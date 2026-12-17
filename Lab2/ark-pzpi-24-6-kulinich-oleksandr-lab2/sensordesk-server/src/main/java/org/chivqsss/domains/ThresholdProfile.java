package org.chivqsss.domains;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Профіль порогів поста: межі температури й напруги, час недоступності
 * та час стабільної телеметрії для підтвердження відновлення.
 */
@Entity
@Table(name = "threshold_profiles")
public class ThresholdProfile {

    @Id
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "temp_min_c", nullable = false, precision = 6, scale = 2)
    private BigDecimal tempMinC;

    @Column(name = "temp_max_c", nullable = false, precision = 6, scale = 2)
    private BigDecimal tempMaxC;

    @Column(name = "voltage_min_v", nullable = false, precision = 6, scale = 2)
    private BigDecimal voltageMinV;

    @Column(name = "offline_minutes", nullable = false)
    private int offlineMinutes;

    @Column(name = "stable_minutes", nullable = false)
    private int stableMinutes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getTempMinC() {
        return tempMinC;
    }

    public void setTempMinC(BigDecimal tempMinC) {
        this.tempMinC = tempMinC;
    }

    public BigDecimal getTempMaxC() {
        return tempMaxC;
    }

    public void setTempMaxC(BigDecimal tempMaxC) {
        this.tempMaxC = tempMaxC;
    }

    public BigDecimal getVoltageMinV() {
        return voltageMinV;
    }

    public void setVoltageMinV(BigDecimal voltageMinV) {
        this.voltageMinV = voltageMinV;
    }

    public int getOfflineMinutes() {
        return offlineMinutes;
    }

    public void setOfflineMinutes(int offlineMinutes) {
        this.offlineMinutes = offlineMinutes;
    }

    public int getStableMinutes() {
        return stableMinutes;
    }

    public void setStableMinutes(int stableMinutes) {
        this.stableMinutes = stableMinutes;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
