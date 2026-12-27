package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.chivqsss.domains.DailyAggregate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyAggregateRepository extends JpaRepository<DailyAggregate, UUID> {

    List<DailyAggregate> findAllByTenantIdAndPostIdAndAggregateDateBetweenOrderByAggregateDateAsc(
            UUID tenantId, UUID postId, LocalDate from, LocalDate to);

    Optional<DailyAggregate> findByPostIdAndAggregateDate(UUID postId, LocalDate aggregateDate);

    @Query("""
            SELECT COALESCE(SUM(a.downtimeMinutes), 0) FROM DailyAggregate a
            WHERE a.tenantId = :tenantId AND a.aggregateDate BETWEEN :from AND :to
            """)
    long sumDowntimeMinutes(@Param("tenantId") UUID tenantId,
                            @Param("from") LocalDate from,
                            @Param("to") LocalDate to);
}
