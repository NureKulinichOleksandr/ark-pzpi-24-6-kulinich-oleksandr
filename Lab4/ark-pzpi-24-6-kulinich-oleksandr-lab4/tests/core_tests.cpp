#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <string>
#include <vector>

#include "iot_core.h"

using namespace sensordesk;

static int failures = 0;
static int checks = 0;

#define CHECK(cond)                                                              \
    do {                                                                         \
        ++checks;                                                                \
        if (!(cond)) {                                                           \
            std::printf("FAIL %s:%d: %s\n", __FILE__, __LINE__, #cond);          \
            ++failures;                                                          \
        }                                                                        \
    } while (0)

static void checkNear(double actual, double expected, double eps, const char* label) {
    ++checks;
    if (!(std::fabs(actual - expected) <= eps)) {
        std::printf("FAIL %s: actual=%.4f expected=%.4f eps=%.4f\n", label, actual, expected, eps);
        ++failures;
    }
}

static uint32_t testRng() {
    static uint32_t state = 0x12345678u;
    state ^= state << 13;
    state ^= state >> 17;
    state ^= state << 5;
    return state;
}

int main() {
    // --- Датчики ---
    checkNear(ntcAdcToCelsius(2048, 4095, 3950.0), 25.0, 0.6, "NTC 25C at mid ADC");
    checkNear(adcToVoltage(3300, 4095, 15.0), 12.0879, 0.01, "voltage ADC->V");
    CHECK(std::isnan(ntcAdcToCelsius(0, 4095, 3950.0)));
    CHECK(std::isnan(ntcAdcToCelsius(4095, 4095, 3950.0)));

    // --- Статистика ---
    Stats st = computeStats({20.0, 21.0, 22.0});
    CHECK(st.valid && st.count == 3);
    checkNear(st.average, 21.0, 1e-9, "avg");
    checkNear(st.min, 20.0, 1e-9, "min");
    checkNear(st.max, 22.0, 1e-9, "max");
    checkNear(st.spread, 2.0, 1e-9, "spread");
    CHECK(!computeStats({}).valid);
    CHECK(!computeStats({1.0, NAN}).valid);

    // --- Налаштування ---
    Settings s = defaultSettings();
    std::string err;
    CHECK(validateSettings(s, err));
    CHECK(s.tempMaxC == 40.0 && s.voltageMinV == 11.5 && s.sampleCount == 5);

    CHECK(applySetting(s, "server", "https://example.trycloudflare.com/", err));
    CHECK(s.serverUrl == "https://example.trycloudflare.com");
    CHECK(applySetting(s, "key", "key-test", err));
    CHECK(applySetting(s, "interval", "5000", err));
    CHECK(s.measureIntervalMs == 5000);
    CHECK(applySetting(s, "temp_max", "45.5", err));
    checkNear(s.tempMaxC, 45.5, 1e-9, "temp_max");
    CHECK(!applySetting(s, "temp_min", "50", err));
    CHECK(s.tempMinC == 5.0);
    CHECK(!applySetting(s, "interval", "100", err));
    CHECK(!applySetting(s, "unknown", "1", err));
    CHECK(applySetting(s, "visit", "99999999-9999-9999-9999-999999999991", err));
    CHECK(s.visitId == "99999999-9999-9999-9999-999999999991");
    CHECK(!applySetting(s, "visit", "not-a-uuid", err));

    std::string saved = serializeSettings(s);
    Settings restored;
    CHECK(parseSettings(saved, restored, err));
    CHECK(restored.serverUrl == s.serverUrl);
    CHECK(restored.deviceKey == s.deviceKey);
    CHECK(restored.visitId == s.visitId);
    CHECK(restored.measureIntervalMs == s.measureIntervalMs);
    checkNear(restored.tempMaxC, 45.5, 1e-9, "roundtrip temp_max");

    // --- Перевірки самотесту ---
    Check idOk = checkIdentity(s, true, "2026-12-28T12:00:00Z");
    CHECK(idOk.result == Verdict::PASS && idOk.critical);
    Check idNoTime = checkIdentity(s, false, "1970-01-01T00:00:00Z");
    CHECK(idNoTime.result == Verdict::FAIL);

    Stats goodTemp = computeStats({24.0, 24.5, 25.0});
    Stats goodVolt = computeStats({12.0, 12.1, 12.2});
    Check tPass = checkTemperature(goodTemp, defaultSettings());
    CHECK(tPass.result == Verdict::PASS && tPass.hasMeasured);
    Stats warnTemp = computeStats({20.0, 23.5, 25.0});
    CHECK(checkTemperature(warnTemp, defaultSettings()).result == Verdict::WARN);
    Stats badTemp = computeStats({41.0, 42.0, 43.0});
    Check tFail = checkTemperature(badTemp, defaultSettings());
    CHECK(tFail.result == Verdict::FAIL);
    Check vPass = checkVoltage(goodVolt, defaultSettings());
    CHECK(vPass.result == Verdict::PASS);
    Stats warnVolt = computeStats({12.0, 12.4, 11.9});
    CHECK(checkVoltage(warnVolt, defaultSettings()).result == Verdict::WARN);
    Stats badVolt = computeStats({11.0, 11.1, 11.2});
    CHECK(checkVoltage(badVolt, defaultSettings()).result == Verdict::FAIL);

    Check cPass = checkConnectivity(true, -55, true, true, -80);
    CHECK(cPass.result == Verdict::PASS);
    CHECK(checkConnectivity(true, -90, true, true, -80).result == Verdict::WARN);
    CHECK(checkConnectivity(false, -55, true, true, -80).result == Verdict::FAIL);
    CHECK(checkConnectivity(true, -55, false, true, -80).result == Verdict::FAIL);

    CHECK(checkBuffer(true, 0, 6).result == Verdict::PASS);
    CHECK(checkBuffer(true, 6, 6).result == Verdict::WARN);
    CHECK(checkBuffer(false, 0, 6).result == Verdict::FAIL);
    CHECK(checkIndication(true).result == Verdict::PASS);
    CHECK(checkIndication(false).result == Verdict::WARN);

    std::vector<Check> allPass = {tPass, vPass, cPass};
    CHECK(overallVerdict(allPass) == Verdict::PASS);
    std::vector<Check> withWarn = {tPass, checkConnectivity(true, -90, true, true, -80)};
    CHECK(overallVerdict(withWarn) == Verdict::WARN);
    std::vector<Check> criticalFail = {tPass, tFail};
    CHECK(overallVerdict(criticalFail) == Verdict::FAIL);
    Check nonCriticalFail = checkIndication(false);
    CHECK(overallVerdict({tPass, nonCriticalFail}) == Verdict::WARN);

    // --- JSON і формат ---
    std::string uuid = makeUuidV4(testRng);
    CHECK(isUuidFormat(uuid));
    CHECK(!isUuidFormat("1234"));
    std::string iso = formatIso8601(0);
    CHECK(iso == "1970-01-01T00:00:00Z");

    std::string tel = buildTelemetryJson("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb01",
                                         "2026-12-28T12:00:00Z", "2026-12-28T12:00:00Z",
                                         25.456, 12.1, -55, true);
    CHECK(tel.find("\"batchId\":\"bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbb01\"") != std::string::npos);
    CHECK(tel.find("\"temperatureC\":25.46") != std::string::npos);
    CHECK(tel.find("\"voltageV\":12.10") != std::string::npos);
    CHECK(tel.find("\"rssi\":-55") != std::string::npos);
    CHECK(tel.find("\"online\":true") != std::string::npos);
    CHECK(tel.find('\n') == std::string::npos);

    std::vector<Check> checksVec = {tPass, vPass, cPass};
    std::string stJson = buildSelfTestJson("test-1", "", "BUTTON", "2026-12-28T12:00:00Z",
                                           "2026-12-28T12:00:01Z", checksVec);
    CHECK(stJson.find("\"visitId\"") == std::string::npos);
    CHECK(stJson.find("\"triggerSource\":\"BUTTON\"") != std::string::npos);
    CHECK(stJson.find("\"name\":\"temperature\"") != std::string::npos);
    CHECK(stJson.find("\"result\":\"PASS\"") != std::string::npos);
    std::string stJsonVisit = buildSelfTestJson("test-2", "99999999-9999-9999-9999-999999999991",
                                                "BLE", "2026-12-28T12:00:00Z",
                                                "2026-12-28T12:00:01Z", checksVec);
    CHECK(stJsonVisit.find("\"visitId\":\"99999999-9999-9999-9999-999999999991\"") != std::string::npos);
    CHECK(jsonEscape("a\"b\\c\n") == "a\\\"b\\\\c\\n");

    // --- Локальний буфер ---
    OfflineQueue q;
    CHECK(q.empty());
    CHECK(q.push("T|{\"a\":1}"));
    CHECK(q.push("S|{\"b\":2}"));
    CHECK(q.size() == 2);
    std::string payload;
    CHECK(q.peek(payload) && payload == "T|{\"a\":1}");
    CHECK(q.pop(payload) && payload == "T|{\"a\":1}");
    CHECK(q.size() == 1);
    std::string serialized = q.serialize();
    OfflineQueue q2;
    CHECK(q2.load(serialized));
    CHECK(q2.size() == 1);
    CHECK(q2.peek(payload) && payload == "S|{\"b\":2}");
    CHECK(!q.push("bad\nline"));
    for (int i = 0; i < 10; ++i) {
        q2.push("T|{\"x\":" + std::to_string(i) + "}");
    }
    CHECK(q2.size() <= OfflineQueue::MAX_ITEMS);
    CHECK(q2.serialize().size() <= OfflineQueue::MAX_TOTAL_BYTES);

    std::printf("%d checks, %d failures\n", checks, failures);
    return failures == 0 ? 0 : 1;
}
