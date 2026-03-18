#include <WiFi.h>
#include <DHTesp.h>
#include <TFT_eSPI.h>
#include <PubSubClient.h>

// ================== USER CONFIG ==================
const char* WIFI_SSID     = "YOUR_WIFI_SSID";
const char* WIFI_PASSWORD = "YOUR_WIFI_PASSWORD";

// Public MQTT broker for testing (you can change this later)
const char* MQTT_SERVER   = "broker.hivemq.com";
const int   MQTT_PORT     = 1883;
// Use a unique topic for yourself
const char* MQTT_TOPIC    = "yourName/roomSensor";

#define DHT_PIN 27                    // DHT data pin
#define DHT_TYPE DHTesp::DHT22        // or DHT11

// ==== MQ-2 CONFIG ====
// IMPORTANT:
// MQ2_AO_PIN should be an ADC1 pin (GPIO 32–39) for stable analog readings with WiFi.
#define MQ2_DO_PIN  22   // Digital output from MQ-2 (can be any free digital pin)
#define MQ2_AO_PIN  35   // Analog output from MQ-2 (ADC1 pin strongly recommended)

const unsigned long SENSOR_INTERVAL_MS = 2000;
// =================================================

// Objects
DHTesp dht;
TFT_eSPI tft = TFT_eSPI();

WiFiClient espClient;
PubSubClient mqttClient(espClient);

// Globals for DHT22 data
float currentTemp = NAN;
float currentHum  = NAN;
unsigned long lastSensorRead = 0;

// Globals for MQ-2 data
int   mq2Raw            = 0;
float mq2Baseline       = 0.0;
float mq2LevelPercent   = 0.0;
bool  mq2Alarm          = false;
String mq2Status        = "WarmingUp";

// Forward declarations
void updateSensor();
void updateDisplay();
void publishSensorData();
void connectWiFi();
void connectMqtt();

void calibrateMq2();
void updateGasSensor();

void setup() {
  Serial.begin(115200);
  delay(1000);

  // ---------- Init DHT ----------
  dht.setup(DHT_PIN, DHT_TYPE);
  Serial.println("DHT initialized");

  // ---------- Init MQ-2 pins ----------
  pinMode(MQ2_DO_PIN, INPUT);

  // ---------- Init Display ----------
  tft.init();
  tft.setRotation(1);  // Landscape; change if needed
  tft.fillScreen(TFT_BLACK);
  tft.setTextColor(TFT_WHITE, TFT_BLACK);
  tft.setTextSize(2);
  tft.setCursor(10, 10);
  tft.println("Room Sensor");
  tft.setCursor(10, 35);
  tft.println("Starting...");

  // ---------- MQ-2 Calibration ----------
  calibrateMq2();

  // ---------- WiFi ----------
  connectWiFi();

  // ---------- MQTT ----------
  mqttClient.setServer(MQTT_SERVER, MQTT_PORT);

  // First sensor read to show something
  updateSensor();
  updateDisplay();
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    connectWiFi();
  }

  if (!mqttClient.connected()) {
    connectMqtt();
  }

  mqttClient.loop();      // Handles MQTT internals
  updateSensor();         // Will only run every SENSOR_INTERVAL_MS
}

// ============ WIFI & MQTT HELPERS ============

void connectWiFi() {
  if (WiFi.status() == WL_CONNECTED) return;

  tft.fillScreen(TFT_BLACK);
  tft.setCursor(10, 10);
  tft.println("Room Sensor");
  tft.setCursor(10, 35);
  tft.println("Connecting WiFi...");

  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);

  Serial.print("Connecting to WiFi");
  int dots = 0;
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
    tft.print(".");
    dots++;
    if (dots > 20) {
      tft.fillRect(10, 35, 200, 20, TFT_BLACK);
      tft.setCursor(10, 35);
      dots = 0;
    }
  }

  Serial.println();
  Serial.println("WiFi connected");
  Serial.print("IP: ");
  Serial.println(WiFi.localIP());

  tft.fillScreen(TFT_BLACK);
  tft.setCursor(10, 10);
  tft.println("Room Sensor");
  tft.setCursor(10, 35);
  tft.print("WiFi OK: ");
  tft.println(WiFi.SSID());
  tft.setCursor(10, 60);
  tft.print("IP: ");
  tft.println(WiFi.localIP().toString());

  delay(1500);
}

