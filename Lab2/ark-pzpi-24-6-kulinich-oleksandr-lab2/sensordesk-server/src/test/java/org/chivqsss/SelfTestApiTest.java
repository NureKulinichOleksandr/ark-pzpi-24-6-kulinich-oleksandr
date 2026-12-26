package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка приймання самотестів: обчислення вердикту, ідемпотентність, автентифікація.
 */
class SelfTestApiTest extends AbstractIntegrationTest {

    private Map<String, Object> check(String name, String result, boolean critical) {
        return Map.of("name", name, "result", result, "critical", critical,
                "measuredValue", 24.5, "thresholdValue", 40.0, "details", "ok");
    }

    private Map<String, Object> testBody(UUID testId, List<Map<String, Object>> checks) {
        return Map.of("testId", testId.toString(), "triggerSource", "BUTTON",
                "startedAt", Instant.now().minusSeconds(60).toString(),
                "finishedAt", Instant.now().toString(),
                "checks", checks);
    }

    @Test
    void allPassGivesPassVerdict() throws Exception {
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(testBody(newId(), List.of(
                                check("identity", "PASS", true),
                                check("temperature", "PASS", true))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("PASS"))
                .andExpect(jsonPath("$.checks.length()").value(2));
    }

    @Test
    void criticalFailGivesFailVerdict() throws Exception {
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(testBody(newId(), List.of(
                                check("identity", "PASS", true),
                                check("voltage", "FAIL", true))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("FAIL"));
    }

    @Test
    void nonCriticalWarnGivesWarnVerdict() throws Exception {
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(testBody(newId(), List.of(
                                check("identity", "PASS", true),
                                check("indicator", "WARN", false))))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.verdict").value("WARN"));
    }

    @Test
    void duplicateTestIdIsIdempotent() throws Exception {
        UUID testId = newId();
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(testBody(testId, List.of(check("identity", "PASS", true))))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", DEVICE_KEY_1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(testBody(testId, List.of(check("identity", "PASS", true))))))
                .andExpect(status().isOk());
    }

    @Test
    void invalidDeviceKeyIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/self-tests")
                        .header("X-Device-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(testBody(newId(), List.of(check("identity", "PASS", true))))))
                .andExpect(status().isUnauthorized());
    }
}
