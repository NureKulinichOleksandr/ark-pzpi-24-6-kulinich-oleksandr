package org.chivqsss.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.ThresholdProfile;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.ThresholdProfileRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.ProfileDtos.ProfileRequest;
import org.chivqsss.web.dto.ProfileDtos.ProfileResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Сервіс CRUD профілів порогів.
 */
@Service
public class ThresholdProfileService {

    private final ThresholdProfileRepository profileRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public ThresholdProfileService(ThresholdProfileRepository profileRepository,
                                   SecurityUtils securityUtils, AuditService auditService) {
        this.profileRepository = profileRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProfileResponse> list() {
        return profileRepository.findAllByTenantId(securityUtils.currentTenantId())
                .stream().map(ProfileResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProfileResponse get(UUID id) {
        return ProfileResponse.from(requireProfile(id));
    }

    @Transactional
    public ProfileResponse create(ProfileRequest request) {
        validate(request);
        Instant now = Instant.now();
        ThresholdProfile profile = new ThresholdProfile();
        profile.setId(UUID.randomUUID());
        profile.setTenantId(securityUtils.currentTenantId());
        applyRequest(profile, request);
        profile.setCreatedAt(now);
        profile.setUpdatedAt(now);
        ThresholdProfile saved = profileRepository.save(profile);
        auditService.log("CREATE", "THRESHOLD_PROFILE", saved.getId(), null);
        return ProfileResponse.from(saved);
    }

    @Transactional
    public ProfileResponse update(UUID id, ProfileRequest request) {
        validate(request);
        ThresholdProfile profile = requireProfile(id);
        applyRequest(profile, request);
        profile.setUpdatedAt(Instant.now());
        ThresholdProfile saved = profileRepository.save(profile);
        auditService.log("UPDATE", "THRESHOLD_PROFILE", saved.getId(), null);
        return ProfileResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        ThresholdProfile profile = requireProfile(id);
        profileRepository.delete(profile);
        auditService.log("DELETE", "THRESHOLD_PROFILE", id, null);
    }

    private ThresholdProfile requireProfile(UUID id) {
        return profileRepository.findByIdAndTenantId(id, securityUtils.currentTenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "profile.notFound"));
    }

    private void validate(ProfileRequest request) {
        if (request.tempMinC().compareTo(request.tempMaxC()) >= 0) {
            throw new ApiException(ErrorCode.VALIDATION, "error.validation");
        }
    }

    private void applyRequest(ThresholdProfile profile, ProfileRequest request) {
        profile.setName(request.name());
        profile.setTempMinC(request.tempMinC());
        profile.setTempMaxC(request.tempMaxC());
        profile.setVoltageMinV(request.voltageMinV());
        profile.setOfflineMinutes(request.offlineMinutes());
        profile.setStableMinutes(request.stableMinutes());
    }
}
