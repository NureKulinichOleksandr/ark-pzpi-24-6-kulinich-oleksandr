package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.SelfTest;
import org.chivqsss.domains.TelemetryMeasurement;
import org.chivqsss.domains.ThresholdProfile;
import org.chivqsss.domains.Ticket;
import org.chivqsss.domains.Verdict;
import org.chivqsss.domains.Visit;
import org.chivqsss.domains.VisitStatus;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.SelfTestRepository;
import org.chivqsss.repository.TelemetryMeasurementRepository;
import org.chivqsss.repository.ThresholdProfileRepository;
import org.chivqsss.repository.VisitRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Перевірка відновлення заявки перед закриттям (DONE): успішний самотест поточного візиту,
 * стабільна телеметрія за stable_minutes та фото-підтвердження техніка.
 */
@Service
public class RecoveryVerificationService {

    private static final long TELEMETRY_GRACE_SECONDS = 60;

    /**
     * Результат перевірки: прапорець успіху та коди причин відмови.
     */
    public record VerificationResult(boolean verified, List<String> reasons) {
    }

    private final VisitRepository visitRepository;
    private final SelfTestRepository selfTestRepository;
    private final TelemetryMeasurementRepository measurementRepository;
    private final PostRepository postRepository;
    private final ThresholdProfileRepository thresholdProfileRepository;

    public RecoveryVerificationService(VisitRepository visitRepository, SelfTestRepository selfTestRepository,
                                       TelemetryMeasurementRepository measurementRepository,
                                       PostRepository postRepository,
                                       ThresholdProfileRepository thresholdProfileRepository) {
        this.visitRepository = visitRepository;
        this.selfTestRepository = selfTestRepository;
        this.measurementRepository = measurementRepository;
        this.postRepository = postRepository;
        this.thresholdProfileRepository = thresholdProfileRepository;
    }

    @Transactional(readOnly = true)
    public VerificationResult verify(Ticket ticket) {
        List<String> reasons = new ArrayList<>();

        Visit visit = visitRepository
                .findFirstByTenantIdAndTicketIdOrderByCreatedAtDesc(ticket.getTenantId(), ticket.getId())
                .orElse(null);
        if (visit == null || visit.getStatus() == VisitStatus.CANCELLED) {
            reasons.add("verify.visitMissing");
        } else {
            if (visit.getPhotoUrl() == null || visit.getPhotoUrl().isBlank()) {
                reasons.add("verify.photoMissing");
            }
            SelfTest selfTest = selfTestRepository
                    .findFirstByTenantIdAndVisitIdOrderByReceivedAtDesc(ticket.getTenantId(), visit.getId())
                    .orElse(null);
            if (selfTest == null) {
                reasons.add("verify.selfTestMissing");
            } else if (selfTest.getVerdict() != Verdict.PASS) {
                reasons.add("verify.selfTestFailed");
            }
        }

        Post post = postRepository.findByIdAndTenantId(ticket.getPostId(), ticket.getTenantId()).orElse(null);
        ThresholdProfile profile = post == null || post.getThresholdProfileId() == null ? null
                : thresholdProfileRepository
                        .findByIdAndTenantId(post.getThresholdProfileId(), ticket.getTenantId()).orElse(null);
        if (post == null || profile == null) {
            reasons.add("verify.profileMissing");
        } else {
            checkStableTelemetry(ticket, profile, reasons);
        }

        return new VerificationResult(reasons.isEmpty(), List.copyOf(reasons));
    }

    private void checkStableTelemetry(Ticket ticket, ThresholdProfile profile, List<String> reasons) {
        Instant now = Instant.now();
        Instant windowStart = now.minus(profile.getStableMinutes(), ChronoUnit.MINUTES);
        List<TelemetryMeasurement> measurements = measurementRepository
                .findAllByTenantIdAndPostIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(
                        ticket.getTenantId(), ticket.getPostId(), windowStart, now, Pageable.unpaged())
                .getContent();
        if (measurements.isEmpty()) {
            reasons.add("verify.telemetryMissing");
            return;
        }
        Instant first = measurements.get(0).getMeasuredAt();
        Instant last = measurements.get(measurements.size() - 1).getMeasuredAt();
        if (first.isAfter(windowStart.plusSeconds(TELEMETRY_GRACE_SECONDS))
                || last.isBefore(now.minusSeconds(TELEMETRY_GRACE_SECONDS))) {
            reasons.add("verify.telemetryNotCovered");
        }
        if (measurements.stream().anyMatch(m -> isOutOfBounds(m, profile))) {
            reasons.add("verify.telemetryUnstable");
        }
    }

    private static boolean isOutOfBounds(TelemetryMeasurement measurement, ThresholdProfile profile) {
        if (!measurement.isOnline()) {
            return true;
        }
        if (measurement.getTemperatureC() != null
                && (measurement.getTemperatureC().compareTo(profile.getTempMinC()) < 0
                || measurement.getTemperatureC().compareTo(profile.getTempMaxC()) > 0)) {
            return true;
        }
        return measurement.getVoltageV() != null
                && measurement.getVoltageV().compareTo(profile.getVoltageMinV()) < 0;
    }
}
