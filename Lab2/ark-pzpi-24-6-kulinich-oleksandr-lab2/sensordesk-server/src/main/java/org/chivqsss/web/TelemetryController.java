package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.TelemetryService;
import org.chivqsss.web.dto.TelemetryDtos.BatchRequest;
import org.chivqsss.web.dto.TelemetryDtos.BatchResponse;

/**
 * API приймання телеметрії від IoT-постів (автентифікація за ключем пристрою).
 */
@RestController
@RequestMapping("/api/v1/telemetry")
@Tag(name = "Телеметрія (пристрій)")
public class TelemetryController {

    private final TelemetryService telemetryService;

    public TelemetryController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @PostMapping("/batches")
    @SecurityRequirement(name = "deviceKey")
    @Operation(summary = "Прийняти пакет телеметрії (ідемпотентно за batchId)")
    public ResponseEntity<BatchResponse> ingest(@Valid @RequestBody BatchRequest request) {
        BatchResponse response = telemetryService.ingest(request);
        HttpStatus status = response.duplicate() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(response);
    }
}
