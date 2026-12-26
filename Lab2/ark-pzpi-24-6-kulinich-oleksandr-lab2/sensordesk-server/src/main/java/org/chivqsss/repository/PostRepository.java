package org.chivqsss.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.PostStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {

    List<Post> findAllByStatus(PostStatus status);

    Page<Post> findAllByTenantId(UUID tenantId, Pageable pageable);

    Page<Post> findAllByTenantIdAndSiteId(UUID tenantId, UUID siteId, Pageable pageable);

    Optional<Post> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Post> findByTenantIdAndSerialNumber(UUID tenantId, String serialNumber);

    Optional<Post> findByDeviceKeyHash(String deviceKeyHash);

    boolean existsByTenantIdAndSerialNumber(UUID tenantId, String serialNumber);
}
