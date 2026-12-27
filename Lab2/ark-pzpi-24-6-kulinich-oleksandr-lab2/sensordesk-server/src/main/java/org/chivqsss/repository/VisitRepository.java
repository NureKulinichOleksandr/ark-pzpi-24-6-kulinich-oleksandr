package org.chivqsss.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.Visit;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VisitRepository extends JpaRepository<Visit, UUID> {

    Optional<Visit> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Visit> findByTicketId(UUID ticketId);

    Optional<Visit> findFirstByTenantIdAndTicketIdOrderByCreatedAtDesc(UUID tenantId, UUID ticketId);

    Page<Visit> findAllByTenantId(UUID tenantId, Pageable pageable);

    Page<Visit> findAllByTenantIdAndTechnicianId(UUID tenantId, UUID technicianId, Pageable pageable);
}
