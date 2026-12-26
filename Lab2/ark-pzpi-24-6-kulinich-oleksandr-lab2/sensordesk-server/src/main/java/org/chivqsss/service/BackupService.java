package org.chivqsss.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.chivqsss.config.AppProperties;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.web.dto.AdminDtos.BackupResponse;
import org.chivqsss.web.dto.AdminDtos.RestoreResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Сервіс резервного копіювання БД: ручний та автоматичний pg_dump, список,
 * завантаження і відновлення. Команди pg_dump/psql виконуються в контейнері PostgreSQL.
 */
@Service
public class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
    private static final String EXTENSION = ".sql";

    private final Path backupDir;
    private final String container;
    private final String username;
    private final String database;
    private final AuditService auditService;

    public BackupService(AppProperties properties,
                         @Value("${spring.datasource.url}") String jdbcUrl,
                         @Value("${spring.datasource.username}") String username,
                         AuditService auditService) {
        this.backupDir = Paths.get(properties.backup().dir()).toAbsolutePath().normalize();
        this.container = properties.backup().container();
        this.username = username;
        this.database = parseDatabase(jdbcUrl);
        this.auditService = auditService;
        try {
            Files.createDirectories(backupDir);
        } catch (IOException ex) {
            throw new IllegalStateException("Не вдалося створити каталог бекапів " + backupDir, ex);
        }
    }

    /**
     * Ручний бекап, ініційований адміністратором.
     */
    public BackupResponse createManualBackup() {
        BackupResponse response = createBackup("manual");
        auditService.log("BACKUP", "DATABASE", null, "{\"name\":\"" + response.name() + "\"}");
        return response;
    }

    /**
     * Автоматичний бекап за розкладом.
     */
    @Scheduled(cron = "${sensordesk.backup.cron:0 0 3 * * *}")
    public void scheduledBackup() {
        try {
            createBackup("auto");
        } catch (RuntimeException ex) {
            log.error("Автоматичний бекап не вдався: {}", ex.getMessage());
        }
    }

    public List<BackupResponse> list() {
        try (Stream<Path> files = Files.list(backupDir)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(EXTENSION))
                    .sorted(Comparator.comparing(this::lastModified).reversed())
                    .map(this::toResponse)
                    .toList();
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.INTERNAL, "backup.failed");
        }
    }

    public Resource download(String name) {
        return new FileSystemResource(resolveBackup(name));
    }

    /**
     * Відновлення БД із файлу резервної копії через psql.
     */
    public RestoreResponse restore(String name) {
        Path file = resolveBackup(name);
        ProcessBuilder builder = new ProcessBuilder(
                "docker", "exec", "-i", container, "psql",
                "-U", username, "-d", database,
                "-v", "ON_ERROR_STOP=1", "-q");
        builder.redirectInput(file.toFile());
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exit = process.waitFor();
            if (exit != 0) {
                log.warn("psql restore ({}) завершився з кодом {}: {}", name, exit, output);
                throw new ApiException(ErrorCode.INTERNAL, "backup.restoreFailed");
            }
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.INTERNAL, "backup.restoreFailed");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(ErrorCode.INTERNAL, "backup.restoreFailed");
        }
        Instant restoredAt = Instant.now();
        auditService.log("RESTORE", "DATABASE", null, "{\"name\":\"" + name + "\"}");
        return new RestoreResponse(name, restoredAt);
    }

    private synchronized BackupResponse createBackup(String type) {
        String name = type + "-" + LocalDateTime.now().format(NAME_FORMAT) + EXTENSION;
        Path target = backupDir.resolve(name);
        ProcessBuilder builder = new ProcessBuilder(
                "docker", "exec", container, "pg_dump",
                "-U", username, "-d", database,
                "--clean", "--if-exists", "--no-owner", "--no-privileges");
        builder.redirectOutput(target.toFile());
        builder.redirectErrorStream(false);
        try {
            Process process = builder.start();
            String error = new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8);
            int exit = process.waitFor();
            if (exit != 0) {
                Files.deleteIfExists(target);
                log.warn("pg_dump завершився з кодом {}: {}", exit, error);
                throw new ApiException(ErrorCode.INTERNAL, "backup.failed");
            }
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.INTERNAL, "backup.failed");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(ErrorCode.INTERNAL, "backup.failed");
        }
        return toResponse(target);
    }

    private Path resolveBackup(String name) {
        if (name == null || name.contains("..") || !name.matches("[A-Za-z0-9._-]+\\.sql")) {
            throw new ApiException(ErrorCode.NOT_FOUND, "backup.notFound");
        }
        Path file = backupDir.resolve(name).normalize();
        if (!file.startsWith(backupDir) || !Files.isRegularFile(file)) {
            throw new ApiException(ErrorCode.NOT_FOUND, "backup.notFound");
        }
        return file;
    }

    private BackupResponse toResponse(Path file) {
        try {
            String name = file.getFileName().toString();
            String type = name.startsWith("auto-") ? "SCHEDULED" : "MANUAL";
            return new BackupResponse(name, Files.size(file),
                    Files.getLastModifiedTime(file).toInstant(), type);
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.INTERNAL, "backup.failed");
        }
    }

    private Instant lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toInstant();
        } catch (IOException ex) {
            return Instant.EPOCH;
        }
    }

    private static String parseDatabase(String jdbcUrl) {
        int slash = jdbcUrl.lastIndexOf('/');
        String database = slash >= 0 ? jdbcUrl.substring(slash + 1) : jdbcUrl;
        int query = database.indexOf('?');
        if (query >= 0) {
            database = database.substring(0, query);
        }
        return database;
    }
}
