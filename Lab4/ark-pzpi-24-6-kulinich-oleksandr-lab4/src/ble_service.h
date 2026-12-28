#pragma once

#include <Arduino.h>
#include <functional>
#include <string>

#ifndef ENABLE_BLE
#define ENABLE_BLE 0
#endif

/**
 * BLE-сервіс для телефона: стан, запуск самотесту, налаштування.
 * У Wokwi (ENABLE_BLE=0) радіо не симулюється, тому ту саму командну
 * протоколу приймає Serial-міст (він імітує BLE RX/TX).
 */
class BleService {
public:
    using CommandHandler = std::function<void(const std::string&)>;

    bool begin(const std::string& name, CommandHandler handler);
    void notifyStatus(const std::string& text);
    bool ready() const { return ready_; }

private:
    bool ready_ = false;
};
