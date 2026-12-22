package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.ThresholdProfileService;
import org.chivqsss.web.dto.ProfileDtos.ProfileRequest;
import org.chivqsss.web.dto.ProfileDtos.ProfileResponse;

import java.util.List;
import java.util.UUID;

/**
 * API CRUD профілів порогів.
 */
@RestController
@RequestMapping("/api/v1/threshold-profiles")
@Tag(name = "Профілі порогів")
public class ThresholdProfileController {

    private final ThresholdProfileService profileService;

    public ThresholdProfileController(ThresholdProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    @Operation(summary = "Перелік профілів порогів")
    public List<ProfileResponse> list() {
        return profileService.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати профіль порогів")
    public ProfileResponse get(@PathVariable UUID id) {
        return profileService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Створити профіль порогів")
    public ProfileResponse create(@Valid @RequestBody ProfileRequest request) {
        return profileService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити профіль порогів")
    public ProfileResponse update(@PathVariable UUID id, @Valid @RequestBody ProfileRequest request) {
        return profileService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Видалити профіль порогів")
    public void delete(@PathVariable UUID id) {
        profileService.delete(id);
    }
}
