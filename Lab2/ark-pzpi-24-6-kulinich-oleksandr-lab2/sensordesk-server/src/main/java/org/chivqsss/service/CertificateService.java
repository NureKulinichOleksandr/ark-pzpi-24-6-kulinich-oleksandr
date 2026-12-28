package org.chivqsss.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.ManagedCertificate;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.ManagedCertificateRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AdminDtos.CertificateRequest;
import org.chivqsss.web.dto.AdminDtos.CertificateResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Управління сертифікатами замовника (TLS, ключі пристроїв, ключі підпису JWT):
 * облік, додавання та відкликання.
 */
@Service
public class CertificateService {

    private final ManagedCertificateRepository certificateRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public CertificateService(ManagedCertificateRepository certificateRepository, SecurityUtils securityUtils,
                              AuditService auditService) {
        this.certificateRepository = certificateRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<CertificateResponse> list() {
        UUID tenantId = securityUtils.currentTenantId();
        return certificateRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(CertificateResponse::from).toList();
    }

    @Transactional
    public CertificateResponse create(CertificateRequest request) {
        if (request.validFrom() != null && request.validTo() != null
                && request.validFrom().isAfter(request.validTo())) {
            throw new ApiException(ErrorCode.VALIDATION, "certificate.invalidPeriod");
        }
        ManagedCertificate certificate = new ManagedCertificate();
        certificate.setId(UUID.randomUUID());
        certificate.setTenantId(securityUtils.currentTenantId());
        certificate.setName(request.name());
        certificate.setType(request.type());
        certificate.setSubject(request.subject());
        certificate.setFingerprint(request.fingerprint());
        certificate.setValidFrom(request.validFrom());
        certificate.setValidTo(request.validTo());
        certificate.setActive(true);
        certificate.setCreatedAt(Instant.now());
        ManagedCertificate saved = certificateRepository.save(certificate);
        auditService.log("CREATE", "CERTIFICATE", saved.getId(), null);
        return CertificateResponse.from(saved);
    }

    @Transactional
    public void revoke(UUID id) {
        UUID tenantId = securityUtils.currentTenantId();
        ManagedCertificate certificate = certificateRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "certificate.notFound"));
        if (certificate.isActive()) {
            certificate.setActive(false);
            certificateRepository.save(certificate);
            auditService.log("REVOKE", "CERTIFICATE", id, null);
        }
    }
}
