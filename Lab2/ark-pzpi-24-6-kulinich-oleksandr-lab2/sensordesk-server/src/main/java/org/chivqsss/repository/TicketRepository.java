package org.chivqsss.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.domains.TicketType;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    Optional<Ticket> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Ticket> findFirstByTenantIdAndPostIdAndTypeAndStatusNotInOrderByCreatedAtDesc(
            UUID tenantId, UUID postId, TicketType type, Collection<TicketStatus> closedStatuses);

    List<Ticket> findAllByTenantIdAndCreatedAtBetween(UUID tenantId, Instant from, Instant to);

    List<Ticket> findAllByTenantIdAndCreatedBy(UUID tenantId, UUID createdBy);

    List<Ticket> findAllByTenantIdAndAssigneeId(UUID tenantId, UUID assigneeId);

    /**
     * Пошук заявок із довільними фільтрами (стан, пріоритет, пост).
     *_Null_ означає «без фільтра».
     */
    @Query("""
            SELECT t FROM Ticket t
            WHERE t.tenantId = :tenantId
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:postId IS NULL OR t.postId = :postId)
            """)
    Page<Ticket> search(@Param("tenantId") UUID tenantId,
                        @Param("status") TicketStatus status,
                        @Param("priority") TicketPriority priority,
                        @Param("postId") UUID postId,
                        Pageable pageable);
}
