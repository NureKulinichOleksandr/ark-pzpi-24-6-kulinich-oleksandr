package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.UserDataExportService;
import org.chivqsss.service.UserService;
import org.chivqsss.web.dto.AuthDtos.UserResponse;
import org.chivqsss.web.dto.GdprDtos.UserDataExport;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.UserDtos.UserRequest;

import java.util.UUID;

/**
 * API керування користувачами (лише адміністратор).
 */
@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Користувачі")
public class UserController {

    private final UserService userService;
    private final UserDataExportService userDataExportService;

    public UserController(UserService userService, UserDataExportService userDataExportService) {
        this.userService = userService;
        this.userDataExportService = userDataExportService;
    }

    @GetMapping
    @Operation(summary = "Перелік користувачів замовника")
    public PageResponse<UserResponse> list(@PageableDefault(size = 20) Pageable pageable) {
        return userService.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати користувача")
    public UserResponse get(@PathVariable UUID id) {
        return userService.get(id);
    }

    @GetMapping("/{id}/export")
    @Operation(summary = "Експорт персональних даних користувача (GDPR)")
    public UserDataExport export(@PathVariable UUID id) {
        return userDataExportService.export(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Створити користувача")
    public UserResponse create(@Valid @RequestBody UserRequest request) {
        return userService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Оновити користувача")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserRequest request) {
        return userService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Анонімізувати користувача (GDPR)")
    public void anonymize(@PathVariable UUID id) {
        userService.anonymize(id);
    }
}
