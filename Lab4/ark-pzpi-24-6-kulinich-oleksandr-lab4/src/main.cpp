#include <Arduino.h>
#include <HTTPClient.h>
#include <Preferences.h>
#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <esp_system.h>
#include <time.h>

#include <memory>
#include <string>
#include <vector>

#include "ble_service.h"
#include "iot_core.h"
#include "led_indicator.h"

namespace {

constexpr int PIN_LED = 4;
constexpr int PIN_BUTTON = 5;
constexpr int PIN_NTC = 34;
constexpr int PIN_VOLTAGE = 35;
constexpr int ADC_MAX = 4095;
constexpr double NTC_BETA = 3950.0;
constexpr uint32_t QUEUE_FLUSH_INTERVAL_MS = 5000;
constexpr uint32_t WIFI_RETRY_INTERVAL_MS = 10000;

Preferences prefs;
sensordesk::Settings settings;
sensordesk::OfflineQueue queue;
LedIndicator led(PIN_LED);
BleService ble;

uint32_t lastMeasureMs = 0;
uint32_t lastHeartbeatMs = 0;
uint32_t lastFlushMs = 0;
uint32_t lastWifiRetryMs = 0;
uint32_t lastButtonMs = 0;
bool buttonWasDown = false;
bool ntpConfigured = false;
int lastRssi = -90;
String serialLine;

String toArduino(const std::string& value) {
    return String(value.c_str());
}

std::string toStd(const String& value) {
    return std::string(value.c_str());
}

uint32_t randomWord() {
    return esp_random();
}

bool timeValid() {
    return time(nullptr) >= 1700000000;
}

bool pingServer(String& detail) {
    if (WiFi.status() != WL_CONNECTED) {
        detail = "WiFi disconnected";
        return false;
    }
    String base = toArduino(settings.serverUrl);
    HTTPClient http;
    http.setTimeout(8000);
    std::unique_ptr<WiFiClient> plain;
    std::unique_ptr<WiFiClientSecure> secure;
    String url = base + "/health";
    bool began;
    if (url.startsWith("https://")) {
        secure.reset(new WiFiClientSecure());
        secure->setInsecure();
        began = http.begin(*secure, url);
    } else {
        plain.reset(new WiFiClient());
        began = http.begin(*plain, url);
    }
    if (!began) {
        detail = "HTTP begin failed";
        return false;
    }
    http.addHeader("Accept", "application/json");
    int code = http.GET();
    http.end();
    if (code == 200) {
        detail = "GET /health 200";
        return true;
    }
    if (code != 404) {
        detail = "GET /health " + String(code);
        return false;
    }
    String fallback = base + "/v3/api-docs";
    HTTPClient http2;
    http2.setTimeout(8000);
    bool began2 = false;
    if (fallback.startsWith("https://")) {
        secure.reset(new WiFiClientSecure());
        secure->setInsecure();
        began2 = http2.begin(*secure, fallback);
    } else {
        plain.reset(new WiFiClient());
        began2 = http2.begin(*plain, fallback);
    }
    if (!began2) {
        detail = "HTTP begin failed";
        return false;
    }
    int code2 = http2.GET();
    http2.end();
    detail = "GET /health " + String(code) + ", /v3/api-docs " + String(code2);
    return code2 == 200;
}

int postJson(const String& path, const String& payload, String& response) {
    if (WiFi.status() != WL_CONNECTED) {
        return -1;
    }
    String url = toArduino(settings.serverUrl) + path;
    HTTPClient http;
    http.setTimeout(8000);
    int code;
    if (url.startsWith("https://")) {
        WiFiClientSecure client;
        client.setInsecure();
        if (!http.begin(client, url)) {
            return -2;
        }
        http.addHeader("Content-Type", "application/json");
        http.addHeader("X-Device-Key", toArduino(settings.deviceKey));
        code = http.POST(payload);
        if (code > 0) {
            response = http.getString();
        }
        http.end();
    } else {
        WiFiClient client;
        if (!http.begin(client, url)) {
            return -2;
        }
        http.addHeader("Content-Type", "application/json");
        http.addHeader("X-Device-Key", toArduino(settings.deviceKey));
        code = http.POST(payload);
        if (code > 0) {
            response = http.getString();
        }
        http.end();
    }
    return code;
}

bool isSuccess(int code) {
    return code == 200 || code == 201;
}

void saveSettings() {
    String text = toArduino(sensordesk::serializeSettings(settings));
    prefs.putString("settings", text);
}

void saveQueue() {
    prefs.putString("queue", toArduino(queue.serialize()));
}

void loadPersistedData() {
    settings = sensordesk::defaultSettings();
    if (prefs.isKey("settings")) {
        std::string error;
        String text = prefs.getString("settings", "");
        if (!sensordesk::parseSettings(toStd(text), settings, error)) {
            Serial.println("[SETTINGS] Помилка читання NVS: " + toArduino(error));
            settings = sensordesk::defaultSettings();
        }
    }
    if (prefs.isKey("queue")) {
        String text = prefs.getString("queue", "");
        queue.load(toStd(text));
    }
}

void applyWifiBegin() {
    WiFi.mode(WIFI_STA);
    if (settings.wifiSsid == "Wokwi-GUEST") {
        WiFi.begin(settings.wifiSsid.c_str(), settings.wifiPassword.c_str(), 6);
    } else {
        WiFi.begin(settings.wifiSsid.c_str(), settings.wifiPassword.c_str());
    }
}

void connectWiFiAtBoot() {
    Serial.println("[WIFI] Підключення до " + toArduino(settings.wifiSsid) + "...");
    applyWifiBegin();
    uint32_t started = millis();
    while (WiFi.status() != WL_CONNECTED && millis() - started < 15000) {
        delay(250);
        Serial.print(".");
    }
    Serial.println();
    if (WiFi.status() == WL_CONNECTED) {
        lastRssi = WiFi.RSSI();
        Serial.println("[WIFI] Підключено, IP=" + WiFi.localIP().toString() +
                       ", RSSI=" + String(lastRssi));
        configTime(0, 0, "pool.ntp.org", "time.google.com", "time.cloudflare.com");
        ntpConfigured = true;
        Serial.println("[TIME] Синхронізація NTP...");
        uint32_t timeStart = millis();
        while (!timeValid() && millis() - timeStart < 12000) {
            delay(250);
            Serial.print(".");
        }
        Serial.println();
        if (timeValid()) {
            Serial.println("[TIME] " + toArduino(sensordesk::formatIso8601(time(nullptr))));
            led.setNormal();
        } else {
            Serial.println("[TIME] Час не синхронізовано (NTP недоступний)");
        }
    } else {
        Serial.println("[WIFI] Не вдалося підключитися, спробую пізніше");
        lastWifiRetryMs = millis();
    }
}

void maintainWiFi() {
    if (WiFi.status() == WL_CONNECTED) {
        lastRssi = WiFi.RSSI();
        if (!ntpConfigured) {
            configTime(0, 0, "pool.ntp.org", "time.google.com", "time.cloudflare.com");
            ntpConfigured = true;
            Serial.println("[TIME] Синхронізація NTP...");
        }
        return;
    }
    if (millis() - lastWifiRetryMs < WIFI_RETRY_INTERVAL_MS) {
        return;
    }
    lastWifiRetryMs = millis();
    Serial.println("[WIFI] Повторне підключення...");
    WiFi.disconnect();
    applyWifiBegin();
}

bool readMeasurements(sensordesk::Stats& tempStats, sensordesk::Stats& voltStats) {
    std::vector<double> temperatures;
    std::vector<double> voltages;
    temperatures.reserve(settings.sampleCount);
    voltages.reserve(settings.sampleCount);
    for (int i = 0; i < settings.sampleCount; ++i) {
        int rawTemp = analogRead(PIN_NTC);
        int rawVoltage = analogRead(PIN_VOLTAGE);
        temperatures.push_back(sensordesk::ntcAdcToCelsius(rawTemp, ADC_MAX, NTC_BETA));
        voltages.push_back(sensordesk::adcToVoltage(rawVoltage, ADC_MAX, settings.voltageMaxV));
        delay(5);
    }
    tempStats = sensordesk::computeStats(temperatures);
    voltStats = sensordesk::computeStats(voltages);
    return tempStats.valid && voltStats.valid;
}

void enqueueTelemetry(const String& payload) {
    if (!queue.push(toStd("T|" + payload))) {
        Serial.println("[BUFFER] Черга переповнена, пакет не збережено");
    } else {
        saveQueue();
        Serial.println("[BUFFER] Пакет збережено, у черзі: " + String(queue.size()));
    }
}

void enqueueSelfTest(const String& payload) {
    if (!queue.push(toStd("S|" + payload))) {
        Serial.println("[BUFFER] Черга переповнена, самотест не збережено");
    } else {
        saveQueue();
        Serial.println("[BUFFER] Самотест збережено, у черзі: " + String(queue.size()));
    }
}

void flushQueue() {
    if (WiFi.status() != WL_CONNECTED || queue.empty()) {
        return;
    }
    while (!queue.empty()) {
        std::string item;
        if (!queue.peek(item)) {
            break;
        }
        if (item.size() < 2 || item[1] != '|') {
            queue.removeFront();
            saveQueue();
            continue;
        }
        char kind = item[0];
        String payload = toArduino(item.substr(2));
        String response;
        String path = kind == 'S' ? "/api/v1/self-tests" : "/api/v1/telemetry/batches";
        int code = postJson(path, payload, response);
        if (isSuccess(code)) {
            Serial.println("[BUFFER] Відправлено з черги (" + String(kind) + "): HTTP " +
                           String(code) + " " + response);
            queue.removeFront();
            saveQueue();
            led.pulseActivity();
        } else {
            Serial.println("[BUFFER] Не вдалося відправити з черги: HTTP " + String(code));
            break;
        }
    }
}

void publishMeasurement(bool manual) {
    if (!timeValid()) {
        Serial.println("[MEASURE] Час ще не синхронізовано, вимірювання відкладено");
        return;
    }
    sensordesk::Stats tempStats;
    sensordesk::Stats voltStats;
    if (!readMeasurements(tempStats, voltStats)) {
        Serial.println("[MEASURE] Помилка датчиків");
        led.setError();
        return;
    }
    double temperature = tempStats.average;
    double voltage = voltStats.average;
    int rssi = WiFi.status() == WL_CONNECTED ? WiFi.RSSI() : lastRssi;
    if (rssi > 0 || rssi < -120) {
        rssi = lastRssi;
    }
    time_t now = time(nullptr);
    std::string iso = sensordesk::formatIso8601(now);
    std::string batchId = sensordesk::makeUuidV4(randomWord);
    std::string payload = sensordesk::buildTelemetryJson(
        batchId, iso, iso, temperature, voltage, rssi, true);
    Serial.println("[MEASURE] temp=" + String(temperature, 2) + " C, voltage=" +
                   String(voltage, 2) + " V, rssi=" + String(rssi) + " dBm");
    Serial.println("[TELEMETRY] " + toArduino(payload));
    bool tempOk = temperature >= settings.tempMinC && temperature <= settings.tempMaxC;
    bool voltOk = voltage >= settings.voltageMinV && voltage <= settings.voltageMaxV;
    bool rangeOk = tempOk && voltOk;
    if (!rangeOk) {
        Serial.println("[WARN] Вимірювання поза межами: temp_ok=" + String(tempOk) +
                       ", voltage_ok=" + String(voltOk));
    }
    String response;
    int code = postJson("/api/v1/telemetry/batches", toArduino(payload), response);
    if (isSuccess(code)) {
        Serial.println("[TELEMETRY] HTTP " + String(code) + " " + response);
        led.pulseActivity();
    } else {
        Serial.println("[TELEMETRY] Помилка HTTP " + String(code) + ", пакет у буфер");
        enqueueTelemetry(toArduino(payload));
    }
    if (rangeOk) {
        if (WiFi.status() == WL_CONNECTED) {
            led.setNormal();
        }
    } else {
        led.setWarning();
    }
    uint32_t nowMs = millis();
    lastMeasureMs = nowMs;
    lastHeartbeatMs = nowMs;
    if (manual) {
        Serial.println("[MEASURE] Ручний вимір завершено");
    }
}

void runSelfTest(const String& triggerRaw) {
    String trigger = triggerRaw;
    trigger.toUpperCase();
    if (trigger != "BUTTON" && trigger != "BLE" && trigger != "SERVER") {
        trigger = "BLE";
    }
    Serial.println("[SELFTEST] Старт, trigger=" + trigger);
    time_t startedEpoch = timeValid() ? time(nullptr) : 0;
    bool hadTime = timeValid();
    std::string startedIso = sensordesk::formatIso8601(startedEpoch);

    sensordesk::Stats tempStats;
    sensordesk::Stats voltStats;
    readMeasurements(tempStats, voltStats);

    String healthDetail;
    bool wifiConnected = WiFi.status() == WL_CONNECTED;
    int rssi = wifiConnected ? WiFi.RSSI() : lastRssi;
    bool serverReachable = wifiConnected && pingServer(healthDetail);

    prefs.putString("buf_test", "selftest");
    bool storageOk = prefs.getString("buf_test", "") == "selftest";
    prefs.remove("buf_test");
    int bufferUsed = static_cast<int>(queue.size());

    bool ledOk = led.selfTest();

    std::vector<sensordesk::Check> checks;
    checks.push_back(sensordesk::checkIdentity(settings, hadTime, startedIso));
    checks.push_back(sensordesk::checkTemperature(tempStats, settings));
    checks.push_back(sensordesk::checkVoltage(voltStats, settings));
    sensordesk::Check connectivity = sensordesk::checkConnectivity(
        wifiConnected, rssi, serverReachable, ble.ready(), settings.rssiWarn);
    connectivity.details += ", " + toStd(healthDetail);
    checks.push_back(connectivity);
    checks.push_back(sensordesk::checkBuffer(storageOk, bufferUsed,
                                             static_cast<int>(sensordesk::OfflineQueue::MAX_ITEMS)));
    checks.push_back(sensordesk::checkIndication(ledOk));

    sensordesk::Verdict verdict = sensordesk::overallVerdict(checks);
    for (const sensordesk::Check& check : checks) {
        Serial.println("[CHECK] " + toArduino(check.name) + " = " +
                       sensordesk::verdictToString(check.result) +
                       (check.critical ? " (critical)" : "") + " | " +
                       toArduino(check.details));
    }
    Serial.println("[SELFTEST] Вердикт: " +
                   String(sensordesk::verdictToString(verdict)));

    time_t finishedEpoch = timeValid() ? time(nullptr) : startedEpoch;
    if (finishedEpoch < startedEpoch) {
        finishedEpoch = startedEpoch;
    }
    std::string finishedIso = sensordesk::formatIso8601(finishedEpoch);
    std::string testId = sensordesk::makeUuidV4(randomWord);
    std::string payload = sensordesk::buildSelfTestJson(
        testId, settings.visitId, toStd(trigger), startedIso, finishedIso, checks);
    Serial.println("[SELFTEST] " + toArduino(payload));

    led.showVerdict(verdict);
    String response;
    int code = postJson("/api/v1/self-tests", toArduino(payload), response);
    if (isSuccess(code)) {
        Serial.println("[SELFTEST] HTTP " + String(code) + " " + response);
    } else {
        Serial.println("[SELFTEST] Помилка HTTP " + String(code) + ", результат у буфер");
        enqueueSelfTest(toArduino(payload));
    }
}

void printHelp() {
    Serial.println("Команди (Serial-міст BLE / USB):");
    Serial.println("  help                  - список команд");
    Serial.println("  status                - стан пристрою");
    Serial.println("  settings              - поточні налаштування");
    Serial.println("  set <key> <value>     - змінити налаштування");
    Serial.println("  visit <uuid>          - прив'язати самотест до візиту (з телефона по BLE)");
    Serial.println("  selftest [BUTTON|BLE|SERVER] - запустити самотест");
    Serial.println("  measure               - виконати вимірювання і відправити телеметрію");
    Serial.println("  queue                 - показати локальний буфер");
    Serial.println("  flush                 - відправити буфер");
    Serial.println("  clear-queue           - очистити буфер");
    Serial.println("  reset                 - скинути налаштування до заводських");
    Serial.println("Ключі: wifi_ssid, wifi_pass, server, key, name, interval, heartbeat,");
    Serial.println("       temp_min, temp_max, volt_min, volt_max, temp_spread, volt_noise,");
    Serial.println("       rssi_warn, samples, visit");
}

void printStatus() {
    Serial.println("=== Стан SensorDesk IoT ===");
    Serial.println("WiFi: " + String(WiFi.status() == WL_CONNECTED ? "connected" : "disconnected") +
                   " SSID=" + toArduino(settings.wifiSsid) +
                   " RSSI=" + String(lastRssi) + " dBm");
    if (WiFi.status() == WL_CONNECTED) {
        Serial.println("IP: " + WiFi.localIP().toString());
    }
    Serial.println("Server: " + toArduino(settings.serverUrl));
    Serial.println("Device: " + toArduino(settings.deviceName) +
                   " key=" + toArduino(settings.deviceKey));
    Serial.println("BLE: " + String(ble.ready() ? "ready" : "not ready") +
                   " name=" + toArduino(settings.bleName));
    Serial.println("Visit: " + (settings.visitId.empty() ? String("(не задано)")
                                                         : toArduino(settings.visitId)));
    Serial.println("Time: " + (timeValid() ? toArduino(sensordesk::formatIso8601(time(nullptr)))
                                           : String("not synced")));
    Serial.println("Queue: " + String(queue.size()) + "/" +
                   String(sensordesk::OfflineQueue::MAX_ITEMS));
    Serial.println("Uptime: " + String(millis() / 1000) + " s");
}

void reply(const String& text, bool fromBle) {
    Serial.println(text);
    if (fromBle) {
        ble.notifyStatus(toStd(text));
    }
}

void handleCommand(const String& rawLine, bool fromBle) {
    String line = rawLine;
    line.trim();
    if (line.isEmpty()) {
        return;
    }
    int space = line.indexOf(' ');
    String command = space < 0 ? line : line.substring(0, space);
    String rest = space < 0 ? String() : line.substring(space + 1);
    rest.trim();
    command.toLowerCase();

    if (command == "help") {
        printHelp();
    } else if (command == "status") {
        printStatus();
    } else if (command == "settings") {
        if (rest == "reset") {
            settings = sensordesk::defaultSettings();
            saveSettings();
            reply("OK: налаштування скинуто", fromBle);
        } else {
            reply(toArduino(sensordesk::settingsSummary(settings)), fromBle);
        }
    } else if (command == "set") {
        int nextSpace = rest.indexOf(' ');
        if (nextSpace < 0) {
            reply("ERR: формат set <key> <value>", fromBle);
            return;
        }
        String key = rest.substring(0, nextSpace);
        String value = rest.substring(nextSpace + 1);
        key.toLowerCase();
        value.trim();
        std::string error;
        sensordesk::Settings candidate = settings;
        if (sensordesk::applySetting(candidate, toStd(key), toStd(value), error)) {
            bool networkChanged = (key == "wifi_ssid" || key == "wifi_pass");
            settings = candidate;
            saveSettings();
            reply("OK: " + key + "=" + value, fromBle);
            if (networkChanged) {
                WiFi.disconnect();
                lastWifiRetryMs = 0;
            }
        } else {
            reply("ERR: " + toArduino(error), fromBle);
        }
    } else if (command == "visit") {
        std::string error;
        sensordesk::Settings candidate = settings;
        if (sensordesk::applySetting(candidate, "visit", toStd(rest), error)) {
            settings = candidate;
            saveSettings();
            reply("OK: visit=" + rest, fromBle);
        } else {
            reply("ERR: " + toArduino(error), fromBle);
        }
    } else if (command == "selftest") {
        String trigger = rest.isEmpty() ? String("BLE") : rest;
        runSelfTest(trigger);
        reply("SELFTEST виконано (" + trigger + ")", fromBle);
    } else if (command == "measure") {
        publishMeasurement(true);
        reply("MEASURE виконано", fromBle);
    } else if (command == "queue") {
        String out = "Queue: " + String(queue.size()) + "/" +
                     String(sensordesk::OfflineQueue::MAX_ITEMS);
        std::string data = queue.serialize();
        if (!data.empty()) {
            out += "\n" + toArduino(data);
        }
        reply(out, fromBle);
    } else if (command == "flush") {
        flushQueue();
        reply("FLUSH: у черзі залишилось " + String(queue.size()), fromBle);
    } else if (command == "clear-queue") {
        queue.clear();
        saveQueue();
        reply("OK: буфер очищено", fromBle);
    } else if (command == "reset") {
        settings = sensordesk::defaultSettings();
        saveSettings();
        queue.clear();
        saveQueue();
        reply("OK: заводські налаштування, буфер очищено", fromBle);
    } else if (command == "time") {
        reply(timeValid() ? toArduino(sensordesk::formatIso8601(time(nullptr)))
                          : String("not synced"),
              fromBle);
    } else if (command == "health") {
        String detail;
        bool ok = pingServer(detail);
        reply(String(ok ? "OK: " : "FAIL: ") + detail, fromBle);
    } else {
        reply("ERR: невідома команда, введи help", fromBle);
    }
}

void handleSerialInput() {
    while (Serial.available() > 0) {
        char ch = static_cast<char>(Serial.read());
        if (ch == '\n' || ch == '\r') {
            if (!serialLine.isEmpty()) {
                String line = serialLine;
                serialLine = "";
                handleCommand(line, true);
            }
        } else {
            serialLine += ch;
            if (serialLine.length() > 350) {
                serialLine = "";
                Serial.println("ERR: занадто довгий рядок");
            }
        }
    }
}

void handleButton() {
    bool down = digitalRead(PIN_BUTTON) == LOW;
    uint32_t now = millis();
    if (down && !buttonWasDown && now - lastButtonMs > 500) {
        lastButtonMs = now;
        runSelfTest("BUTTON");
    }
    buttonWasDown = down;
}

}  // namespace

