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
import org.chivqsss.service.VisitService;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.VisitDtos.VisitCompleteRequest;
import org.chivqsss.web.dto.VisitDtos.VisitRequest;
import org.chivqsss.web.dto.VisitDtos.VisitResponse;

import java.util.UUID;

/**
 * API візитів техніків.
 */
@RestController
@RequestMapping("/api/v1/visits")
@Tag(name = "Візити")
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @GetMapping
    @Operation(summary = "Перелік візитів (технік бачить лише власні)")
    public PageResponse<VisitResponse> list(@PageableDefault(size = 20) Pageable pageable) {
        return visitService.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати візит")
    public VisitResponse get(@PathVariable UUID id) {
        return visitService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Запланувати візит")
    public VisitResponse create(@Valid @RequestBody VisitRequest request) {
        return visitService.create(request);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'TECHNICIAN')")
    @Operation(summary = "Почати візит")
    public VisitResponse start(@PathVariable UUID id) {
        return visitService.start(id);
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'TECHNICIAN')")
    @Operation(summary = "Завершити візит (необов'язково з фото-підтвердженням)")
    public VisitResponse complete(@PathVariable UUID id,
                                  @Valid @RequestBody(required = false) VisitCompleteRequest request) {
        return visitService.complete(id, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити візит")
    public VisitResponse update(@PathVariable UUID id, @Valid @RequestBody VisitRequest request) {
        return visitService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Видалити візит")
    public void delete(@PathVariable UUID id) {
        visitService.delete(id);
    }
}
