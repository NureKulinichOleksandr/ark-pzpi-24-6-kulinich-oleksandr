package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Instruction;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.PostStatus;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.InstructionRepository;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.SiteRepository;
import org.chivqsss.repository.ThresholdProfileRepository;
import org.chivqsss.security.DeviceKeys;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.PostDtos.InstructionRequest;
import org.chivqsss.web.dto.PostDtos.InstructionResponse;
import org.chivqsss.web.dto.PostDtos.PostRequest;
import org.chivqsss.web.dto.PostDtos.PostResponse;

import java.time.Instant;
import java.util.UUID;

/**
 * Сервіс CRUD сенсорних постів та їхніх інструкцій.
 * Ключ пристрою зберігається лише як SHA-256 хеш.
 */
@Service
public class PostService {

    private final PostRepository postRepository;
    private final SiteRepository siteRepository;
    private final ThresholdProfileRepository profileRepository;
    private final InstructionRepository instructionRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public PostService(PostRepository postRepository, SiteRepository siteRepository,
                       ThresholdProfileRepository profileRepository, InstructionRepository instructionRepository,
                       SecurityUtils securityUtils, AuditService auditService) {
        this.postRepository = postRepository;
        this.siteRepository = siteRepository;
        this.profileRepository = profileRepository;
        this.instructionRepository = instructionRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PostResponse> list(UUID siteId, Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        var page = (siteId == null)
                ? postRepository.findAllByTenantId(tenantId, pageable)
                : postRepository.findAllByTenantIdAndSiteId(tenantId, siteId, pageable);
        return PageResponse.from(page.map(PostResponse::from));
    }

    @Transactional(readOnly = true)
    public PostResponse get(UUID id) {
        return PostResponse.from(requirePost(id));
    }

    @Transactional
    public PostResponse create(PostRequest request) {
        UUID tenantId = securityUtils.currentTenantId();
        requireSite(request.siteId(), tenantId);
        requireProfile(request.thresholdProfileId(), tenantId);
        if (request.deviceKey() == null || request.deviceKey().isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION, "post.deviceKeyRequired");
        }
        if (postRepository.existsByTenantIdAndSerialNumber(tenantId, request.serialNumber())) {
            throw new ApiException(ErrorCode.CONFLICT, "post.serialExists");
        }
        Instant now = Instant.now();
        Post post = new Post();
        post.setId(UUID.randomUUID());
        post.setTenantId(tenantId);
        applyRequest(post, request);
        post.setDeviceKeyHash(DeviceKeys.sha256(request.deviceKey()));
        post.setStatus(request.status() == null ? PostStatus.ACTIVE : request.status());
        post.setInstalledAt(now);
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        Post saved = postRepository.save(post);
        auditService.log("CREATE", "POST", saved.getId(), null);
        return PostResponse.from(saved);
    }

    @Transactional
    public PostResponse update(UUID id, PostRequest request) {
        UUID tenantId = securityUtils.currentTenantId();
        Post post = requirePost(id);
        requireSite(request.siteId(), tenantId);
        requireProfile(request.thresholdProfileId(), tenantId);
        applyRequest(post, request);
        if (request.status() != null) {
            post.setStatus(request.status());
        }
        if (request.deviceKey() != null && !request.deviceKey().isBlank()) {
            post.setDeviceKeyHash(DeviceKeys.sha256(request.deviceKey()));
        }
        post.setUpdatedAt(Instant.now());
        Post saved = postRepository.save(post);
        auditService.log("UPDATE", "POST", saved.getId(), null);
        return PostResponse.from(saved);
    }

    @Transactional
    public void delete(UUID id) {
        Post post = requirePost(id);
        postRepository.delete(post);
        auditService.log("DELETE", "POST", id, null);
    }

    @Transactional(readOnly = true)
    public InstructionResponse getInstruction(UUID postId) {
        requirePost(postId);
        Instruction instruction = instructionRepository.findByPostId(postId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "instruction.notFound"));
        return InstructionResponse.from(instruction);
    }

    @Transactional
    public InstructionResponse putInstruction(UUID postId, InstructionRequest request) {
        requirePost(postId);
        Instant now = Instant.now();
        Instruction instruction = instructionRepository.findByPostId(postId).orElseGet(() -> {
            Instruction created = new Instruction();
            created.setId(UUID.randomUUID());
            created.setPostId(postId);
            created.setVersion(0);
            return created;
        });
        instruction.setContent(request.content());
        instruction.setVersion(instruction.getVersion() + 1);
        instruction.setUpdatedAt(now);
        Instruction saved = instructionRepository.save(instruction);
        auditService.log("UPDATE", "INSTRUCTION", postId, null);
        return InstructionResponse.from(saved);
    }

    private Post requirePost(UUID id) {
        return postRepository.findByIdAndTenantId(id, securityUtils.currentTenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
    }

    private void requireSite(UUID siteId, UUID tenantId) {
        siteRepository.findByIdAndTenantId(siteId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "site.notFound"));
    }

    private void requireProfile(UUID profileId, UUID tenantId) {
        if (profileId != null) {
            profileRepository.findByIdAndTenantId(profileId, tenantId)
                    .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "profile.notFound"));
        }
    }

    private void applyRequest(Post post, PostRequest request) {
        post.setSiteId(request.siteId());
        post.setThresholdProfileId(request.thresholdProfileId());
        post.setName(request.name());
        post.setSerialNumber(request.serialNumber());
        post.setModel(request.model());
        post.setFirmwareVersion(request.firmwareVersion());
    }
}
