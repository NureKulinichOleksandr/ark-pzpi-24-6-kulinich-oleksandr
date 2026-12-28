package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка LLM-чернеток плану діагностики за інструкцією поста та їх погодження.
 */
class DiagnosticApiTest extends AbstractIntegrationTest {

    private String createTicket(String token, String postId) throws Exception {
        String response = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("postId", postId, "type", "MANUAL", "priority", "HIGH",
                                "title", "Діагностика-тест"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    @Test
    void draftApproveFlow() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        String ticketId = createTicket(dispatcher, POST_1);

        MvcResult draft = mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/diagnostics/draft")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketId").value(ticketId))
                .andExpect(jsonPath("$.status").value("PROPOSED"))
                .andExpect(jsonPath("$.instructionVersion").value(1))
                .andExpect(jsonPath("$.content", containsString("фрагмент 1")))
                .andExpect(jsonPath("$.references.length()").value(greaterThanOrEqualTo(2)))
                .andReturn();
        String proposalId = objectMapper.readTree(draft.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/diagnostics")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(proposalId));

        mockMvc.perform(post("/api/v1/diagnostics/" + proposalId + "/approve")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedBy").exists())
                .andExpect(jsonPath("$.decidedAt").exists());

        mockMvc.perform(post("/api/v1/diagnostics/" + proposalId + "/reject")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void rejectFlow() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        String ticketId = createTicket(dispatcher, POST_1);
        String response = mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/diagnostics/draft")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String proposalId = objectMapper.readTree(response).get("id").asText();

        mockMvc.perform(post("/api/v1/diagnostics/" + proposalId + "/reject")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void draftWithoutInstructionReturnsNotFound() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        String ticketId = createTicket(dispatcher, POST_2);
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/diagnostics/draft")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void customerCannotCreateDraft() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        String ticketId = createTicket(dispatcher, POST_1);
        String customer = tokenFor("customer@sensordesk.local");
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/diagnostics/draft")
                        .header("Authorization", "Bearer " + customer))
                .andExpect(status().isForbidden());
    }
}
