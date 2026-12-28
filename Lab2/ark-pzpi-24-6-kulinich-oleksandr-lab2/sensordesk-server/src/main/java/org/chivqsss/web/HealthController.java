package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Публічна перевірка працездатності розгорнутого сервера
 */
@RestController
@Tag(name = "Службові")
public class HealthController {

    @GetMapping("/health")
    @Operation(summary = "Перевірка стану сервера (health-check)")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
