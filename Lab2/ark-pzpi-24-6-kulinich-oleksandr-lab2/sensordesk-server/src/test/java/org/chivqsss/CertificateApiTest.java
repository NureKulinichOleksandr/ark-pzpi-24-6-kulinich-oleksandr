package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка управління сертифікатами (адміністрування).
 */
class CertificateApiTest extends AbstractIntegrationTest {

    @Test
    void adminManagesCertificates() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        String created = mockMvc.perform(post("/api/v1/admin/certificates")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "TLS sensor-desk.local",
                                "type", "TLS",
                                "subject", "CN=sensor-desk.local",
                                "fingerprint", "AB:CD:EF",
                                "validFrom", "2026-01-01T00:00:00Z",
                                "validTo", "2027-01-01T00:00:00Z"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("TLS sensor-desk.local"))
                .andExpect(jsonPath("$.type").value("TLS"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(created).get("id").asText();

        mockMvc.perform(get("/api/v1/admin/certificates").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(delete("/api/v1/admin/certificates/" + id)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/admin/certificates").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].active").value(false));
    }

    @Test
    void invalidPeriodIsRejected() throws Exception {
        String admin = tokenFor("admin@sensordesk.local");
        mockMvc.perform(post("/api/v1/admin/certificates")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "name", "Bad cert",
                                "type", "DEVICE",
                                "validFrom", "2027-01-01T00:00:00Z",
                                "validTo", "2026-01-01T00:00:00Z"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    void dispatcherCannotManageCertificates() throws Exception {
        String dispatcher = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/admin/certificates")
                        .header("Authorization", "Bearer " + dispatcher))
                .andExpect(status().isForbidden());
    }
}
