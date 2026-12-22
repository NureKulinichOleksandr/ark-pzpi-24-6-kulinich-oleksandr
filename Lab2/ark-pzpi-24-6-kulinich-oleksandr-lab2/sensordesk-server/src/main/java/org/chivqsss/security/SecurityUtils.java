package org.chivqsss.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;

import java.util.UUID;

/**
 * Допоміжний компонент для доступу до поточного автентифікованого суб'єкта.
 */
@Component
public class SecurityUtils {

    /**
     * Повертає поточного суб'єкта або кидає помилку автентифікації.
     */
    public AuthPrincipal requirePrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthPrincipal principal)) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "error.unauthorized");
        }
        return principal;
    }

    /**
     * Повертає поточного користувача (не пристрій).
     */
    public AuthPrincipal.User requireUser() {
        AuthPrincipal principal = requirePrincipal();
        if (!(principal instanceof AuthPrincipal.User user)) {
            throw new ApiException(ErrorCode.FORBIDDEN, "error.forbidden");
        }
        return user;
    }

    public UUID currentTenantId() {
        return requirePrincipal().tenantId();
    }
}
