package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.AuthService;
import org.chivqsss.web.dto.AuthDtos.LoginRequest;
import org.chivqsss.web.dto.AuthDtos.RefreshRequest;
import org.chivqsss.web.dto.AuthDtos.TokenResponse;
import org.chivqsss.web.dto.AuthDtos.UserResponse;

/**
 * API автентифікації та профілю поточного користувача.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Автентифікація")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Вхід за email і паролем, отримання JWT-токенів")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Оновлення пари токенів за refresh-токеном")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Профіль поточного користувача")
    public UserResponse me() {
        return authService.me();
    }
}
