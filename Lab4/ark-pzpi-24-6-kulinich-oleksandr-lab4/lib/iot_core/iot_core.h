#pragma once

#include <cstddef>
#include <cstdint>
#include <ctime>
#include <string>
#include <vector>

/**
 * Портативна бізнес-логіка IoT-клієнта SensorDesk:
 * перетворення даних датчиків, статистика, самотест, налаштування,
 * формування JSON-пакетів і локальний буфер невідправлених даних.
 */
namespace sensordesk {

enum class Verdict { PASS, WARN, FAIL };

const char* verdictToString(Verdict verdict);

struct Stats {
    double average = 0.0;
    double min = 0.0;
    double max = 0.0;
    double spread = 0.0;
    int count = 0;
    bool valid = false;
};

Stats computeStats(const std::vector<double>& values);

/** Перетворює код АЦП NTC-термістора (10 кОм + 10 кОм, beta=3950) у °C */
double ntcAdcToCelsius(int adcValue, int maxAdc = 4095, double beta = 3950.0);

/** Перетворює код АЦП датчика напруги (0..maxAdc -> 0..maxVoltage) у вольти */
double adcToVoltage(int adcValue, int maxAdc = 4095, double maxVoltage = 15.0);

std::string formatIso8601(time_t epoch);
std::string makeUuidV4(uint32_t (*rng)());
bool isUuidFormat(const std::string& value);

struct Settings {
    std::string wifiSsid = "Wokwi-GUEST";
    std::string wifiPassword;
    std::string serverUrl = "https://fkilc-213-109-140-11.run.pinggy-free.link";
    std::string deviceKey = "sensordesk-demo-key-001";
    std::string deviceName = "SensorDesk-Post-01";
    std::string bleName = "SensorDesk-Post-01";
    std::string visitId;
    uint32_t measureIntervalMs = 15000;
    uint32_t heartbeatIntervalMs = 60000;
    double tempMinC = 5.0;
    double tempMaxC = 40.0;
    double voltageMinV = 11.5;
    double voltageMaxV = 15.0;
    double tempSpreadWarnC = 2.0;
    double voltageNoiseWarnV = 0.25;
    int rssiWarn = -80;
    int sampleCount = 5;
};

Settings defaultSettings();
bool validateSettings(const Settings& settings, std::string& error);
std::string serializeSettings(const Settings& settings);
bool parseSettings(const std::string& text, Settings& settings, std::string& error);
bool applySetting(Settings& settings, const std::string& key, const std::string& value, std::string& error);
std::string settingsSummary(const Settings& settings);

struct Check {
    std::string name;
    Verdict result = Verdict::PASS;
    bool critical = true;
    double measuredValue = 0.0;
    double thresholdValue = 0.0;
    bool hasMeasured = false;
    bool hasThreshold = false;
    std::string details;
};

Check checkIdentity(const Settings& settings, bool timeValid, const std::string& isoNow);
Check checkTemperature(const Stats& stats, const Settings& settings);
Check checkVoltage(const Stats& stats, const Settings& settings);
Check checkConnectivity(bool wifiConnected, int rssi, bool serverReachable, bool bleReady,
                        int rssiWarn);
Check checkBuffer(bool storageOk, int used, int capacity);
Check checkIndication(bool ok);
Verdict overallVerdict(const std::vector<Check>& checks);

std::string jsonEscape(const std::string& value);
std::string buildTelemetryJson(const std::string& batchId, const std::string& sentAtIso,
                               const std::string& measuredAtIso, double temperatureC,
                               double voltageV, int rssi, bool online);
std::string buildSelfTestJson(const std::string& testId, const std::string& visitId,
                              const std::string& triggerSource, const std::string& startedAtIso,
                              const std::string& finishedAtIso,
                              const std::vector<Check>& checks);

/** Черга невідправлених пакетів (JSON-рядків) для повторної відправки */
class OfflineQueue {
public:
    static constexpr size_t MAX_ITEMS = 6;
    static constexpr size_t MAX_TOTAL_BYTES = 3500;

    bool push(const std::string& payload);
    bool peek(std::string& payload) const;
    bool pop(std::string& payload);
    bool removeFront();
    size_t size() const { return items_.size(); }
    bool empty() const { return items_.empty(); }
    void clear() { items_.clear(); }
    std::string serialize() const;
    bool load(const std::string& data);

private:
    std::vector<std::string> items_;

    size_t serializedBytes() const;
};

}  // namespace sensordesk
