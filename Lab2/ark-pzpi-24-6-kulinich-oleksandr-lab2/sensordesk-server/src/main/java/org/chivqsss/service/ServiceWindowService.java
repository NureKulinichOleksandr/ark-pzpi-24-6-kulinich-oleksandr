package org.chivqsss.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.ServiceWindow;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.ServiceWindowRepository;
import org.chivqsss.repository.SiteRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.WindowDtos.WindowRequest;
import org.chivqsss.web.dto.WindowDtos.WindowResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Сервіс CRUD сервісних вікон об'єкта.
 */
@Service
public class ServiceWindowService {

    private final ServiceWindowRepository windowRepository;
    private final SiteRepository siteRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public ServiceWindowService(ServiceWindowRepository windowRepository, SiteRepository siteRepository,
                                SecurityUtils securityUtils, AuditService auditService) {
        this.windowRepository = windowRepository;
        this.siteRepository = siteRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<WindowResponse> list(UUID siteId) {
        requireSite(siteId);
        return windowRepository.findBySiteId(siteId).stream().map(WindowResponse::from).toList();
    }

    @Transactional
    public WindowResponse create(UUID siteId, WindowRequest request) {
        requireSite(siteId);
        validate(request);
        ServiceWindow window = new ServiceWindow();
        window.setId(UUID.randomUUID());
        window.setSiteId(siteId);
        applyRequest(window, request);
        window.setCreatedAt(Instant.now());
        ServiceWindow saved = windowRepository.save(window);
        auditService.log("CREATE", "SERVICE_WINDOW", saved.getId(), null);
        return WindowResponse.from(saved);
    }

    @Transactional
    public WindowResponse update(UUID siteId, UUID windowId, WindowRequest request) {
        requireSite(siteId);
        validate(request);
        ServiceWindow window = requireWindow(siteId, windowId);
        applyRequest(window, request);
        ServiceWindow saved = windowRepository.save(window);
        auditService.log("UPDATE", "SERVICE_WINDOW", saved.getId(), null);
        return WindowResponse.from(saved);
    }

    @Transactional
    public void delete(UUID siteId, UUID windowId) {
        requireSite(siteId);
        ServiceWindow window = requireWindow(siteId, windowId);
        windowRepository.delete(window);
        auditService.log("DELETE", "SERVICE_WINDOW", windowId, null);
    }

    private void requireSite(UUID siteId) {
        siteRepository.findByIdAndTenantId(siteId, securityUtils.currentTenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "site.notFound"));
    }

    private ServiceWindow requireWindow(UUID siteId, UUID windowId) {
        return windowRepository.findByIdAndSiteId(windowId, siteId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "window.notFound"));
    }

    private void validate(WindowRequest request) {
        if (!request.startTime().isBefore(request.endTime())) {
            throw new ApiException(ErrorCode.VALIDATION, "error.validation");
        }
    }

    private void applyRequest(ServiceWindow window, WindowRequest request) {
        window.setDayOfWeek(request.dayOfWeek());
        window.setStartTime(request.startTime());
        window.setEndTime(request.endTime());
        window.setValidFrom(request.validFrom());
        window.setValidTo(request.validTo());
    }
}
