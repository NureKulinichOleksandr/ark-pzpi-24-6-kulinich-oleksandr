package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.AuditService;
import org.chivqsss.web.dto.AuditDtos.AuditResponse;
import org.chivqsss.web.dto.PageResponse;

/**
 * API перегляду журналу аудиту (адміністратор і диспетчер).
 */
@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Аудит")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @Operation(summary = "Журнал аудиту поточного замовника")
    public PageResponse<AuditResponse> list(@PageableDefault(size = 50) Pageable pageable) {
        return auditService.list(pageable);
    }
}
