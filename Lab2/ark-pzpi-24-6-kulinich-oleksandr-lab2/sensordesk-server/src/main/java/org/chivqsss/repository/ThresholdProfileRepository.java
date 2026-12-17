package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.ThresholdProfile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ThresholdProfileRepository extends JpaRepository<ThresholdProfile, UUID> {

    List<ThresholdProfile> findAllByTenantId(UUID tenantId);

    Optional<ThresholdProfile> findByIdAndTenantId(UUID id, UUID tenantId);
}
