package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.ManagedCertificate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ManagedCertificateRepository extends JpaRepository<ManagedCertificate, UUID> {

    List<ManagedCertificate> findAllByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    Optional<ManagedCertificate> findByIdAndTenantId(UUID id, UUID tenantId);
}
