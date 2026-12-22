package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.SelfTestService;
import org.chivqsss.web.dto.SelfTestDtos.SelfTestRequest;
import org.chivqsss.web.dto.SelfTestDtos.SelfTestResponse;

import java.util.UUID;

/**
 * API самотестів: приймання від пристрою та перегляд користувачами.
 */
@RestController
@RequestMapping("/api/v1/self-tests")
@Tag(name = "Самотести")
public class SelfTestController {

    private final SelfTestService selfTestService;

    public SelfTestController(SelfTestService selfTestService) {
        this.selfTestService = selfTestService;
    }

    @PostMapping
    @SecurityRequirement(name = "deviceKey")
    @Operation(summary = "Прийняти результат самотесту (ідемпотентно за testId)")
    public ResponseEntity<SelfTestResponse> ingest(@Valid @RequestBody SelfTestRequest request) {
        SelfTestService.IngestResult result = selfTestService.ingest(request);
        HttpStatus status = result.duplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(result.response());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати самотест за ідентифікатором")
    public SelfTestResponse get(@PathVariable UUID id) {
        return selfTestService.get(id);
    }
}
