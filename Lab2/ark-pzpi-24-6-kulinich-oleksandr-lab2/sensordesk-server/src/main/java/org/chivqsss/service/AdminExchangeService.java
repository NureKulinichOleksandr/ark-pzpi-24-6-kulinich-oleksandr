package org.chivqsss.service;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.chivqsss.domains.Criticality;
import org.chivqsss.domains.Instruction;
import org.chivqsss.domains.Post;
import org.chivqsss.domains.PostStatus;
import org.chivqsss.domains.Role;
import org.chivqsss.domains.ServiceWindow;
import org.chivqsss.domains.Site;
import org.chivqsss.domains.ThresholdProfile;
import org.chivqsss.domains.UnitSystem;
import org.chivqsss.domains.User;
import org.chivqsss.exception.ApiException;
import org.chivqsss.exception.ErrorCode;
import org.chivqsss.repository.InstructionRepository;
import org.chivqsss.repository.PostRepository;
import org.chivqsss.repository.ServiceWindowRepository;
import org.chivqsss.repository.SiteRepository;
import org.chivqsss.repository.ThresholdProfileRepository;
import org.chivqsss.repository.UserRepository;
import org.chivqsss.security.DeviceKeys;
import org.chivqsss.security.SecurityUtils;
import org.chivqsss.web.dto.AdminDtos.ExchangeBundle;
import org.chivqsss.web.dto.AdminDtos.ImportResult;
import org.chivqsss.web.dto.AdminDtos.InstructionData;
import org.chivqsss.web.dto.AdminDtos.PostData;
import org.chivqsss.web.dto.AdminDtos.ServiceWindowData;
import org.chivqsss.web.dto.AdminDtos.SiteData;
import org.chivqsss.web.dto.AdminDtos.ThresholdProfileData;
import org.chivqsss.web.dto.AdminDtos.UserData;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Сервіс експорту/імпорту даних і налаштувань замовника (JSON і CSV-архів).
 * Імпорт виконує upsert за природними ключами: назва профілю/об'єкта,
 * серійний номер поста, email користувача.
 */
@Service
public class AdminExchangeService {

    private final ThresholdProfileRepository thresholdProfileRepository;
    private final SiteRepository siteRepository;
    private final ServiceWindowRepository serviceWindowRepository;
    private final PostRepository postRepository;
    private final InstructionRepository instructionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;
    private final AuditService auditService;

