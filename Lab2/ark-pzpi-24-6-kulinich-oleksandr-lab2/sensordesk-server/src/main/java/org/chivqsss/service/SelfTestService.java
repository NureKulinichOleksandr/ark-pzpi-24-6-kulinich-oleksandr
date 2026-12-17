package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.SelfTest;
import org.chivqsss.domains.SelfTestCheck;
import org.chivqsss.domains.Verdict;
import org.chivqsss.domains.Visit;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.SelfTestRepository;
import org.chivqsss.repository.VisitRepository;
import org.chivqsss.security.AuthPrincipal;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.SelfTestDtos.CheckInput;
import org.chivqsss.web.dto.SelfTestDtos.SelfTestRequest;
import org.chivqsss.web.dto.SelfTestDtos.SelfTestResponse;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Сервіс самотестів: приймання результатів від пристроїв (ідемпотентно за testId)
 * та обчислення загального вердикту.
 */
@Service
public class SelfTestService {

    private final SelfTestRepository selfTestRepository;
    private final VisitRepository visitRepository;
    private final PostRepository postRepository;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public SelfTestService(SelfTestRepository selfTestRepository, VisitRepository visitRepository,
                           PostRepository postRepository, SecurityUtils securityUtils, AuditService auditService) {
        this.selfTestRepository = selfTestRepository;
        this.visitRepository = visitRepository;
        this.postRepository = postRepository;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    /**
     * Результат приймання: відповідь і ознака повторного надсилання.
     */
    public record IngestResult(SelfTestResponse response, boolean duplicate) {
    }

    @Transactional
    public IngestResult ingest(SelfTestRequest request) {
        AuthPrincipal.Device device = requireDevice();
        Optional<SelfTest> existing = selfTestRepository.findById(request.testId());
        if (existing.isPresent()) {
            return new IngestResult(SelfTestResponse.from(existing.get()), true);
        }
        UUID visitId = resolveVisit(request.visitId(), device);

        SelfTest test = new SelfTest();
        test.setId(request.testId());
        test.setTenantId(device.tenantId());
        test.setPostId(device.postId());
        test.setVisitId(visitId);
        test.setTriggerSource(request.triggerSource());
        test.setStartedAt(request.startedAt());
        test.setFinishedAt(request.finishedAt());
        test.setReceivedAt(Instant.now());
        for (CheckInput input : request.checks()) {
            SelfTestCheck check = new SelfTestCheck();
            check.setId(UUID.randomUUID());
            check.setName(input.name());
            check.setResult(input.result());
            check.setCritical(input.critical());
            check.setMeasuredValue(input.measuredValue());
            check.setThresholdValue(input.thresholdValue());
            check.setDetails(input.details());
            test.addCheck(check);
        }
        test.setVerdict(computeVerdict(test));
        SelfTest saved = selfTestRepository.save(test);
        auditService.log("INGEST", "SELF_TEST", saved.getId(), null);
        return new IngestResult(SelfTestResponse.from(saved), false);
    }

    @Transactional(readOnly = true)
    public PageResponse<SelfTestResponse> list(UUID postId, Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        postRepository.findByIdAndTenantId(postId, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "post.notFound"));
        return PageResponse.from(
                selfTestRepository.findAllByTenantIdAndPostId(tenantId, postId, pageable).map(SelfTestResponse::from));
    }

    @Transactional(readOnly = true)
    public SelfTestResponse get(UUID id) {
        UUID tenantId = securityUtils.currentTenantId();
        SelfTest test = selfTestRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "selfTest.notFound"));
        return SelfTestResponse.from(test);
    }

    /**
     * Загальний вердикт: FAIL за провалу критичної перевірки, інакше WARN за наявності
     * будь-якого WARN/FAIL, інакше PASS.
     */
    private Verdict computeVerdict(SelfTest test) {
        boolean anyWarnOrFail = false;
        for (SelfTestCheck check : test.getChecks()) {
            if (check.getResult() == Verdict.FAIL && check.isCritical()) {
                return Verdict.FAIL;
            }
            if (check.getResult() != Verdict.PASS) {
                anyWarnOrFail = true;
            }
        }
        return anyWarnOrFail ? Verdict.WARN : Verdict.PASS;
    }

    private UUID resolveVisit(UUID visitId, AuthPrincipal.Device device) {
        if (visitId == null) {
            return null;
        }
        Visit visit = visitRepository.findByIdAndTenantId(visitId, device.tenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "visit.notFound"));
        if (!visit.getPostId().equals(device.postId())) {
            throw new ApiException(ErrorCode.VALIDATION, "visit.ticketMismatch");
        }
        return visit.getId();
    }

    private AuthPrincipal.Device requireDevice() {
        AuthPrincipal principal = securityUtils.requirePrincipal();
        if (!(principal instanceof AuthPrincipal.Device device)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "error.forbidden");
        }
        return device;
    }
}
