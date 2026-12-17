package org.chivqsss.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.User;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.security.JwtService;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AuthDtos.LoginRequest;
import org.chivqsss.web.dto.AuthDtos.RefreshRequest;
import org.chivqsss.web.dto.AuthDtos.TokenResponse;
import org.chivqsss.web.dto.AuthDtos.UserResponse;

import java.util.UUID;

/**
 * Сервіс автентифікації: вхід за email/паролем, оновлення токенів, поточний профіль.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, SecurityUtils securityUtils, AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "auth.badCredentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "auth.badCredentials");
        }
        if (!user.isEnabled()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "auth.userDisabled");
        }
        auditService.log("LOGIN", "USER", user.getId(), null);
        return buildTokens(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse refresh(RefreshRequest request) {
        Claims claims;
        try {
            claims = jwtService.parse(request.refreshToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "auth.invalidRefresh");
        }
        if (!jwtService.isRefreshToken(claims)) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "auth.invalidRefresh");
        }
        UUID userId = jwtService.extractUserId(claims);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "auth.invalidRefresh"));
        if (!user.isEnabled()) {
            throw new ApiException(ErrorCode.FORBIDDEN, "auth.userDisabled");
        }
        return buildTokens(user);
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        UUID userId = securityUtils.requireUser().userId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "user.notFound"));
        return UserResponse.from(user);
    }

    private TokenResponse buildTokens(User user) {
        return new TokenResponse(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                "Bearer",
                jwtService.accessTokenTtlSeconds(),
                UserResponse.from(user));
    }
}
