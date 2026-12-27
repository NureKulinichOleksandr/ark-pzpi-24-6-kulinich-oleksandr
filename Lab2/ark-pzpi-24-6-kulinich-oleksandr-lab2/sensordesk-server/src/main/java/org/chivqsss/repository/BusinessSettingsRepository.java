package org.chivqsss.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.BusinessSettings;

import java.util.UUID;

public interface BusinessSettingsRepository extends JpaRepository<BusinessSettings, UUID> {
}
