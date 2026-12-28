package org.chivqsss.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.CertificateType;
import org.chivqsss.domains.Criticality;
import org.chivqsss.domains.ManagedCertificate;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketType;
import org.chivqsss.domains.UnitSystem;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * DTO функцій адміністрування: резервне копіювання та експорт/імпорт даних.
 */
public final class AdminDtos {

    private AdminDtos() {
    }

    public record BackupResponse(String name, long sizeBytes, Instant createdAt, String type) {
    }

    public record RestoreResponse(String name, Instant restoredAt) {
    }

    public record ImportResult(int thresholdProfiles, int sites, int serviceWindows,
                               int posts, int instructions, int users) {
    }

    public record AggregateRecalcResponse(LocalDate date, int posts) {
    }

    public record RuleSettings(
            Map<TicketType, Map<Criticality, TicketPriority>> priorities,
            Map<TicketPriority, Integer> responseMinutes) {
    }

    public record RetentionResult(int auditEntriesDeleted, int usersAnonymized) {
    }

    public record CertificateRequest(
            @NotBlank @Size(max = 150) String name,
            @NotNull CertificateType type,
            @Size(max = 300) String subject,
            @Size(max = 128) String fingerprint,
            Instant validFrom,
            Instant validTo) {
    }

    public record CertificateResponse(
            UUID id,
            String name,
            CertificateType type,
            String subject,
            String fingerprint,
            Instant validFrom,
            Instant validTo,
            boolean active,
            Instant createdAt) {

        public static CertificateResponse from(ManagedCertificate certificate) {
            return new CertificateResponse(certificate.getId(), certificate.getName(), certificate.getType(),
                    certificate.getSubject(), certificate.getFingerprint(), certificate.getValidFrom(),
                    certificate.getValidTo(), certificate.isActive(), certificate.getCreatedAt());
        }
    }

    public record ExchangeBundle(
            Integer version,
            Instant exportedAt,
            @Valid List<ThresholdProfileData> thresholdProfiles,
            @Valid List<SiteData> sites,
            @Valid List<ServiceWindowData> serviceWindows,
            @Valid List<PostData> posts,
            @Valid List<InstructionData> instructions,
            @Valid List<UserData> users) {
    }

    public record ThresholdProfileData(
            @NotBlank @Size(max = 100) String name,
            @NotNull BigDecimal tempMinC,
            @NotNull BigDecimal tempMaxC,
            @NotNull BigDecimal voltageMinV,
            @Positive int offlineMinutes,
            @Positive int stableMinutes) {
    }

    public record SiteData(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 300) String address,
            @NotNull Criticality criticality,
            @Size(max = 50) String timeZone) {
    }

    public record ServiceWindowData(
            @NotBlank String siteName,
            @Min(1) @Max(7) short dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            LocalDate validFrom,
            LocalDate validTo) {
    }

    public record PostData(
            @NotBlank String siteName,
            @Size(max = 100) String thresholdProfileName,
            @NotBlank @Size(max = 200) String name,
            @NotBlank @Size(max = 100) String serialNumber,
            @Size(max = 100) String model,
            @Size(max = 50) String firmwareVersion,
            @Size(max = 100) String deviceKey) {
    }

    public record InstructionData(
            @NotBlank String postSerialNumber,
            @NotBlank String content) {
    }

    public record UserData(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(max = 200) String fullName,
            @NotNull Role role,
            @Size(max = 10) String locale,
            @Size(max = 50) String timeZone,
            UnitSystem unitSystem,
            Boolean enabled,
            @Size(min = 8, max = 100) String password) {
    }
}