void setup() {
    Serial.begin(115200);
    delay(300);
    Serial.println();
    Serial.println("=== SensorDesk IoT client (ESP32 / Wokwi) ===");

    prefs.begin("sensordesk", false);
    loadPersistedData();
    led.begin();
    pinMode(PIN_BUTTON, INPUT_PULLUP);
    analogReadResolution(12);

    connectWiFiAtBoot();
    ble.begin(settings.bleName, [](const std::string& command) {
        handleCommand(toArduino(command), true);
    });
    printHelp();
    printStatus();

    lastMeasureMs = millis() - settings.measureIntervalMs;
    lastHeartbeatMs = millis();
    lastFlushMs = millis();
}

void loop() {
    led.update();
    maintainWiFi();
    handleSerialInput();
    handleButton();

    if (WiFi.status() == WL_CONNECTED && !queue.empty() &&
        millis() - lastFlushMs >= QUEUE_FLUSH_INTERVAL_MS) {
        lastFlushMs = millis();
        flushQueue();
    }

    if (timeValid()) {
        uint32_t now = millis();
        bool measureDue = now - lastMeasureMs >= settings.measureIntervalMs;
        bool heartbeatDue = now - lastHeartbeatMs >= settings.heartbeatIntervalMs;
        if (measureDue || heartbeatDue) {
            publishMeasurement(false);
        }
    }
    delay(10);
}
