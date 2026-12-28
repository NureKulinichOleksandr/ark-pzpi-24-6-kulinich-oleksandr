package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.chivqsss.service.NotificationService;
import org.chivqsss.web.dto.NotificationDtos.NotificationResponse;
import org.chivqsss.web.dto.PageResponse;

import java.util.UUID;

/**
 * API push-сповіщень поточного користувача.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Сповіщення")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Сповіщення поточного користувача")
    public PageResponse<NotificationResponse> list(@PageableDefault(size = 20) Pageable pageable) {
        return notificationService.list(pageable);
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Позначити сповіщення прочитаним")
    public NotificationResponse markRead(@PathVariable UUID id) {
        return notificationService.markRead(id);
    }
}
