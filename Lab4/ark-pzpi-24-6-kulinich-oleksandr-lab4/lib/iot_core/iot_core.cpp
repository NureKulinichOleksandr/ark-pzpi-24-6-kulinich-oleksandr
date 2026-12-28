#include "iot_core.h"

#include <algorithm>
#include <cctype>
#include <cerrno>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <cstring>

namespace sensordesk {

namespace {

std::string trim(const std::string& value) {
    size_t begin = 0;
    while (begin < value.size() && std::isspace(static_cast<unsigned char>(value[begin]))) {
        ++begin;
    }
    size_t end = value.size();
    while (end > begin && std::isspace(static_cast<unsigned char>(value[end - 1]))) {
        --end;
    }
    return value.substr(begin, end - begin);
}

std::string formatDouble(double value, int precision) {
    char buffer[40];
    std::snprintf(buffer, sizeof(buffer), "%.*f", precision, value);
    return std::string(buffer);
}

}  // namespace

const char* verdictToString(Verdict verdict) {
    switch (verdict) {
        case Verdict::PASS:
            return "PASS";
        case Verdict::WARN:
            return "WARN";
        case Verdict::FAIL:
            return "FAIL";
    }
    return "FAIL";
}

Stats computeStats(const std::vector<double>& values) {
    Stats stats;
    if (values.empty()) {
        return stats;
    }
    double sum = 0.0;
    double minValue = values[0];
    double maxValue = values[0];
    for (double value : values) {
        if (!std::isfinite(value)) {
            return Stats{};
        }
        sum += value;
        minValue = std::min(minValue, value);
        maxValue = std::max(maxValue, value);
    }
    stats.count = static_cast<int>(values.size());
    stats.average = sum / stats.count;
    stats.min = minValue;
    stats.max = maxValue;
    stats.spread = maxValue - minValue;
    stats.valid = true;
    return stats;
}

double ntcAdcToCelsius(int adcValue, int maxAdc, double beta) {
    if (adcValue <= 0 || adcValue >= maxAdc || maxAdc <= 0 || beta <= 0.0) {
        return NAN;
    }
    double ratio = static_cast<double>(maxAdc) / static_cast<double>(adcValue) - 1.0;
    if (ratio <= 0.0) {
        return NAN;
    }
    double inverseKelvin = std::log(ratio) / beta + 1.0 / 298.15;
    if (inverseKelvin <= 0.0) {
        return NAN;
    }
    return 1.0 / inverseKelvin - 273.15;
}

double adcToVoltage(int adcValue, int maxAdc, double maxVoltage) {
    if (maxAdc <= 0) {
        return NAN;
    }
    if (adcValue < 0) {
        adcValue = 0;
    }
    if (adcValue > maxAdc) {
        adcValue = maxAdc;
    }
    return static_cast<double>(adcValue) * maxVoltage / static_cast<double>(maxAdc);
}

std::string formatIso8601(time_t epoch) {
    struct tm timeValue;
    gmtime_r(&epoch, &timeValue);
    char buffer[32];
    std::strftime(buffer, sizeof(buffer), "%Y-%m-%dT%H:%M:%SZ", &timeValue);
    return std::string(buffer);
}

std::string makeUuidV4(uint32_t (*rng)()) {
    uint32_t words[4] = {rng(), rng(), rng(), rng()};
    unsigned char bytes[16];
    std::memcpy(bytes, words, sizeof(bytes));
    bytes[6] = static_cast<unsigned char>((bytes[6] & 0x0F) | 0x40);
    bytes[8] = static_cast<unsigned char>((bytes[8] & 0x3F) | 0x80);
    char buffer[40];
    std::snprintf(buffer, sizeof(buffer),
                  "%02x%02x%02x%02x-%02x%02x-%02x%02x-%02x%02x-%02x%02x%02x%02x%02x%02x",
                  bytes[0], bytes[1], bytes[2], bytes[3], bytes[4], bytes[5], bytes[6],
                  bytes[7], bytes[8], bytes[9], bytes[10], bytes[11], bytes[12], bytes[13],
                  bytes[14], bytes[15]);
    return std::string(buffer);
}

bool isUuidFormat(const std::string& value) {
    if (value.size() != 36) {
        return false;
    }
    for (size_t i = 0; i < value.size(); ++i) {
        char ch = value[i];
        if (i == 8 || i == 13 || i == 18 || i == 23) {
            if (ch != '-') {
                return false;
            }
        } else if (!std::isxdigit(static_cast<unsigned char>(ch))) {
            return false;
        }
    }
    return true;
}

Settings defaultSettings() {
    return Settings{};
}

bool validateSettings(const Settings& settings, std::string& error) {
    if (settings.wifiSsid.empty()) {
        error = "wifi_ssid не може бути порожнім";
        return false;
    }
    if (settings.serverUrl.rfind("http://", 0) != 0 &&
        settings.serverUrl.rfind("https://", 0) != 0) {
        error = "server має починатися з http:// або https://";
        return false;
    }
    if (settings.deviceKey.empty()) {
        error = "key не може бути порожнім";
        return false;
    }
    if (settings.deviceName.empty() || settings.bleName.empty()) {
        error = "name/ble_name не можуть бути порожніми";
        return false;
    }
    if (settings.measureIntervalMs < 2000 || settings.measureIntervalMs > 3600000) {
        error = "interval має бути в межах 2000..3600000 мс";
        return false;
    }
    if (settings.heartbeatIntervalMs < 5000 || settings.heartbeatIntervalMs > 3600000) {
        error = "heartbeat має бути в межах 5000..3600000 мс";
        return false;
    }
    if (!(settings.tempMinC < settings.tempMaxC)) {
        error = "temp_min має бути менше temp_max";
        return false;
    }
    if (!(settings.voltageMinV > 0.0) || !(settings.voltageMinV < settings.voltageMaxV)) {
        error = "volt_min має бути більше 0 і менше volt_max";
        return false;
    }
    if (!(settings.tempSpreadWarnC > 0.0)) {
        error = "temp_spread має бути більше 0";
        return false;
    }
    if (!(settings.voltageNoiseWarnV > 0.0)) {
        error = "volt_noise має бути більше 0";
        return false;
    }
    if (settings.rssiWarn < -120 || settings.rssiWarn > 0) {
        error = "rssi_warn має бути в межах -120..0";
        return false;
    }
    if (settings.sampleCount < 1 || settings.sampleCount > 20) {
        error = "samples має бути в межах 1..20";
        return false;
    }
    if (!settings.visitId.empty() && !isUuidFormat(settings.visitId)) {
        error = "visit має бути UUID або порожнім";
        return false;
    }
    return true;
}

std::string serializeSettings(const Settings& settings) {
    std::string out;
    out += "wifi_ssid=" + settings.wifiSsid + "\n";
    out += "wifi_pass=" + settings.wifiPassword + "\n";
    out += "server=" + settings.serverUrl + "\n";
    out += "key=" + settings.deviceKey + "\n";
    out += "name=" + settings.deviceName + "\n";
    out += "ble_name=" + settings.bleName + "\n";
    out += "visit=" + settings.visitId + "\n";
    out += "interval=" + std::to_string(settings.measureIntervalMs) + "\n";
    out += "heartbeat=" + std::to_string(settings.heartbeatIntervalMs) + "\n";
    out += "temp_min=" + formatDouble(settings.tempMinC, 2) + "\n";
    out += "temp_max=" + formatDouble(settings.tempMaxC, 2) + "\n";
    out += "volt_min=" + formatDouble(settings.voltageMinV, 2) + "\n";
    out += "volt_max=" + formatDouble(settings.voltageMaxV, 2) + "\n";
    out += "temp_spread=" + formatDouble(settings.tempSpreadWarnC, 2) + "\n";
    out += "volt_noise=" + formatDouble(settings.voltageNoiseWarnV, 2) + "\n";
    out += "rssi_warn=" + std::to_string(settings.rssiWarn) + "\n";
    out += "samples=" + std::to_string(settings.sampleCount) + "\n";
    return out;
}

bool parseSettings(const std::string& text, Settings& settings, std::string& error) {
    Settings parsed = defaultSettings();
    size_t start = 0;
    while (start <= text.size()) {
        size_t end = text.find('\n', start);
        if (end == std::string::npos) {
            end = text.size();
        }
        std::string line = trim(text.substr(start, end - start));
        if (!line.empty()) {
            size_t eq = line.find('=');
            if (eq == std::string::npos) {
                error = "некоректний рядок налаштувань: " + line;
                return false;
            }
            std::string key = trim(line.substr(0, eq));
            std::string value = trim(line.substr(eq + 1));
            if (!applySetting(parsed, key, value, error)) {
                return false;
            }
        }
        if (end == text.size()) {
            break;
        }
        start = end + 1;
    }
    if (!validateSettings(parsed, error)) {
        return false;
    }
    settings = parsed;
    return true;
}

namespace {

bool parseInteger(const std::string& value, long long& out) {
    if (value.empty()) {
        return false;
    }
    char* end = nullptr;
    errno = 0;
    long long parsed = std::strtoll(value.c_str(), &end, 10);
    if (errno != 0 || end == value.c_str() || *end != '\0') {
        return false;
    }
    out = parsed;
    return true;
}

bool parseDoubleValue(const std::string& value, double& out) {
    if (value.empty()) {
        return false;
    }
    char* end = nullptr;
    errno = 0;
    double parsed = std::strtod(value.c_str(), &end);
    if (errno != 0 || end == value.c_str() || *end != '\0') {
        return false;
    }
    out = parsed;
    return true;
}

}  // namespace

bool applySetting(Settings& settings, const std::string& key, const std::string& value,
                  std::string& error) {
    Settings candidate = settings;
    if (key == "wifi_ssid") {
        candidate.wifiSsid = value;
    } else if (key == "wifi_pass") {
        candidate.wifiPassword = value;
    } else if (key == "server") {
        candidate.serverUrl = value;
        while (!candidate.serverUrl.empty() && candidate.serverUrl.back() == '/') {
            candidate.serverUrl.pop_back();
        }
    } else if (key == "key") {
        candidate.deviceKey = value;
    } else if (key == "name") {
        candidate.deviceName = value;
        candidate.bleName = value;
    } else if (key == "ble_name") {
        candidate.bleName = value;
    } else if (key == "visit") {
        candidate.visitId = value;
    } else if (key == "interval") {
        long long parsed = 0;
        if (!parseInteger(value, parsed) || parsed < 0 || parsed > 4294967295LL) {
            error = "interval має бути числом";
            return false;
        }
        candidate.measureIntervalMs = static_cast<uint32_t>(parsed);
    } else if (key == "heartbeat") {
        long long parsed = 0;
        if (!parseInteger(value, parsed) || parsed < 0 || parsed > 4294967295LL) {
            error = "heartbeat має бути числом";
            return false;
        }
        candidate.heartbeatIntervalMs = static_cast<uint32_t>(parsed);
    } else if (key == "temp_min" || key == "temp_max" || key == "volt_min" ||
               key == "volt_max" || key == "temp_spread" || key == "volt_noise") {
        double parsed = 0.0;
        if (!parseDoubleValue(value, parsed)) {
            error = key + " має бути числом";
            return false;
        }
        if (key == "temp_min") candidate.tempMinC = parsed;
        if (key == "temp_max") candidate.tempMaxC = parsed;
        if (key == "volt_min") candidate.voltageMinV = parsed;
        if (key == "volt_max") candidate.voltageMaxV = parsed;
        if (key == "temp_spread") candidate.tempSpreadWarnC = parsed;
        if (key == "volt_noise") candidate.voltageNoiseWarnV = parsed;
    } else if (key == "rssi_warn") {
        long long parsed = 0;
        if (!parseInteger(value, parsed)) {
            error = "rssi_warn має бути цілим числом";
            return false;
        }
        candidate.rssiWarn = static_cast<int>(parsed);
    } else if (key == "samples") {
        long long parsed = 0;
        if (!parseInteger(value, parsed)) {
            error = "samples має бути цілим числом";
            return false;
        }
        candidate.sampleCount = static_cast<int>(parsed);
    } else {
        error = "невідомий параметр: " + key;
        return false;
    }
    if (!validateSettings(candidate, error)) {
        return false;
    }
    settings = candidate;
    return true;
}

std::string settingsSummary(const Settings& s) {
    std::string out;
    out += "wifi_ssid=" + s.wifiSsid + "\n";
    out += "server=" + s.serverUrl + "\n";
    out += "key=" + s.deviceKey + "\n";
    out += "name=" + s.deviceName + " (BLE: " + s.bleName + ")\n";
    out += "visit=" + (s.visitId.empty() ? "(не задано)" : s.visitId) + "\n";
    out += "interval=" + std::to_string(s.measureIntervalMs) + " ms\n";
    out += "heartbeat=" + std::to_string(s.heartbeatIntervalMs) + " ms\n";
    out += "temp=" + formatDouble(s.tempMinC, 2) + ".." + formatDouble(s.tempMaxC, 2) +
           " C (spread warn " + formatDouble(s.tempSpreadWarnC, 2) + " C)\n";
    out += "voltage=" + formatDouble(s.voltageMinV, 2) + ".." +
           formatDouble(s.voltageMaxV, 2) + " V (noise warn " +
           formatDouble(s.voltageNoiseWarnV, 2) + " V)\n";
    out += "rssi_warn=" + std::to_string(s.rssiWarn) + " dBm, samples=" +
           std::to_string(s.sampleCount);
    return out;
}

Check checkIdentity(const Settings& settings, bool timeValid, const std::string& isoNow) {
    Check check;
    check.name = "identity";
    check.critical = true;
    bool configured = !settings.deviceKey.empty() && !settings.deviceName.empty();
    if (configured && timeValid) {
        check.result = Verdict::PASS;
        check.details = "Пристрій " + settings.deviceName + ", час " + isoNow;
    } else {
        check.result = Verdict::FAIL;
        check.details = !configured ? "Не налаштовано deviceKey/deviceName"
                                    : "Час не синхронізовано (NTP): " + isoNow;
    }
    return check;
}

Check checkTemperature(const Stats& stats, const Settings& settings) {
    Check check;
    check.name = "temperature";
    check.critical = true;
    if (!stats.valid) {
        check.result = Verdict::FAIL;
        check.details = "Датчик температури повернув некоректні дані";
        return check;
    }
    check.hasMeasured = true;
    check.measuredValue = stats.average;
    check.hasThreshold = true;
    if (stats.average < settings.tempMinC) {
        check.thresholdValue = settings.tempMinC;
    } else {
        check.thresholdValue = settings.tempMaxC;
    }
    check.details = "avg=" + formatDouble(stats.average, 2) + " C, min=" +
                    formatDouble(stats.min, 2) + ", max=" + formatDouble(stats.max, 2) +
                    ", spread=" + formatDouble(stats.spread, 2) + " C (" +
                    formatDouble(settings.tempMinC, 2) + ".." +
                    formatDouble(settings.tempMaxC, 2) + ")";
    if (stats.average < settings.tempMinC || stats.average > settings.tempMaxC) {
        check.result = Verdict::FAIL;
    } else if (stats.spread > settings.tempSpreadWarnC) {
        check.result = Verdict::WARN;
        check.details += ", нестабільний розкид";
    } else {
        check.result = Verdict::PASS;
    }
    return check;
}

Check checkVoltage(const Stats& stats, const Settings& settings) {
    Check check;
    check.name = "voltage";
    check.critical = true;
    if (!stats.valid) {
        check.result = Verdict::FAIL;
        check.details = "Датчик напруги повернув некоректні дані";
        return check;
    }
    check.hasMeasured = true;
    check.measuredValue = stats.average;
    check.hasThreshold = true;
    check.thresholdValue = stats.average < settings.voltageMinV ? settings.voltageMinV
                                                                 : settings.voltageMaxV;
    check.details = "avg=" + formatDouble(stats.average, 2) + " V, min=" +
                    formatDouble(stats.min, 2) + ", max=" + formatDouble(stats.max, 2) +
                    ", noise=" + formatDouble(stats.spread, 2) + " V (" +
                    formatDouble(settings.voltageMinV, 2) + ".." +
                    formatDouble(settings.voltageMaxV, 2) + ")";
    if (stats.average < settings.voltageMinV || stats.average > settings.voltageMaxV) {
        check.result = Verdict::FAIL;
    } else if (stats.spread > settings.voltageNoiseWarnV) {
        check.result = Verdict::WARN;
        check.details += ", підвищений шум";
    } else {
        check.result = Verdict::PASS;
    }
    return check;
}

Check checkConnectivity(bool wifiConnected, int rssi, bool serverReachable, bool bleReady,
                        int rssiWarn) {
    Check check;
    check.name = "connectivity";
    check.critical = true;
    check.hasMeasured = true;
    check.measuredValue = rssi;
    check.hasThreshold = true;
    check.thresholdValue = rssiWarn;
    check.details = std::string("WiFi=") + (wifiConnected ? "connected" : "disconnected") +
                    ", RSSI=" + std::to_string(rssi) + " dBm, server=" +
                    (serverReachable ? "OK" : "unreachable") + ", BLE=" +
                    (bleReady ? "ready" : "n/a");
    if (!wifiConnected) {
        check.result = Verdict::FAIL;
    } else if (!serverReachable) {
        check.result = Verdict::FAIL;
    } else if (rssi < rssiWarn || !bleReady) {
        check.result = Verdict::WARN;
    } else {
        check.result = Verdict::PASS;
    }
    return check;
}

Check checkBuffer(bool storageOk, int used, int capacity) {
    Check check;
    check.name = "buffer";
    check.critical = true;
    check.hasMeasured = true;
    check.measuredValue = used;
    check.hasThreshold = true;
    check.thresholdValue = capacity;
    if (!storageOk) {
        check.result = Verdict::FAIL;
        check.details = "Помилка запису/читання локального буфера";
    } else if (used >= capacity) {
        check.result = Verdict::WARN;
        check.details = "Буфер переповнений: " + std::to_string(used) + "/" +
                        std::to_string(capacity);
    } else {
        check.result = Verdict::PASS;
        check.details = "Запис/читання NVS OK, зайнято " + std::to_string(used) + "/" +
                        std::to_string(capacity);
    }
    return check;
}

Check checkIndication(bool ok) {
    Check check;
    check.name = "indication";
    check.critical = false;
    check.result = ok ? Verdict::PASS : Verdict::WARN;
    check.details = ok ? "LED індикація працює" : "LED індикація недоступна";
    return check;
}

Verdict overallVerdict(const std::vector<Check>& checks) {
    bool anyWarn = false;
    for (const Check& check : checks) {
        if (check.result == Verdict::FAIL && check.critical) {
            return Verdict::FAIL;
        }
        if (check.result != Verdict::PASS) {
            anyWarn = true;
        }
    }
    return anyWarn ? Verdict::WARN : Verdict::PASS;
}

std::string jsonEscape(const std::string& value) {
    std::string out;
    out.reserve(value.size() + 8);
    for (char ch : value) {
        switch (ch) {
            case '"':
                out += "\\\"";
                break;
            case '\\':
                out += "\\\\";
                break;
            case '\n':
                out += "\\n";
                break;
            case '\r':
                out += "\\r";
                break;
            case '\t':
                out += "\\t";
                break;
            default:
                if (static_cast<unsigned char>(ch) >= 0x20) {
                    out += ch;
                }
                break;
        }
    }
    return out;
}

std::string buildTelemetryJson(const std::string& batchId, const std::string& sentAtIso,
                               const std::string& measuredAtIso, double temperatureC,
                               double voltageV, int rssi, bool online) {
    std::string out = "{\"batchId\":\"" + jsonEscape(batchId) + "\",\"deviceSentAt\":\"" +
                      jsonEscape(sentAtIso) + "\",\"measurements\":[{\"measuredAt\":\"" +
                      jsonEscape(measuredAtIso) + "\",\"temperatureC\":" +
                      formatDouble(temperatureC, 2) + ",\"voltageV\":" +
                      formatDouble(voltageV, 2) + ",\"rssi\":" + std::to_string(rssi) +
                      ",\"online\":" + (online ? "true" : "false") + "}]}";
    return out;
}

std::string buildSelfTestJson(const std::string& testId, const std::string& visitId,
                              const std::string& triggerSource, const std::string& startedAtIso,
                              const std::string& finishedAtIso,
                              const std::vector<Check>& checks) {
    std::string out = "{\"testId\":\"" + jsonEscape(testId) + "\",";
    if (!visitId.empty()) {
        out += "\"visitId\":\"" + jsonEscape(visitId) + "\",";
    }
    out += "\"triggerSource\":\"" + jsonEscape(triggerSource) + "\",\"startedAt\":\"" +
           jsonEscape(startedAtIso) + "\",\"finishedAt\":\"" + jsonEscape(finishedAtIso) +
           "\",\"checks\":[";
    for (size_t i = 0; i < checks.size(); ++i) {
        const Check& check = checks[i];
        if (i > 0) {
            out += ",";
        }
        out += "{\"name\":\"" + jsonEscape(check.name) + "\",\"result\":\"" +
               verdictToString(check.result) + "\",\"critical\":" +
               (check.critical ? "true" : "false");
        if (check.hasMeasured) {
            out += ",\"measuredValue\":" + formatDouble(check.measuredValue, 3);
        }
        if (check.hasThreshold) {
            out += ",\"thresholdValue\":" + formatDouble(check.thresholdValue, 3);
        }
        out += ",\"details\":\"" + jsonEscape(check.details) + "\"}";
    }
    out += "]}";
    return out;
}

size_t OfflineQueue::serializedBytes() const {
    size_t total = 0;
    for (const std::string& item : items_) {
        total += item.size() + 1;
    }
    return total;
}

bool OfflineQueue::push(const std::string& payload) {
    if (payload.empty() || payload.find('\n') != std::string::npos ||
        payload.find('\r') != std::string::npos) {
        return false;
    }
    if (items_.size() >= MAX_ITEMS) {
        return false;
    }
    if (serializedBytes() + payload.size() + 1 > MAX_TOTAL_BYTES) {
        return false;
    }
    items_.push_back(payload);
    return true;
}

bool OfflineQueue::peek(std::string& payload) const {
    if (items_.empty()) {
        return false;
    }
    payload = items_.front();
    return true;
}

bool OfflineQueue::pop(std::string& payload) {
    if (!peek(payload)) {
        return false;
    }
    items_.erase(items_.begin());
    return true;
}

bool OfflineQueue::removeFront() {
    if (items_.empty()) {
        return false;
    }
    items_.erase(items_.begin());
    return true;
}

std::string OfflineQueue::serialize() const {
    std::string out;
    for (size_t i = 0; i < items_.size(); ++i) {
        if (i > 0) {
            out += "\n";
        }
        out += items_[i];
    }
    return out;
}

bool OfflineQueue::load(const std::string& data) {
    items_.clear();
    size_t start = 0;
    while (start < data.size()) {
        size_t end = data.find('\n', start);
        if (end == std::string::npos) {
            end = data.size();
        }
        std::string line = trim(data.substr(start, end - start));
        if (!line.empty()) {
            if (!push(line)) {
                return false;
            }
        }
        if (end == data.size()) {
            break;
        }
        start = end + 1;
    }
    return true;
}

}  // namespace sensordesk
