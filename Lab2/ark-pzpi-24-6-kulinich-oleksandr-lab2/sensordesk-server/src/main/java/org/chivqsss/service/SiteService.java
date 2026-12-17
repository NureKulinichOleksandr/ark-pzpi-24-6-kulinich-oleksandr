package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Site;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.SiteRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.SiteDtos.SiteRequest;
import org.chivqsss.web.dto.SiteDtos.SiteResponse;

import java.time.Instant;
import java.util.UUID;

/**
 * Сервіс CRUD об'єктів замовника з ізоляцією за замовником.
 */
@Service
public class SiteService {

    private final SiteRepository siteRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public SiteService(SiteRepository siteRepository, SecurityUtils securityUtils, AuditService auditService) {
        this.siteRepository = siteRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<SiteResponse> list(Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        return PageResponse.from(siteRepository.findAllByTenantId(tenantId, pageable).map(SiteResponse::from));
    }

    @Transactional(readOnly = true)
    public SiteResponse get(UUID id) {
        return SiteResponse.from(requireSite(id));
    }

    @Transactional
    public SiteResponse create(SiteRequest request) {
        Instant now = Instant.now();
        Site site = new Site();
        site.setId(UUID.randomUUID());
        site.setTenantId(securityUtils.currentTenantId());
        applyRequest(site, request);
        site.setCreatedAt(now);
        site.setUpdatedAt(now);
        Site saved = siteRepository.save(site);
        auditService.log("CREATE", "SITE", saved.getId(), null);
        return SiteResponse.from(saved);
    }

    @Transactional
    public SiteResponse update(UUID id, SiteRequest request) {
        Site site = requireSite(id);
        applyRequest(site, request);
        site.setUpdatedAt(Instant.now());
        Site saved = siteRepository.save(site);
        auditService.log("UPDATE", "SITE", saved.getId(), null);
        return SiteResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Site site = requireSite(id);
        siteRepository.delete(site);
        auditService.log("DELETE", "SITE", id, null);
    }

    private Site requireSite(UUID id) {
        return siteRepository.findByIdAndTenantId(id, securityUtils.currentTenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "site.notFound"));
    }

    private void applyRequest(Site site, SiteRequest request) {
        site.setName(request.name());
        site.setAddress(request.address());
        site.setCriticality(request.criticality());
        site.setTimeZone(request.timeZone() == null ? "Europe/Kyiv" : request.timeZone());
    }
}
