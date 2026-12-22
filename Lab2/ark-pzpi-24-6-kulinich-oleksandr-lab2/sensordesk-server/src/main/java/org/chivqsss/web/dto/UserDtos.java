package org.chivqsss.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.UnitSystem;

/**
 * DTO керування користувачами (адміністрування).
 */
public final class UserDtos {

    private UserDtos() {
    }

    public record UserRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @Size(min = 8, max = 100) String password,
            @NotBlank @Size(max = 200) String fullName,
            @NotNull Role role,
            @Size(max = 10) String locale,
            @Size(max = 50) String timeZone,
            UnitSystem unitSystem) {
    }
}