    public AdminExchangeService(ThresholdProfileRepository thresholdProfileRepository,
                               SiteRepository siteRepository,
                               ServiceWindowRepository serviceWindowRepository,
                               PostRepository postRepository,
                               InstructionRepository instructionRepository,
                               UserRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               SecurityUtils securityUtils, AuditService auditService) {
        this.thresholdProfileRepository = thresholdProfileRepository;
        this.siteRepository = siteRepository;
        this.serviceWindowRepository = serviceWindowRepository;
        this.postRepository = postRepository;
        this.instructionRepository = instructionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityUtils = securityUtils;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public ExchangeBundle exportBundle() {
        UUID tenantId = securityUtils.currentTenantId();
        List<ThresholdProfile> profiles = thresholdProfileRepository.findAllByTenantId(tenantId);
        Map<UUID, String> profileNames = new HashMap<>();
        for (ThresholdProfile profile : profiles) {
            profileNames.put(profile.getId(), profile.getName());
        }
        List<Site> sites = siteRepository.findAllByTenantId(tenantId, Pageable.unpaged()).getContent();
        Map<UUID, String> siteNames = new HashMap<>();
        for (Site site : sites) {
            siteNames.put(site.getId(), site.getName());
        }

        List<ServiceWindowData> windows = new ArrayList<>();
        for (Site site : sites) {
            for (ServiceWindow window : serviceWindowRepository.findBySiteId(site.getId())) {
                windows.add(new ServiceWindowData(site.getName(), window.getDayOfWeek(),
                        window.getStartTime(), window.getEndTime(),
                        window.getValidFrom(), window.getValidTo()));
            }
        }

        List<PostData> postData = new ArrayList<>();
        List<InstructionData> instructions = new ArrayList<>();
        List<Post> posts = postRepository.findAllByTenantId(tenantId, Pageable.unpaged()).getContent();
        for (Post post : posts) {
            postData.add(new PostData(siteNames.get(post.getSiteId()),
                    profileNames.get(post.getThresholdProfileId()), post.getName(),
                    post.getSerialNumber(), post.getModel(), post.getFirmwareVersion(), null));
            instructionRepository.findByPostId(post.getId())
                    .ifPresent(instruction -> instructions.add(
                            new InstructionData(post.getSerialNumber(), instruction.getContent())));
        }

        List<UserData> users = userRepository.findAllByTenantId(tenantId, Pageable.unpaged()).getContent()
                .stream()
                .map(user -> new UserData(user.getEmail(), user.getFullName(), user.getRole(),
                        user.getLocale(), user.getTimeZone(), user.getUnitSystem(), user.isEnabled(), null))
                .toList();

        return new ExchangeBundle(
                1,
                Instant.now(),
                profiles.stream()
                        .sorted(Comparator.comparing(ThresholdProfile::getName))
                        .map(p -> new ThresholdProfileData(p.getName(), p.getTempMinC(), p.getTempMaxC(),
                                p.getVoltageMinV(), p.getOfflineMinutes(), p.getStableMinutes()))
                        .toList(),
                sites.stream()
                        .sorted(Comparator.comparing(Site::getName))
                        .map(s -> new SiteData(s.getName(), s.getAddress(), s.getCriticality(), s.getTimeZone()))
                        .toList(),
                windows,
                postData.stream().sorted(Comparator.comparing(PostData::serialNumber)).toList(),
                instructions.stream().sorted(Comparator.comparing(InstructionData::postSerialNumber)).toList(),
                users.stream().sorted(Comparator.comparing(UserData::email)).toList());
    }

    @Transactional
    public ImportResult importBundle(ExchangeBundle bundle) {
        if (bundle == null) {
            throw invalid();
        }
        UUID tenantId = securityUtils.currentTenantId();
        Instant now = Instant.now();

        List<ThresholdProfileData> profileList = safe(bundle.thresholdProfiles());
        List<SiteData> siteList = safe(bundle.sites());
        List<ServiceWindowData> windowList = safe(bundle.serviceWindows());
        List<PostData> postList = safe(bundle.posts());
        List<InstructionData> instructionList = safe(bundle.instructions());
        List<UserData> userList = safe(bundle.users());

        Map<String, ThresholdProfile> profilesByName = new HashMap<>();
        for (ThresholdProfile profile : thresholdProfileRepository.findAllByTenantId(tenantId)) {
            profilesByName.put(profile.getName(), profile);
        }
        int profileCount = 0;
        for (ThresholdProfileData data : profileList) {
            if (isBlank(data.name()) || data.tempMinC() == null || data.tempMaxC() == null
                    || data.voltageMinV() == null || data.tempMinC().compareTo(data.tempMaxC()) >= 0
                    || data.offlineMinutes() <= 0 || data.stableMinutes() <= 0) {
                throw invalid();
            }
            ThresholdProfile profile = profilesByName.get(data.name());
            if (profile == null) {
                profile = new ThresholdProfile();
                profile.setId(UUID.randomUUID());
                profile.setTenantId(tenantId);
                profile.setName(data.name());
                profile.setCreatedAt(now);
                profilesByName.put(data.name(), profile);
            }
            profile.setTempMinC(data.tempMinC());
            profile.setTempMaxC(data.tempMaxC());
            profile.setVoltageMinV(data.voltageMinV());
            profile.setOfflineMinutes(data.offlineMinutes());
            profile.setStableMinutes(data.stableMinutes());
            profile.setUpdatedAt(now);
            thresholdProfileRepository.save(profile);
            profileCount++;
        }

        Map<String, Site> sitesByName = new HashMap<>();
        for (Site site : siteRepository.findAllByTenantId(tenantId, Pageable.unpaged()).getContent()) {
            sitesByName.put(site.getName(), site);
        }
        int siteCount = 0;
        for (SiteData data : siteList) {
            if (isBlank(data.name()) || data.criticality() == null) {
                throw invalid();
            }
            Site site = sitesByName.get(data.name());
            if (site == null) {
                site = new Site();
                site.setId(UUID.randomUUID());
                site.setTenantId(tenantId);
                site.setName(data.name());
                site.setCreatedAt(now);
                sitesByName.put(data.name(), site);
            }
            site.setAddress(data.address());
            site.setCriticality(data.criticality());
            site.setTimeZone(isBlank(data.timeZone()) ? "Europe/Kyiv" : data.timeZone());
            site.setUpdatedAt(now);
            siteRepository.save(site);
            siteCount++;
        }

        int windowCount = 0;
        for (ServiceWindowData data : windowList) {
            if (isBlank(data.siteName()) || data.startTime() == null || data.endTime() == null
                    || data.dayOfWeek() < 1 || data.dayOfWeek() > 7 || !data.startTime().isBefore(data.endTime())) {
                throw invalid();
            }
            Site site = sitesByName.get(data.siteName());
            if (site == null) {
                throw invalid();
            }
            ServiceWindow window = serviceWindowRepository.findBySiteId(site.getId()).stream()
                    .filter(w -> w.getDayOfWeek() == data.dayOfWeek()
                            && w.getStartTime().equals(data.startTime())
                            && w.getEndTime().equals(data.endTime()))
                    .findFirst().orElse(null);
            if (window == null) {
                window = new ServiceWindow();
                window.setId(UUID.randomUUID());
                window.setSiteId(site.getId());
                window.setDayOfWeek(data.dayOfWeek());
                window.setStartTime(data.startTime());
                window.setEndTime(data.endTime());
                window.setCreatedAt(now);
            }
            window.setValidFrom(data.validFrom());
            window.setValidTo(data.validTo());
            serviceWindowRepository.save(window);
            windowCount++;
        }

        int postCount = 0;
        for (PostData data : postList) {
            if (isBlank(data.siteName()) || isBlank(data.name()) || isBlank(data.serialNumber())) {
                throw invalid();
            }
            Site site = sitesByName.get(data.siteName());
            if (site == null) {
                throw invalid();
            }
            UUID profileId = null;
            if (!isBlank(data.thresholdProfileName())) {
                ThresholdProfile profile = profilesByName.get(data.thresholdProfileName());
                if (profile == null) {
                    throw invalid();
                }
                profileId = profile.getId();
            }
            Post post = postRepository.findByTenantIdAndSerialNumber(tenantId, data.serialNumber()).orElse(null);
            if (post == null) {
                post = new Post();
                post.setId(UUID.randomUUID());
                post.setTenantId(tenantId);
                post.setStatus(PostStatus.ACTIVE);
                post.setInstalledAt(now);
                post.setCreatedAt(now);
                post.setDeviceKeyHash(DeviceKeys.sha256(
                        isBlank(data.deviceKey()) ? UUID.randomUUID().toString() : data.deviceKey()));
            } else if (!isBlank(data.deviceKey())) {
                post.setDeviceKeyHash(DeviceKeys.sha256(data.deviceKey()));
            }
            post.setSiteId(site.getId());
            post.setThresholdProfileId(profileId);
            post.setName(data.name());
            post.setSerialNumber(data.serialNumber());
            post.setModel(data.model());
            post.setFirmwareVersion(data.firmwareVersion());
            post.setUpdatedAt(now);
            postRepository.save(post);
            postCount++;
        }

        int instructionCount = 0;
        for (InstructionData data : instructionList) {
            if (isBlank(data.postSerialNumber()) || isBlank(data.content())) {
                throw invalid();
            }
            Post post = postRepository.findByTenantIdAndSerialNumber(tenantId, data.postSerialNumber()).orElse(null);
            if (post == null) {
                throw invalid();
            }
            Instruction instruction = instructionRepository.findByPostId(post.getId()).orElseGet(() -> {
                Instruction created = new Instruction();
                created.setId(UUID.randomUUID());
                created.setPostId(post.getId());
                created.setVersion(0);
                return created;
            });
            instruction.setContent(data.content());
            instruction.setVersion(instruction.getVersion() + 1);
            instruction.setUpdatedAt(now);
            instructionRepository.save(instruction);
            instructionCount++;
        }

        int userCount = 0;
        for (UserData data : userList) {
            if (isBlank(data.email()) || isBlank(data.fullName()) || data.role() == null) {
                throw invalid();
            }
            if (!isBlank(data.password()) && data.password().length() < 8) {
                throw invalid();
            }
            User user = userRepository.findByEmail(data.email()).orElse(null);
            if (user != null && !user.getTenantId().equals(tenantId)) {
                throw new ApiException(ErrorCode.CONFLICT, "user.emailExists");
            }
            if (user == null) {
                if (isBlank(data.password())) {
                    throw invalid();
                }
                user = new User();
                user.setId(UUID.randomUUID());
                user.setTenantId(tenantId);
                user.setEmail(data.email());
                user.setPasswordHash(passwordEncoder.encode(data.password()));
                user.setEnabled(data.enabled() == null || data.enabled());
                user.setConsentAt(now);
                user.setCreatedAt(now);
            } else {
                if (!isBlank(data.password())) {
                    user.setPasswordHash(passwordEncoder.encode(data.password()));
                }
                if (data.enabled() != null) {
                    user.setEnabled(data.enabled());
                }
            }
            user.setFullName(data.fullName());
            user.setRole(data.role());
            user.setLocale(isBlank(data.locale()) ? "uk" : data.locale());
            user.setTimeZone(isBlank(data.timeZone()) ? "Europe/Kyiv" : data.timeZone());
            user.setUnitSystem(data.unitSystem() == null ? UnitSystem.METRIC : data.unitSystem());
            user.setUpdatedAt(now);
            userRepository.save(user);
            userCount++;
        }

        ImportResult result = new ImportResult(profileCount, siteCount, windowCount,
                postCount, instructionCount, userCount);
        auditService.log("IMPORT", "DATA", null,
                "{\"sites\":" + siteCount + ",\"posts\":" + postCount + ",\"users\":" + userCount + "}");
        return result;
    }

    public byte[] exportCsvZip() {
        ExchangeBundle bundle = exportBundle();
        StringBuilder profiles = new StringBuilder("name,tempMinC,tempMaxC,voltageMinV,offlineMinutes,stableMinutes\n");
        for (ThresholdProfileData data : bundle.thresholdProfiles()) {
            profiles.append(csvLine(data.name(), str(data.tempMinC()), str(data.tempMaxC()),
                    str(data.voltageMinV()), String.valueOf(data.offlineMinutes()), String.valueOf(data.stableMinutes())));
        }
        StringBuilder sites = new StringBuilder("name,address,criticality,timeZone\n");
        for (SiteData data : bundle.sites()) {
            sites.append(csvLine(data.name(), data.address(), str(data.criticality()), data.timeZone()));
        }
        StringBuilder windows = new StringBuilder("siteName,dayOfWeek,startTime,endTime,validFrom,validTo\n");
        for (ServiceWindowData data : bundle.serviceWindows()) {
            windows.append(csvLine(data.siteName(), String.valueOf(data.dayOfWeek()), str(data.startTime()),
                    str(data.endTime()), str(data.validFrom()), str(data.validTo())));
        }
        StringBuilder posts = new StringBuilder("siteName,thresholdProfileName,name,serialNumber,model,firmwareVersion,deviceKey\n");
        for (PostData data : bundle.posts()) {
            posts.append(csvLine(data.siteName(), data.thresholdProfileName(), data.name(), data.serialNumber(),
                    data.model(), data.firmwareVersion(), null));
        }
        StringBuilder instructions = new StringBuilder("postSerialNumber,content\n");
        for (InstructionData data : bundle.instructions()) {
            instructions.append(csvLine(data.postSerialNumber(), data.content()));
        }
        StringBuilder users = new StringBuilder("email,fullName,role,locale,timeZone,unitSystem,enabled,password\n");
        for (UserData data : bundle.users()) {
            users.append(csvLine(data.email(), data.fullName(), str(data.role()), data.locale(),
                    data.timeZone(), str(data.unitSystem()), str(data.enabled()), null));
        }

        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ZipOutputStream zip = new ZipOutputStream(out)) {
            putEntry(zip, "threshold_profiles.csv", profiles.toString());
            putEntry(zip, "sites.csv", sites.toString());
            putEntry(zip, "service_windows.csv", windows.toString());
            putEntry(zip, "posts.csv", posts.toString());
            putEntry(zip, "instructions.csv", instructions.toString());
            putEntry(zip, "users.csv", users.toString());
            zip.finish();
            return out.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(ErrorCode.INTERNAL, "backup.failed");
        }
    }

