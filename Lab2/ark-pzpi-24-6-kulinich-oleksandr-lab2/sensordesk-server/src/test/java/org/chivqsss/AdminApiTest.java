package org.chivqsss;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Перевірка функцій адміністрування: бекапи БД та експорт/імпорт даних.
 */
class AdminApiTest extends AbstractIntegrationTest {

    private static final String IMPORT_BUNDLE = """
            {
              "thresholdProfiles": [
                {"name": "Новий профіль", "tempMinC": 0, "tempMaxC": 50, "voltageMinV": 10.0,
                 "offlineMinutes": 10, "stableMinutes": 5}
              ],
              "sites": [
                {"name": "Новий об'єкт", "address": "м. Харків, вул. Нова, 1", "criticality": "HIGH",
                 "timeZone": "Europe/Kyiv"}
              ],
              "serviceWindows": [
                {"siteName": "Новий об'єкт", "dayOfWeek": 2, "startTime": "09:00", "endTime": "18:00"}
              ],
              "posts": [
                {"siteName": "Новий об'єкт", "thresholdProfileName": "Новий профіль",
                 "name": "Пост Новий", "serialNumber": "SD-NEW-1", "model": "ESP32"}
              ],
              "instructions": [
                {"postSerialNumber": "SD-NEW-1", "content": "Інструкція нового поста"}
              ],
              "users": [
                {"email": "new-admin@sensordesk.local", "fullName": "Новий Адмін", "role": "ADMIN",
                 "locale": "uk", "timeZone": "Europe/Kyiv", "unitSystem": "METRIC", "enabled": true,
                 "password": "Passw0rd!"}
              ]
            }
            """;

    @Test
    void nonAdminCannotUseAdminApi() throws Exception {
        String token = tokenFor("dispatcher@sensordesk.local");
        mockMvc.perform(get("/api/v1/admin/backups").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void createListAndDownloadBackup() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        MvcResult created = mockMvc.perform(post("/api/v1/admin/backups")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", startsWith("manual-")))
                .andExpect(jsonPath("$.type").value("MANUAL"))
                .andExpect(jsonPath("$.sizeBytes", greaterThan(0)))
                .andReturn();
        String name = objectMapper.readTree(created.getResponse().getContentAsString()).get("name").asText();

        mockMvc.perform(get("/api/v1/admin/backups").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value(name));

        MvcResult download = mockMvc.perform(get("/api/v1/admin/backups/" + name)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        String sql = download.getResponse().getContentAsString();
        assertTrue(sql.contains("PostgreSQL database dump"));
        assertTrue(sql.contains("CREATE TABLE"));
    }

    @Test
    void restoreBackupReturnsDatabaseToBackupState() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        MvcResult created = mockMvc.perform(post("/api/v1/admin/backups")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated()).andReturn();
        String name = objectMapper.readTree(created.getResponse().getContentAsString()).get("name").asText();

        mockMvc.perform(post("/api/v1/sites")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Тимчасовий об'єкт", "criticality", "LOW"))))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(post("/api/v1/admin/backups/" + name + "/restore")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(name));

        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void exportJsonContainsTenantData() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        mockMvc.perform(get("/api/v1/admin/export").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        startsWith("attachment; filename=\"sensordesk-export.json\"")))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.thresholdProfiles.length()").value(1))
                .andExpect(jsonPath("$.sites.length()").value(1))
                .andExpect(jsonPath("$.serviceWindows.length()").value(3))
                .andExpect(jsonPath("$.posts.length()").value(3))
                .andExpect(jsonPath("$.instructions.length()").value(1))
                .andExpect(jsonPath("$.users.length()").value(4));
    }

    @Test
    void importJsonCreatesAndUpdatesEntities() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        mockMvc.perform(post("/api/v1/admin/import")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(IMPORT_BUNDLE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.thresholdProfiles").value(1))
                .andExpect(jsonPath("$.sites").value(1))
                .andExpect(jsonPath("$.serviceWindows").value(1))
                .andExpect(jsonPath("$.posts").value(1))
                .andExpect(jsonPath("$.instructions").value(1))
                .andExpect(jsonPath("$.users").value(1));

        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(5));

        mockMvc.perform(post("/api/v1/admin/import")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(IMPORT_BUNDLE))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(5));

        tokenFor("new-admin@sensordesk.local");
    }

    @Test
    void exportCsvZipAndImportCsvRoundTrip() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        MvcResult export = mockMvc.perform(get("/api/v1/admin/export")
                        .param("format", "csv")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andReturn();
        byte[] zip = export.getResponse().getContentAsByteArray();
        assertTrue(zip.length > 0);

        MockMultipartFile file = new MockMultipartFile("file", "export.zip", "application/zip", zip);
        mockMvc.perform(multipart("/api/v1/admin/import/csv").file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sites").value(1))
                .andExpect(jsonPath("$.posts").value(3))
                .andExpect(jsonPath("$.users").value(4));

        mockMvc.perform(get("/api/v1/sites").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void importWithUnknownSiteIsRejected() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        String bundle = """
                {"posts": [{"siteName": "Невідомий об'єкт", "name": "Пост", "serialNumber": "SD-X"}]}
                """;
        mockMvc.perform(post("/api/v1/admin/import")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(bundle))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("VALIDATION"));
    }

    @Test
    void missingBackupReturnsNotFound() throws Exception {
        String token = tokenFor("admin@sensordesk.local");
        mockMvc.perform(get("/api/v1/admin/backups/not-found.sql")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
