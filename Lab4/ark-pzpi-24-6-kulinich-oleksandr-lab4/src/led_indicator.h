#pragma once

#include <Arduino.h>
#include "iot_core.h"

/** Світлодіодна індикація стану IoT-клієнта без блокуючих затримок */
class LedIndicator {
public:
    explicit LedIndicator(int pin) : pin_(pin) {}

    void begin();
    void update();

    void setNormal();
    void setWarning();
    void setError();
    void pulseActivity();
    void showVerdict(sensordesk::Verdict verdict);
    bool selfTest();

private:
    enum class Base { NORMAL, WARNING, ERROR };
    enum class Temp { NONE, ACTIVITY, PASS, WARN, FAIL };

    int pin_;
    Base base_ = Base::NORMAL;
    Temp temp_ = Temp::NONE;
    uint32_t tempStartedMs_ = 0;
    uint32_t tempDurationMs_ = 0;

    void apply(bool on);
    bool pattern(uint32_t now, uint32_t startedMs, uint32_t period, const uint32_t* windows,
                 size_t windowCount) const;
};
