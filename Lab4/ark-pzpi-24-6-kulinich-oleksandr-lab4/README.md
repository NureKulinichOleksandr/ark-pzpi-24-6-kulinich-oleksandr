# SensorDesk IoT client (ESP32 / Wokwi) — лабораторна робота №4

IoT-клієнт сенсорного поста SensorDesk: періодичні вимірювання температури й напруги,
heartbeat, самотест (кнопка / BLE / сервер), локальний буфер невідправлених пакетів,
BLE-сервіс для телефона та світлодіодна індикація.

## Структура

- `lib/iot_core/` — портативна бізнес-логіка (датчики, статистика, самотест, налаштування, JSON, буфер)
- `src/main.cpp` — ESP32-застосунок (WiFi, NTP, HTTP, кнопка, Serial-команди)
- `src/led_indicator.*` — неблокуюча LED-індикація
- `src/ble_service.*` — BLE-сервіс (у Wokwi — Serial-міст, бо Bluetooth у симуляторі не підтримується)
- `diagram.json`, `wokwi.toml` — схема та конфігурація Wokwi
- `tests/core_tests.cpp` — host-тести бізнес-логіки (82 перевірки)

## Збірка і запуск у Wokwi

```bash
# 1. Зібрати прошивку (PlatformIO)
pio run -e esp32dev

# 2. Відкрити папку у VS Code з розширенням Wokwi та натиснути F1 → Wokwi: Start Simulator
#    або використати wokwi-cli
```

Схема Wokwi: ESP32 DevKit V1, NTC-термодатчик (D34, 25 °C), потенціометр напруги (D35, 12.1 В),
зелений LED (D4), кнопка SELFTEST (D5, INPUT_PULLUP).

## Підключення до сервера SensorDesk

Wokwi Public Gateway не має доступу до localhost. Варіанти:

1. **Tunnel (безкоштовно):** підняти сервер SensorDesk (`docker compose up -d`, `./gradlew bootRun`),
   відкрити публічний тунель, наприклад `cloudflared tunnel --url http://localhost:8080`,
   і в серійній консолі Wokwi виконати:
   `set server https://<your-tunnel>.trycloudflare.com`
2. **Private Wokwi IoT Gateway (платний):** тоді `set server http://host.wokwi.internal:8080`.

За замовчуванням у налаштуваннях: `server=http://host.wokwi.internal:8080`, `key=sensordesk-demo-key-001`
(пост SD-001). Для іншого поста змінити `key`.

## Команди Serial-консолі (міст BLE)

```
help
status
settings
set server https://<tunnel>.trycloudflare.com
set key sensordesk-demo-key-001
set interval 15000
set heartbeat 60000
set temp_min 5
set temp_max 40
set volt_min 11.5
set volt_max 15
set samples 5
visit <uuid візиту>          # прив'язка самотесту до візиту (як команда з телефона по BLE)
selftest [BUTTON|BLE|SERVER]
measure
queue
flush
clear-queue
reset
```

Кнопка SELFTEST на схемі запускає самотест з `triggerSource=BUTTON`.
При обриві зв'язку телеметрія та самотести зберігаються у NVS-буфері й автоматично
відправляються після відновлення зв'язку (кожні 5 с).

## Тести бізнес-логіки (host)

```bash
g++ -std=gnu++17 -Wall -Wextra -Ilib/iot_core tests/core_tests.cpp lib/iot_core/iot_core.cpp -o /tmp/iot_core_tests
/tmp/iot_core_tests
```
