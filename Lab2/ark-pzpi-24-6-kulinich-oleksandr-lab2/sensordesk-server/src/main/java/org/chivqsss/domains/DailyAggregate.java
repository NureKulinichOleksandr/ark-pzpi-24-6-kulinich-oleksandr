package org.chivqsss.domains;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Добовий агрегат телеметрії поста: середні/екстремальні значення,
 * кількість вимірювань і час простою.
 */
@Entity
@Table(name = "daily_aggregates")
public class DailyAggregate {

    @Id
    private UUID id;

    @Column(name = "post_id", nullable = false)
    private UUID postId;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "aggregate_date", nullable = false)
    private LocalDate aggregateDate;

    @Column(name = "avg_temp_c", precision = 6, scale = 2)
    private BigDecimal avgTempC;

    @Column(name = "min_temp_c", precision = 6, scale = 2)
    private BigDecimal minTempC;

    @Column(name = "max_temp_c", precision = 6, scale = 2)
    private BigDecimal maxTempC;

    @Column(name = "avg_voltage_v", precision = 6, scale = 2)
    private BigDecimal avgVoltageV;

    @Column(name = "min_voltage_v", precision = 6, scale = 2)
    private BigDecimal minVoltageV;

    @Column(name = "max_voltage_v", precision = 6, scale = 2)
    private BigDecimal maxVoltageV;

    @Column(name = "sample_count", nullable = false)
    private int sampleCount;

    @Column(name = "downtime_minutes", nullable = false)
    private int downtimeMinutes;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getPostId() {
        return postId;
    }

    public void setPostId(UUID postId) {
        this.postId = postId;
    }

    public UUID getTenantId() {
        return tenantId;
    }

    public void setTenantId(UUID tenantId) {
        this.tenantId = tenantId;
    }

    public LocalDate getAggregateDate() {
        return aggregateDate;
    }

    public void setAggregateDate(LocalDate aggregateDate) {
        this.aggregateDate = aggregateDate;
    }

    public BigDecimal getAvgTempC() {
        return avgTempC;
    }

    public void setAvgTempC(BigDecimal avgTempC) {
        this.avgTempC = avgTempC;
    }

    public BigDecimal getMinTempC() {
        return minTempC;
    }

    public void setMinTempC(BigDecimal minTempC) {
        this.minTempC = minTempC;
    }

    public BigDecimal getMaxTempC() {
        return maxTempC;
    }

    public void setMaxTempC(BigDecimal maxTempC) {
        this.maxTempC = maxTempC;
    }

    public BigDecimal getAvgVoltageV() {
        return avgVoltageV;
    }

    public void setAvgVoltageV(BigDecimal avgVoltageV) {
        this.avgVoltageV = avgVoltageV;
    }

    public BigDecimal getMinVoltageV() {
        return minVoltageV;
    }

    public void setMinVoltageV(BigDecimal minVoltageV) {
        this.minVoltageV = minVoltageV;
    }

    public BigDecimal getMaxVoltageV() {
        return maxVoltageV;
    }

    public void setMaxVoltageV(BigDecimal maxVoltageV) {
        this.maxVoltageV = maxVoltageV;
    }

    public int getSampleCount() {
        return sampleCount;
    }

    public void setSampleCount(int sampleCount) {
        this.sampleCount = sampleCount;
    }

    public int getDowntimeMinutes() {
        return downtimeMinutes;
    }

    public void setDowntimeMinutes(int downtimeMinutes) {
        this.downtimeMinutes = downtimeMinutes;
    }
}
