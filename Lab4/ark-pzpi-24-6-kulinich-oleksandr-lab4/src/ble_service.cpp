#include "ble_service.h"

#if ENABLE_BLE
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

namespace {

const char* SERVICE_UUID = "6e400001-b5a3-f393-e0a9-e50e24dcca9e";
const char* RX_UUID = "6e400002-b5a3-f393-e0a9-e50e24dcca9e";
const char* TX_UUID = "6e400003-b5a3-f393-e0a9-e50e24dcca9e";

std::function<void(const std::string&)> g_commandHandler;
BLECharacteristic* g_txCharacteristic = nullptr;

class ServerCallbacks : public BLEServerCallbacks {
    void onConnect(BLEServer*) override {
        Serial.println("[BLE] телефон підключено");
    }
    void onDisconnect(BLEServer* server) override {
        Serial.println("[BLE] телефон відключено");
        server->getAdvertising()->start();
    }
};

class RxCallbacks : public BLECharacteristicCallbacks {
    void onWrite(BLECharacteristic* characteristic) override {
        std::string value = characteristic->getValue();
        while (!value.empty() && (value.back() == '\n' || value.back() == '\r')) {
            value.pop_back();
        }
        if (!value.empty() && g_commandHandler) {
            g_commandHandler(value);
        }
    }
};

}  // namespace

bool BleService::begin(const std::string& name, CommandHandler handler) {
    g_commandHandler = handler;
    BLEDevice::init(name);
    BLEServer* server = BLEDevice::createServer();
    server->setCallbacks(new ServerCallbacks());
    BLEService* service = server->createService(SERVICE_UUID);

    g_txCharacteristic = service->createCharacteristic(
        TX_UUID, BLECharacteristic::PROPERTY_NOTIFY);
    g_txCharacteristic->addDescriptor(new BLE2902());

    BLECharacteristic* rxCharacteristic = service->createCharacteristic(
        RX_UUID, BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_NR);
    rxCharacteristic->setCallbacks(new RxCallbacks());

    service->start();
    BLEAdvertising* advertising = BLEDevice::getAdvertising();
    advertising->addServiceUUID(SERVICE_UUID);
    advertising->start();
    ready_ = true;
    Serial.println("[BLE] сервіс запущено, ім'я: " + String(name.c_str()));
    return true;
}

void BleService::notifyStatus(const std::string& text) {
    if (!ready_ || g_txCharacteristic == nullptr) {
        return;
    }
    g_txCharacteristic->setValue(text);
    g_txCharacteristic->notify();
}

#else

bool BleService::begin(const std::string& name, CommandHandler handler) {
    (void)handler;
    ready_ = true;
    Serial.println("[BLE] Wokwi-режим: радіо BLE не симулюється, команди приймає Serial-міст");
    Serial.println("[BLE] ім'я пристрою: " + String(name.c_str()));
    return true;
}

void BleService::notifyStatus(const std::string& text) {
    (void)text;
}

#endif
