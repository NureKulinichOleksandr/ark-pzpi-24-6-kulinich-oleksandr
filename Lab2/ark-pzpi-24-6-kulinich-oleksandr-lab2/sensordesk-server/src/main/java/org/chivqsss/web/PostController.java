package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.AggregateService;
import org.chivqsss.service.PostService;
import org.chivqsss.service.SelfTestService;
import org.chivqsss.service.TelemetryService;
import org.chivqsss.web.dto.AggregateDtos.AggregateResponse;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.PostDtos.InstructionRequest;
import org.chivqsss.web.dto.PostDtos.InstructionResponse;
import org.chivqsss.web.dto.PostDtos.PostRequest;
import org.chivqsss.web.dto.PostDtos.PostResponse;
import org.chivqsss.web.dto.SelfTestDtos.SelfTestResponse;
import org.chivqsss.web.dto.TelemetryDtos.MeasurementResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * API сенсорних постів: паспорт, інструкція, телеметрія, самотести, агрегати.
 */
@RestController
@RequestMapping("/api/v1/posts")
@Tag(name = "Сенсорні пости")
public class PostController {

    private final PostService postService;
    private final TelemetryService telemetryService;
    private final SelfTestService selfTestService;
    private final AggregateService aggregateService;

    public PostController(PostService postService, TelemetryService telemetryService,
                          SelfTestService selfTestService, AggregateService aggregateService) {
        this.postService = postService;
        this.telemetryService = telemetryService;
        this.selfTestService = selfTestService;
        this.aggregateService = aggregateService;
    }

    @GetMapping
    @Operation(summary = "Перелік постів (фільтр за об'єктом)")
    public PageResponse<PostResponse> list(@RequestParam(required = false) UUID siteId,
                                           @PageableDefault(size = 20) Pageable pageable) {
        return postService.list(siteId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати пост")
    public PostResponse get(@PathVariable UUID id) {
        return postService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Створити пост")
    public PostResponse create(@Valid @RequestBody PostRequest request) {
        return postService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити пост")
    public PostResponse update(@PathVariable UUID id, @Valid @RequestBody PostRequest request) {
        return postService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Видалити пост")
    public void delete(@PathVariable UUID id) {
        postService.delete(id);
    }

    @GetMapping("/{id}/instruction")
    @Operation(summary = "Інструкція поста")
    public InstructionResponse getInstruction(@PathVariable UUID id) {
        return postService.getInstruction(id);
    }

    @PutMapping("/{id}/instruction")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити інструкцію поста")
    public InstructionResponse putInstruction(@PathVariable UUID id,
                                              @Valid @RequestBody InstructionRequest request) {
        return postService.putInstruction(id, request);
    }

    @GetMapping("/{id}/telemetry")
    @Operation(summary = "Вимірювання телеметрії поста за період")
    public PageResponse<MeasurementResponse> telemetry(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 100) Pageable pageable) {
        return telemetryService.query(id, from, to, pageable);
    }

    @GetMapping("/{id}/self-tests")
    @Operation(summary = "Самотести поста")
    public PageResponse<SelfTestResponse> selfTests(@PathVariable UUID id,
                                                    @PageableDefault(size = 20) Pageable pageable) {
        return selfTestService.list(id, pageable);
    }

    @GetMapping("/{id}/aggregates")
    @Operation(summary = "Добові агрегати телеметрії поста")
    public List<AggregateResponse> aggregates(
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return aggregateService.list(id, from, to);
    }
}