void connectMqtt() {
  Serial.print("Connecting to MQTT...");
  tft.fillRect(10, 90, 220, 20, TFT_BLACK);
  tft.setCursor(10, 90);
  tft.println("Connecting MQTT...");

  // Use MAC as clientId to be unique
  String clientId = "ESP32CYD-" + String((uint32_t)ESP.getEfuseMac(), HEX);

  while (!mqttClient.connected()) {
    if (mqttClient.connect(clientId.c_str())) {
      Serial.println("connected");
      tft.fillRect(10, 90, 220, 20, TFT_BLACK);
      tft.setCursor(10, 90);
      tft.println("MQTT: connected");
    } else {
      Serial.print("failed, rc=");
      Serial.print(mqttClient.state());
      Serial.println(" try again in 5s");
      tft.fillRect(10, 90, 220, 20, TFT_BLACK);
      tft.setCursor(10, 90);
      tft.println("MQTT: failed");
      delay(5000);
    }
  }
}

// ============ MQ-2 CALIBRATION & READING ============

void calibrateMq2() {
  const unsigned long calibDuration   = 10000;  // 10 seconds
  const unsigned long sampleInterval  = 200;    // 0.2 seconds

  tft.fillScreen(TFT_BLACK);
  tft.setCursor(10, 10);
  tft.println("Room Sensor");
  tft.setCursor(10, 40);
  tft.println("Calibrating MQ-2");
  tft.setCursor(10, 65);
  tft.println("Keep air clean...");

  Serial.println("Calibrating MQ-2 baseline in clean air...");

  unsigned long start = millis();
  long sum = 0;
  int count = 0;

  while (millis() - start < calibDuration) {
    int value = analogRead(MQ2_AO_PIN);
    sum += value;
    count++;

    Serial.print("MQ-2 calib sample: ");
    Serial.println(value);

    delay(sampleInterval);
  }

  if (count > 0) {
    mq2Baseline = (float)sum / (float)count;
  } else {
    mq2Baseline = 200.0; // fallback
  }

  // Avoid near-zero baseline
  if (mq2Baseline < 50.0) {
    mq2Baseline = 50.0;
  }

  mq2Status = "Ready";

  Serial.print("MQ-2 baseline set to: ");
  Serial.println(mq2Baseline);

  tft.fillScreen(TFT_BLACK);
  tft.setCursor(10, 10);
  tft.println("Room Sensor");
  tft.setCursor(10, 40);
  tft.println("MQ-2 Ready");
  delay(800);
}

void updateGasSensor() {
  // Read raw analog value
  mq2Raw = analogRead(MQ2_AO_PIN);

  // Read digital alarm (module-dependent, may be LOW or HIGH on alarm)
  int doState = digitalRead(MQ2_DO_PIN);
  // You can invert this if your board works opposite:
  mq2Alarm = (doState == LOW);  // assume LOW = alarm

  if (mq2Baseline <= 0.0) {
    mq2LevelPercent = 0.0;
    mq2Status = "NoBaseline";
    return;
  }

  float ratio = (float)mq2Raw / mq2Baseline;
  mq2LevelPercent = ratio * 100.0f;

  // Determine status text based on percentage
  if (mq2LevelPercent < 110.0f) {
    mq2Status = "Clean";
  } else if (mq2LevelPercent < 150.0f) {
    mq2Status = "Slight";
  } else if (mq2LevelPercent < 250.0f) {
    mq2Status = "Polluted";
  } else {
    mq2Status = "HEAVY";
  }

  Serial.print("MQ-2 raw: ");
  Serial.print(mq2Raw);
  Serial.print("  Level: ");
  Serial.print(mq2LevelPercent);
  Serial.print("%  Status: ");
  Serial.print(mq2Status);
  Serial.print("  Alarm: ");
  Serial.println(mq2Alarm ? "ON" : "OFF");
}

// ============ SENSOR + DISPLAY + MQTT ============

