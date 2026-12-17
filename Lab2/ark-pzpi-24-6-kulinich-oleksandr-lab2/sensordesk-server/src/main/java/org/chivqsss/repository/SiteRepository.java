package org.chivqsss.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.Site;

import java.util.Optional;
import java.util.UUID;

public interface SiteRepository extends JpaRepository<Site, UUID> {

    Page<Site> findAllByTenantId(UUID tenantId, Pageable pageable);

    Optional<Site> findByIdAndTenantId(UUID id, UUID tenantId);
}
