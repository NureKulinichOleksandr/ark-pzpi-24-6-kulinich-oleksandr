#include "led_indicator.h"

void LedIndicator::begin() {
    pinMode(pin_, OUTPUT);
    digitalWrite(pin_, LOW);
}

void LedIndicator::apply(bool on) {
    digitalWrite(pin_, on ? HIGH : LOW);
}

bool LedIndicator::pattern(uint32_t now, uint32_t startedMs, uint32_t period,
                           const uint32_t* windows, size_t windowCount) const {
    uint32_t elapsed = now - startedMs;
    uint32_t phase = elapsed % period;
    for (size_t i = 0; i < windowCount; ++i) {
        if (phase >= windows[i * 2] && phase < windows[i * 2 + 1]) {
            return true;
        }
    }
    return false;
}

void LedIndicator::setNormal() {
    base_ = Base::NORMAL;
    temp_ = Temp::NONE;
}

void LedIndicator::setWarning() {
    base_ = Base::WARNING;
    temp_ = Temp::NONE;
}

void LedIndicator::setError() {
    base_ = Base::ERROR;
    temp_ = Temp::NONE;
}

void LedIndicator::pulseActivity() {
    temp_ = Temp::ACTIVITY;
    tempStartedMs_ = millis();
    tempDurationMs_ = 200;
}

void LedIndicator::showVerdict(sensordesk::Verdict verdict) {
    tempStartedMs_ = millis();
    if (verdict == sensordesk::Verdict::PASS) {
        temp_ = Temp::PASS;
        tempDurationMs_ = 900;
        base_ = Base::NORMAL;
    } else if (verdict == sensordesk::Verdict::WARN) {
        temp_ = Temp::WARN;
        tempDurationMs_ = 1400;
        base_ = Base::WARNING;
    } else {
        temp_ = Temp::FAIL;
        tempDurationMs_ = 2500;
        base_ = Base::ERROR;
    }
}

bool LedIndicator::selfTest() {
    pinMode(pin_, OUTPUT);
    digitalWrite(pin_, HIGH);
    delay(5);
    bool highOk = digitalRead(pin_) == HIGH;
    digitalWrite(pin_, LOW);
    delay(5);
    bool lowOk = digitalRead(pin_) == LOW;
    return highOk && lowOk;
}

void LedIndicator::update() {
    uint32_t now = millis();
    if (temp_ != Temp::NONE) {
        if (now - tempStartedMs_ >= tempDurationMs_) {
            temp_ = Temp::NONE;
        } else {
            uint32_t t = now - tempStartedMs_;
            bool on = false;
            switch (temp_) {
                case Temp::ACTIVITY:
                    on = t < 150;
                    break;
                case Temp::PASS: {
                    static const uint32_t windows[] = {0, 120, 250, 370};
                    on = pattern(now, tempStartedMs_, 1000, windows, 2);
                    break;
                }
                case Temp::WARN: {
                    static const uint32_t windows[] = {0, 120, 260, 380, 520, 640};
                    on = pattern(now, tempStartedMs_, 1500, windows, 3);
                    break;
                }
                case Temp::FAIL:
                    on = (t / 100) % 2 == 0;
                    break;
                default:
                    break;
            }
            apply(on);
            return;
        }
    }
    bool on = false;
    switch (base_) {
        case Base::NORMAL: {
            static const uint32_t windows[] = {0, 80};
            on = pattern(now, 0, 2000, windows, 1);
            break;
        }
        case Base::WARNING: {
            static const uint32_t windows[] = {0, 100, 250, 350};
            on = pattern(now, 0, 1500, windows, 2);
            break;
        }
        case Base::ERROR:
            on = (now / 250) % 2 == 0;
            break;
    }
    apply(on);
}
