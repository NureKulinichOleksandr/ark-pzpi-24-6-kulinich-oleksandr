package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.DiagnosticProposal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DiagnosticProposalRepository extends JpaRepository<DiagnosticProposal, UUID> {

    List<DiagnosticProposal> findAllByTenantIdAndTicketIdOrderByCreatedAtDesc(UUID tenantId, UUID ticketId);

    Optional<DiagnosticProposal> findByIdAndTenantId(UUID id, UUID tenantId);
}
