package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.DailyAggregate;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DailyAggregateRepository extends JpaRepository<DailyAggregate, UUID> {

    List<DailyAggregate> findAllByTenantIdAndPostIdAndAggregateDateBetweenOrderByAggregateDateAsc(
            UUID tenantId, UUID postId, LocalDate from, LocalDate to);

    Optional<DailyAggregate> findByPostIdAndAggregateDate(UUID postId, LocalDate aggregateDate);
}
