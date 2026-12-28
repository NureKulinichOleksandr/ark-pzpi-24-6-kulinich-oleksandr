package org.chivqsss.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.chivqsss.service.AdminExchangeService;
import org.chivqsss.service.AggregateService;
import org.chivqsss.service.BackupService;
import org.chivqsss.service.BusinessSettingsService;
import org.chivqsss.service.CertificateService;
import org.chivqsss.service.RetentionService;
import org.chivqsss.web.dto.AdminDtos.AggregateRecalcResponse;
import org.chivqsss.web.dto.AdminDtos.BackupResponse;
import org.chivqsss.web.dto.AdminDtos.CertificateRequest;
import org.chivqsss.web.dto.AdminDtos.CertificateResponse;
import org.chivqsss.web.dto.AdminDtos.ExchangeBundle;
import org.chivqsss.web.dto.AdminDtos.ImportResult;
import org.chivqsss.web.dto.AdminDtos.RestoreResponse;
import org.chivqsss.web.dto.AdminDtos.RetentionResult;
import org.chivqsss.web.dto.AdminDtos.RuleSettings;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * API адміністрування: резервне копіювання БД, експорт та імпорт даних і налаштувань.
 */
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Адміністрування")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final BackupService backupService;
    private final AdminExchangeService exchangeService;
    private final AggregateService aggregateService;
    private final BusinessSettingsService businessSettingsService;
    private final RetentionService retentionService;
    private final CertificateService certificateService;

    public AdminController(BackupService backupService, AdminExchangeService exchangeService,
                           AggregateService aggregateService, BusinessSettingsService businessSettingsService,
                           RetentionService retentionService, CertificateService certificateService) {
        this.backupService = backupService;
        this.exchangeService = exchangeService;
        this.aggregateService = aggregateService;
        this.businessSettingsService = businessSettingsService;
        this.retentionService = retentionService;
        this.certificateService = certificateService;
    }

    @PostMapping("/backups")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Створити резервну копію БД (вручну)")
    public BackupResponse createBackup() {
        return backupService.createManualBackup();
    }

    @GetMapping("/backups")
    @Operation(summary = "Перелік резервних копій")
    public List<BackupResponse> listBackups() {
        return backupService.list();
    }

    @GetMapping("/backups/{name}")
    @Operation(summary = "Завантажити файл резервної копії")
    public ResponseEntity<Resource> downloadBackup(@PathVariable String name) {
        Resource resource = backupService.download(name);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(resource);
    }

    @PostMapping("/backups/{name}/restore")
    @Operation(summary = "Відновити БД із резервної копії")
    public RestoreResponse restoreBackup(@PathVariable String name) {
        return backupService.restore(name);
    }

    @GetMapping("/export")
    @Operation(summary = "Експорт даних і налаштувань замовника (format=json або csv)")
    public ResponseEntity<?> export(@RequestParam(defaultValue = "json") String format) {
        if ("csv".equalsIgnoreCase(format)) {
            byte[] zip = exchangeService.exportCsvZip();
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/zip"))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            ContentDisposition.attachment().filename("sensordesk-export.zip").build().toString())
                    .body(zip);
        }
        ExchangeBundle bundle = exchangeService.exportBundle();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("sensordesk-export.json").build().toString())
                .body(bundle);
    }

    @PostMapping("/import")
    @Operation(summary = "Імпорт даних і налаштувань замовника (JSON)")
    public ImportResult importJson(@Valid @RequestBody ExchangeBundle bundle) {
        return exchangeService.importBundle(bundle);
    }

    @PostMapping(value = "/import/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Імпорт даних і налаштувань замовника (ZIP з CSV)")
    public ImportResult importCsv(@RequestPart("file") MultipartFile file) throws IOException {
        return exchangeService.importCsvZip(file.getBytes());
    }

    @PostMapping("/aggregates/recalculate")
    @Operation(summary = "Перерахувати добові агрегати телеметрії за добу (UTC)")
    public AggregateRecalcResponse recalculateAggregates(@RequestParam(required = false) LocalDate date) {
        LocalDate target = date == null ? LocalDate.now(ZoneOffset.UTC).minusDays(1) : date;
        int posts = aggregateService.recalculate(target);
        return new AggregateRecalcResponse(target, posts);
    }

    @GetMapping("/settings/rules")
    @Operation(summary = "Поточні налаштування бізнес-логіки (матриця пріоритетів, цільовий час реакції)")
    public RuleSettings getRuleSettings() {
        return businessSettingsService.getCurrent();
    }

    @PutMapping("/settings/rules")
    @Operation(summary = "Оновити налаштування бізнес-логіки")
    public RuleSettings updateRuleSettings(@RequestBody RuleSettings request) {
        return businessSettingsService.update(request);
    }

    @PostMapping("/retention/run")
    @Operation(summary = "Виконати політику зберігання персональних даних (аудит, вимкнені користувачі)")
    public RetentionResult runRetention() {
        return retentionService.run();
    }

    @GetMapping("/certificates")
    @Operation(summary = "Перелік сертифікатів замовника")
    public List<CertificateResponse> listCertificates() {
        return certificateService.list();
    }

    @PostMapping("/certificates")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Додати сертифікат (TLS / DEVICE / JWT)")
    public CertificateResponse createCertificate(@Valid @RequestBody CertificateRequest request) {
        return certificateService.create(request);
    }

    @DeleteMapping("/certificates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Відкликати сертифікат")
    public void revokeCertificate(@PathVariable UUID id) {
        certificateService.revoke(id);
    }
}
