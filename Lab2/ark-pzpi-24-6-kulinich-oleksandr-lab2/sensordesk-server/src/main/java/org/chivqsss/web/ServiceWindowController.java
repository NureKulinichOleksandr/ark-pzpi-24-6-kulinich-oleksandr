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
import org.chivqsss.service.ServiceWindowService;
import org.chivqsss.web.dto.WindowDtos.WindowRequest;
import org.chivqsss.web.dto.WindowDtos.WindowResponse;

import java.util.List;
import java.util.UUID;

/**
 * API CRUD сервісних вікон об'єкта.
 */
@RestController
@RequestMapping("/api/v1/sites/{siteId}/service-windows")
@Tag(name = "Сервісні вікна")
public class ServiceWindowController {

    private final ServiceWindowService windowService;

    public ServiceWindowController(ServiceWindowService windowService) {
        this.windowService = windowService;
    }

    @GetMapping
    @Operation(summary = "Перелік сервісних вікон об'єкта")
    public List<WindowResponse> list(@PathVariable UUID siteId) {
        return windowService.list(siteId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Створити сервісне вікно")
    public WindowResponse create(@PathVariable UUID siteId, @Valid @RequestBody WindowRequest request) {
        return windowService.create(siteId, request);
    }

    @PutMapping("/{windowId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити сервісне вікно")
    public WindowResponse update(@PathVariable UUID siteId, @PathVariable UUID windowId,
                                 @Valid @RequestBody WindowRequest request) {
        return windowService.update(siteId, windowId, request);
    }

    @DeleteMapping("/{windowId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Видалити сервісне вікно")
    public void delete(@PathVariable UUID siteId, @PathVariable UUID windowId) {
        windowService.delete(siteId, windowId);
    }
}
