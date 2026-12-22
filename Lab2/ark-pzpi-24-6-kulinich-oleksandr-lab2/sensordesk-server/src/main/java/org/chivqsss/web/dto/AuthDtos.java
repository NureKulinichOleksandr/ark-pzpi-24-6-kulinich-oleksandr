package org.chivqsss.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.UnitSystem;
import org.chivqsss.domains.User;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO автентифікації та профілю користувача.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record RefreshRequest(@NotBlank String refreshToken) {
    }

    public record TokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn,
            UserResponse user) {
    }

    public record UserResponse(
            UUID id,
            UUID tenantId,
            String email,
            String fullName,
            Role role,
            String locale,
            String timeZone,
            UnitSystem unitSystem,
            boolean enabled,
            Instant createdAt) {

        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getTenantId(), user.getEmail(), user.getFullName(),
                    user.getRole(), user.getLocale(), user.getTimeZone(), user.getUnitSystem(),
                    user.isEnabled(), user.getCreatedAt());
        }
    }
}
