package org.chivqsss.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.SelfTest;

import java.util.Optional;
import java.util.UUID;

public interface SelfTestRepository extends JpaRepository<SelfTest, UUID> {

    Optional<SelfTest> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<SelfTest> findFirstByTenantIdAndVisitIdOrderByReceivedAtDesc(UUID tenantId, UUID visitId);

    Page<SelfTest> findAllByTenantIdAndPostId(UUID tenantId, UUID postId, Pageable pageable);
}
