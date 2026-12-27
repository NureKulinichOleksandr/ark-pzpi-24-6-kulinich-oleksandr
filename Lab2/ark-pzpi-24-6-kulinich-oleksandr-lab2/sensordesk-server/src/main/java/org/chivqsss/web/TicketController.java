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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.domains.TicketPriority;
import org.chivqsss.domains.TicketStatus;
import org.chivqsss.service.AssignmentSuggestionService;
import org.chivqsss.service.TicketService;
import org.chivqsss.web.dto.PageResponse;
import org.chivqsss.web.dto.TicketDtos.AssigneeSuggestion;
import org.chivqsss.web.dto.TicketDtos.AssignRequest;
import org.chivqsss.web.dto.TicketDtos.StatusRequest;
import org.chivqsss.web.dto.TicketDtos.TicketRequest;
import org.chivqsss.web.dto.TicketDtos.TicketResponse;

import java.util.List;
import java.util.UUID;

/**
 * API заявок на обслуговування: черга, життєвий цикл, призначення.
 */
@RestController
@RequestMapping("/api/v1/tickets")
@Tag(name = "Заявки")
public class TicketController {

    private final TicketService ticketService;
    private final AssignmentSuggestionService assignmentSuggestionService;

    public TicketController(TicketService ticketService,
                            AssignmentSuggestionService assignmentSuggestionService) {
        this.ticketService = ticketService;
        this.assignmentSuggestionService = assignmentSuggestionService;
    }

    @GetMapping
    @Operation(summary = "Черга заявок із фільтрами за станом, пріоритетом і постом")
    public PageResponse<TicketResponse> search(@RequestParam(required = false) TicketStatus status,
                                               @RequestParam(required = false) TicketPriority priority,
                                               @RequestParam(required = false) UUID postId,
                                               @PageableDefault(size = 20) Pageable pageable) {
        return ticketService.search(status, priority, postId, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Отримати заявку")
    public TicketResponse get(@PathVariable UUID id) {
        return ticketService.get(id);
    }

    @GetMapping("/{id}/suggest-assignee")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Рекомендовані техніки для заявки (завантаження та сервісні вікна)")
    public List<AssigneeSuggestion> suggestAssignee(@PathVariable UUID id) {
        return assignmentSuggestionService.suggest(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Створити заявку")
    public TicketResponse create(@Valid @RequestBody TicketRequest request) {
        return ticketService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Оновити заявку")
    public TicketResponse update(@PathVariable UUID id, @Valid @RequestBody TicketRequest request) {
        return ticketService.update(id, request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Призначити техніка на заявку")
    public TicketResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignRequest request) {
        return ticketService.assign(id, request);
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER', 'TECHNICIAN')")
    @Operation(summary = "Змінити стан заявки (за таблицею переходів)")
    public TicketResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        return ticketService.changeStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCHER')")
    @Operation(summary = "Видалити заявку")
    public void delete(@PathVariable UUID id) {
        ticketService.delete(id);
    }
}