    @Transactional
    public ImportResult importCsvZip(byte[] zipBytes) {
        Map<String, String> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    entries.put(entry.getName(), new String(zip.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } catch (IOException ex) {
            throw invalid();
        }

        List<ThresholdProfileData> profiles = new ArrayList<>();
        for (String[] row : csvRows(entries.get("threshold_profiles.csv"))) {
            profiles.add(new ThresholdProfileData(blankToNull(cell(row, 0)), dec(cell(row, 1)),
                    dec(cell(row, 2)), dec(cell(row, 3)), intVal(cell(row, 4)), intVal(cell(row, 5))));
        }
        List<SiteData> sites = new ArrayList<>();
        for (String[] row : csvRows(entries.get("sites.csv"))) {
            sites.add(new SiteData(blankToNull(cell(row, 0)), blankToNull(cell(row, 1)),
                    criticality(cell(row, 2)), blankToNull(cell(row, 3))));
        }
        List<ServiceWindowData> windows = new ArrayList<>();
        for (String[] row : csvRows(entries.get("service_windows.csv"))) {
            windows.add(new ServiceWindowData(blankToNull(cell(row, 0)), shortVal(cell(row, 1)),
                    timeVal(cell(row, 2)), timeVal(cell(row, 3)), dateVal(cell(row, 4)), dateVal(cell(row, 5))));
        }
        List<PostData> posts = new ArrayList<>();
        for (String[] row : csvRows(entries.get("posts.csv"))) {
            posts.add(new PostData(blankToNull(cell(row, 0)), blankToNull(cell(row, 1)), blankToNull(cell(row, 2)),
                    blankToNull(cell(row, 3)), blankToNull(cell(row, 4)), blankToNull(cell(row, 5)),
                    blankToNull(cell(row, 6))));
        }
        List<InstructionData> instructions = new ArrayList<>();
        for (String[] row : csvRows(entries.get("instructions.csv"))) {
            instructions.add(new InstructionData(blankToNull(cell(row, 0)), blankToNull(cell(row, 1))));
        }
        List<UserData> users = new ArrayList<>();
        for (String[] row : csvRows(entries.get("users.csv"))) {
            users.add(new UserData(blankToNull(cell(row, 0)), blankToNull(cell(row, 1)), role(cell(row, 2)),
                    blankToNull(cell(row, 3)), blankToNull(cell(row, 4)), unitSystem(cell(row, 5)),
                    boolVal(cell(row, 6)), blankToNull(cell(row, 7))));
        }

        return importBundle(new ExchangeBundle(1, Instant.now(), profiles, sites, windows, posts, instructions, users));
    }

    private static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    current.append(ch);
                }
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == ',') {
                row.add(current.toString());
                current.setLength(0);
            } else if (ch == '\n') {
                row.add(current.toString());
                current.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else if (ch != '\r') {
                current.append(ch);
            }
        }
        if (current.length() > 0 || !row.isEmpty()) {
            row.add(current.toString());
            rows.add(row);
        }
        return rows;
    }

    private static List<String[]> csvRows(String content) {
        if (isBlank(content)) {
            return List.of();
        }
        List<List<String>> rows = parseCsv(content);
        List<String[]> result = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.stream().anyMatch(value -> !isBlank(value))) {
                result.add(row.toArray(new String[0]));
            }
        }
        return result;
    }

    private static String cell(String[] row, int index) {
        return index < row.length ? row[index] : "";
    }

    private static String csvField(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static String csvLine(String... values) {
        return Arrays.stream(values).map(AdminExchangeService::csvField).collect(Collectors.joining(",")) + "\n";
    }

    private static void putEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String str(Object value) {
        return value == null ? null : value.toString();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static BigDecimal dec(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ex) {
            throw invalid();
        }
    }

    private static int intVal(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return 0;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            throw invalid();
        }
    }

    private static short shortVal(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return 0;
        }
        try {
            return Short.parseShort(text);
        } catch (NumberFormatException ex) {
            throw invalid();
        }
    }

    private static LocalTime timeVal(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        try {
            return LocalTime.parse(text);
        } catch (RuntimeException ex) {
            throw invalid();
        }
    }

    private static LocalDate dateVal(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (RuntimeException ex) {
            throw invalid();
        }
    }

    private static Boolean boolVal(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        if ("true".equalsIgnoreCase(text)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(text)) {
            return Boolean.FALSE;
        }
        throw invalid();
    }

    private static Criticality criticality(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        try {
            return Criticality.valueOf(text);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static Role role(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        try {
            return Role.valueOf(text);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static UnitSystem unitSystem(String value) {
        String text = blankToNull(value);
        if (text == null) {
            return null;
        }
        try {
            return UnitSystem.valueOf(text);
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static ApiException invalid() {
        return new ApiException(ErrorCode.VALIDATION, "import.invalid");
    }
}
