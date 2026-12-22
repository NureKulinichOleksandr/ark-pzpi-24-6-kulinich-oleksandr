package org.chivqsss.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.chivqsss.domains.SelfTest;
import org.chivqsss.domains.SelfTestCheck;
import org.chivqsss.domains.TriggerSource;
import org.chivqsss.domains.Verdict;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * DTO самотесту поста та його перевірок.
 */
public final class SelfTestDtos {

    private SelfTestDtos() {
    }

    public record CheckInput(
            @NotBlank String name,
            @NotNull Verdict result,
            boolean critical,
            BigDecimal measuredValue,
            BigDecimal thresholdValue,
            String details) {
    }

    public record SelfTestRequest(
            @NotNull UUID testId,
            UUID visitId,
            @NotNull TriggerSource triggerSource,
            @NotNull Instant startedAt,
            @NotNull Instant finishedAt,
            @NotEmpty @Valid List<CheckInput> checks) {
    }

    public record CheckResponse(
            String name,
            Verdict result,
            boolean critical,
            BigDecimal measuredValue,
            BigDecimal thresholdValue,
            String details) {

        public static CheckResponse from(SelfTestCheck check) {
            return new CheckResponse(check.getName(), check.getResult(), check.isCritical(),
                    check.getMeasuredValue(), check.getThresholdValue(), check.getDetails());
        }
    }

    public record SelfTestResponse(
            UUID id,
            UUID postId,
            UUID visitId,
            TriggerSource triggerSource,
            Verdict verdict,
            Instant startedAt,
            Instant finishedAt,
            Instant receivedAt,
            List<CheckResponse> checks) {

        public static SelfTestResponse from(SelfTest test) {
            List<CheckResponse> checks = test.getChecks().stream().map(CheckResponse::from).toList();
            return new SelfTestResponse(test.getId(), test.getPostId(), test.getVisitId(),
                    test.getTriggerSource(), test.getVerdict(), test.getStartedAt(),
                    test.getFinishedAt(), test.getReceivedAt(), checks);
        }
    }
}
