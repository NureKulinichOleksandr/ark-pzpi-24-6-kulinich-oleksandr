package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.DiagnosticService;
import org.chivqsss.web.dto.DiagnosticDtos.DiagnosticProposalResponse;

import java.util.List;
import java.util.UUID;

/**
 * API LLM-чернеток плану діагностики за інструкцією поста.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Діагностика")
public class DiagnosticController {

    private final DiagnosticService diagnosticService;

    public DiagnosticController(DiagnosticService diagnosticService) {
        this.diagnosticService = diagnosticService;
    }

    @PostMapping("/tickets/{ticketId}/diagnostics/draft")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'TECHNICIAN')")
    @Operation(summary = "Сформувати чернетку плану діагностики за інструкцією поста")
    public DiagnosticProposalResponse draft(@PathVariable UUID ticketId) {
        return diagnosticService.draft(ticketId);
    }

    @GetMapping("/tickets/{ticketId}/diagnostics")
    @Operation(summary = "Перелік чернеток діагностики заявки")
    public List<DiagnosticProposalResponse> list(@PathVariable UUID ticketId) {
        return diagnosticService.list(ticketId);
    }

    @GetMapping("/diagnostics/{id}")
    @Operation(summary = "Отримати чернетку діагностики")
    public DiagnosticProposalResponse get(@PathVariable UUID id) {
        return diagnosticService.get(id);
    }

    @PostMapping("/diagnostics/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'TECHNICIAN')")
    @Operation(summary = "Погодити чернетку плану діагностики")
    public DiagnosticProposalResponse approve(@PathVariable UUID id) {
        return diagnosticService.approve(id);
    }

    @PostMapping("/diagnostics/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'TECHNICIAN')")
    @Operation(summary = "Відхилити чернетку плану діагностики")
    public DiagnosticProposalResponse reject(@PathVariable UUID id) {
        return diagnosticService.reject(id);
    }
}
