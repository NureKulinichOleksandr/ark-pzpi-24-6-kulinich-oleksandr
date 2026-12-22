package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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
import org.chivqsss.service.SiteService;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.SiteDtos.SiteRequest;
import org.chivqsss.web.dto.SiteDtos.SiteResponse;

import java.util.UUID;

/**
 * API CRUD об'єктів замовника.
 */
@RestController
@RequestMapping("/api/v1/sites")
@Tag(name = "Об'єкти")
public class SiteController {

    private final SiteService siteService;

    public SiteController(SiteService siteService) {
        this.siteService = siteService;
    }

    @GetMapping
    @Operation(summary = "Перелік об'єктів поточного замовника")
    public PageResponse<SiteResponse> list(@PageableDefault(size = 20) Pageable pageable) {
        return siteService.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати об'єкт за ідентифікатором")
    public SiteResponse get(@PathVariable UUID id) {
        return siteService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Створити об'єкт")
    public SiteResponse create(@Valid @RequestBody SiteRequest request) {
        return siteService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити об'єкт")
    public SiteResponse update(@PathVariable UUID id, @Valid @RequestBody SiteRequest request) {
        return siteService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Видалити об'єкт")
    public void delete(@PathVariable UUID id) {
        siteService.delete(id);
    }
}