void updateSensor() {
  unsigned long now = millis();
  if (now - lastSensorRead < SENSOR_INTERVAL_MS) {
    return; // Not time yet
  }
  lastSensorRead = now;

  // ---- DHT22 ----
  TempAndHumidity data = dht.getTempAndHumidity();
  if (isnan(data.temperature) || isnan(data.humidity)) {
    Serial.println("Failed to read from DHT");
    currentTemp = NAN;
    currentHum  = NAN;
  } else {
    currentTemp = data.temperature;
    currentHum  = data.humidity;

    Serial.print("Temp: ");
    Serial.print(currentTemp);
    Serial.print(" C, Hum: ");
    Serial.print(currentHum);
    Serial.println(" %");
  }

  // ---- MQ-2 ----
  updateGasSensor();

  // ---- Display + MQTT ----
  updateDisplay();
  publishSensorData();
}

void updateDisplay() {
  tft.fillScreen(TFT_BLACK);

  // Title
  tft.setTextColor(TFT_YELLOW, TFT_BLACK);
  tft.setTextSize(2);
  tft.setCursor(10, 5);
  tft.println("Room Sensor");

  // ---- Temperature ----
  tft.setTextColor(TFT_WHITE, TFT_BLACK);
  tft.setTextSize(2);
  tft.setCursor(10, 30);
  tft.println("Temp:");

  tft.setTextSize(3);
  tft.setCursor(10, 55);
  if (isnan(currentTemp)) {
    tft.println("----");
  } else {
    tft.printf("%.1f C", currentTemp);
  }

  // ---- Humidity ----
  tft.setTextSize(2);
  tft.setCursor(10, 95);
  tft.println("Humidity:");

  tft.setTextSize(3);
  tft.setCursor(10, 120);
  if (isnan(currentHum)) {
    tft.println("----");
  } else {
    tft.printf("%.1f %%", currentHum);
  }

  // ---- MQ-2 Gas Info ----
  tft.setTextSize(2);
  tft.setCursor(10, 160);
  tft.println("Gas / Smoke:");

  tft.setTextSize(2);
  tft.setCursor(10, 185);
  tft.printf("Raw: %4d", mq2Raw);

  tft.setCursor(10, 205);
  tft.printf("Lvl: %.0f %%", mq2LevelPercent);

  tft.setCursor(150, 185);
  tft.print("Stat:");
  tft.setCursor(150, 205);
  tft.print(mq2Status);

  tft.setCursor(10, 225);
  tft.print("Alarm: ");
  tft.print(mq2Alarm ? "ON" : "OFF");

  // ---- IP at the bottom ----
  tft.setTextSize(1);
  tft.setCursor(150, 225);
  tft.print("IP: ");
  tft.print(WiFi.localIP());
}

void publishSensorData() {
  if (!mqttClient.connected()) return;

  // JSON payload with DHT + MQ-2
  // {
  //   "temperature": 23.4,
  //   "humidity": 45.6,
  //   "mq2_raw": 1234,
  //   "mq2_level_percent": 180.0,
  //   "mq2_status": "Polluted",
  //   "mq2_alarm": true
  // }

  String payload = "{";
  payload += "\"temperature\":";
  if (isnan(currentTemp)) {
    payload += "null";
  } else {
    payload += String(currentTemp, 1);
  }

  payload += ",\"humidity\":";
  if (isnan(currentHum)) {
    payload += "null";
  } else {
    payload += String(currentHum, 1);
  }

  payload += ",\"mq2_raw\":";
  payload += String(mq2Raw);

  payload += ",\"mq2_level_percent\":";
  payload += String(mq2LevelPercent, 1);

  payload += ",\"mq2_status\":\"";
  payload += mq2Status;
  payload += "\"";

  payload += ",\"mq2_alarm\":";
  payload += (mq2Alarm ? "true" : "false");

  payload += "}";

  Serial.print("Publishing MQTT: ");
  Serial.println(payload);

  bool ok = mqttClient.publish(MQTT_TOPIC, payload.c_str(), true); // retained
  if (!ok) {
    Serial.println("Failed to publish MQTT");
  }
}
