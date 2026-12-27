package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.chivqsss.domains.AuditLog;
import org.chivqsss.domains.User;
import org.chivqsss.repository.AuditLogRepository;
import org.chivqsss.repository.UserRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка GDPR: експорт даних суб'єкта та політика зберігання персональних даних.
 */
class GdprRetentionTest extends AbstractIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void userDataExportContainsPersonalData() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        mockMvc.perform(get("/api/v1/users/" + TECHNICIAN_ID + "/export")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.email").value("technician@sensordesk.local"))
                .andExpect(jsonPath("$.profile.fullName").value("Тарас Технік"))
                .andExpect(jsonPath("$.visits.length()").value(1))
                .andExpect(jsonPath("$.visits[0].id").value(VISIT_1))
                .andExpect(jsonPath("$.assignedTickets.length()").value(1))
                .andExpect(jsonPath("$.assignedTickets[0].id").value(TICKET_2))
                .andExpect(jsonPath("$.auditLog").isArray())
                .andExpect(jsonPath("$.createdTickets").isArray());
    }

    @Test
    void dispatcherCannotExportUserData() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/users/" + TECHNICIAN_ID + "/export")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isForbidden());
    }

    @Test
    void retentionAnonymizesDisabledUsersAndDeletesOldAudit() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        String created = mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", "temp-retention@sensordesk.local", "password", PASSWORD,
                                "fullName", "Тимчасовий Користувач", "role", "CUSTOMER"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String userId = objectMapper.readTree(created).get("id").asText();

        User user = userRepository.findById(UUID.fromString(userId)).orElseThrow();
        user.setEnabled(false);
        user.setUpdatedAt(Instant.now().minus(400, ChronoUnit.DAYS));
        userRepository.save(user);

        AuditLog oldAudit = new AuditLog();
        oldAudit.setTenantId(UUID.fromString(DEMO_TENANT));
        oldAudit.setAction("OLD");
        oldAudit.setCreatedAt(Instant.now().minus(400, ChronoUnit.DAYS));
        Long oldId = auditLogRepository.save(oldAudit).getId();

        mockMvc.perform(post("/api/v1/admin/retention/run")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usersAnonymized").value(1))
                .andExpect(jsonPath("$.auditEntriesDeleted").value(greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/v1/users/" + userId).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", startsWith("anonymized-")))
                .andExpect(jsonPath("$.fullName").value("Анонімізовано"));

        assertTrue(auditLogRepository.findById(oldId).isEmpty());

        mockMvc.perform(post("/api/v1/admin/retention/run")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usersAnonymized").value(0));
    }

    @Test
    void retentionForbiddenForDispatcher() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(post("/api/v1/admin/retention/run")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isForbidden());
    }
}
