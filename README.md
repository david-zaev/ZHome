# ZHome IoT Monitor

![ZHome Banner](https://img.shields.io/badge/Status-Active-brightgreen.svg)
![Platform](https://img.shields.io/badge/Platform-ESP32%20%7C%20Android-blue.svg)

ZHome is a complete open-source IoT solution built around an ESP32 CYD (Cheap Yellow Display) device and an Android application companion. It provides robust temperature, humidity, and gas (smoke) monitoring for your home.

## 🚀 Features

- **ESP32 Data Collection**: Utilizes a DHT22 sensor for precise temperature and humidity sensing, side-by-side with an MQ-2 analog sensor for detecting harmful gases or smoke.
- **On-device Display**: Quick, live visual dashboard on the ESP32 CYD LCD screen without relying on external devices. 
- **MQTT Connectivity**: Transmits real-time readings over MQTT allowing instant tracking globally.
- **Android App**: A beautiful, minimalist Android interface natively built with Jetpack Compose that subscribes to the MQTT broker to deliver constant updates and alerts directly to your phone.

## 📋 Setup & Usage

### 1. The Hardware Side (ESP32)

1. Open `Zhome.ino` in the Arduino IDE. 
2. Change the setup config found at the top of the file:
    ```cpp
    const char* WIFI_SSID     = "YOUR_WIFI_SSID";
    const char* WIFI_PASSWORD = "YOUR_WIFI_PASSWORD";
    const char* MQTT_TOPIC    = "yourName/roomSensor";
    ```
3. Flash the code onto your ESP32 CYD explicitly wiring the DHT22 to the defined pin and an analog MQ-2 to the `MQ2_AO_PIN`.
4. Allow the system about 10 seconds post-boot to accurately calibrate the baseline air quality.

### 2. The Software Side (Android)

1. Open the `/app` project in Android Studio.
2. Head to `SensorViewModel.kt` and configure the MQTT target variable to correspond to your setup:
    ```kotlin
    private const val MQTT_TOPIC = "yourName/roomSensor"
    ```
3. Run the app on an Android device to start monitoring!

## 🔐 Privacy & Security

This repository does not ship with developer credentials or hardcoded keys. Remember to secure your personal MQTT configuration on deployment and do not commit API connection secrets.

## 🛠 Required Libraries

**ESP32**:
- `WiFi.h`
- `DHTesp`
- `TFT_eSPI`
- `PubSubClient`

**Android**:
- `Eclipse Paho MQTT (org.eclipse.paho.client.mqttv3)`
- `Jetpack Compose`
