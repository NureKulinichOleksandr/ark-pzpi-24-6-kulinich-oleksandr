package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.UnitSystem;
import org.chivqsss.domains.User;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AuthDtos.UserResponse;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.UserDtos.UserRequest;

import java.time.Instant;
import java.util.UUID;

/**
 * Сервіс керування користувачами (адміністрування).
 * Видалення виконується як анонімізація персональних даних зі збереженням запису аудиту (GDPR).
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       SecurityUtils securityUtils, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Pageable pageable) {
        UUID tenantId = securityUtils.currentTenantId();
        return PageResponse.from(userRepository.findAllByTenantId(tenantId, pageable).map(UserResponse::from));
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserResponse.from(requireUser(id));
    }

    @Transactional
    public UserResponse create(UserRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new ApiException(ErrorCode.VALIDATION, "error.validation");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ApiException(ErrorCode.CONFLICT, "user.emailExists");
        }
        Instant now = Instant.now();
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setTenantId(securityUtils.currentTenantId());
        user.setEmail(request.email());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setRole(request.role());
        user.setLocale(request.locale() == null ? "uk" : request.locale());
        user.setTimeZone(request.timeZone() == null ? "Europe/Kyiv" : request.timeZone());
        user.setUnitSystem(request.unitSystem() == null ? UnitSystem.METRIC : request.unitSystem());
        user.setEnabled(true);
        user.setConsentAt(now);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        User saved = userRepository.save(user);
        auditService.log("CREATE", "USER", saved.getId(), null);
        return UserResponse.from(saved);
    }

    @Transactional
    public UserResponse update(UUID id, UserRequest request) {
        User user = requireUser(id);
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setRole(request.role());
        if (request.locale() != null) {
            user.setLocale(request.locale());
        }
        if (request.timeZone() != null) {
            user.setTimeZone(request.timeZone());
        }
        if (request.unitSystem() != null) {
            user.setUnitSystem(request.unitSystem());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        user.setUpdatedAt(Instant.now());
        User saved = userRepository.save(user);
        auditService.log("UPDATE", "USER", saved.getId(), null);
        return UserResponse.from(saved);
    }

    /**
     * Анонімізація користувача: персональні дані видаляються, запис зберігається для аудиту.
     */
    @Transactional
    public void anonymize(UUID id) {
        User user = requireUser(id);
        user.setEmail("anonymized-" + user.getId() + "@removed.local");
        user.setFullName("Анонімізовано");
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setEnabled(false);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        auditService.log("ANONYMIZE", "USER", id, null);
    }

    private User requireUser(UUID id) {
        return userRepository.findByIdAndTenantId(id, securityUtils.currentTenantId())
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user.notFound"));
    }
}
