package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.ServiceWindow;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceWindowRepository extends JpaRepository<ServiceWindow, UUID> {

    List<ServiceWindow> findBySiteId(UUID siteId);

    Optional<ServiceWindow> findByIdAndSiteId(UUID id, UUID siteId);
}
