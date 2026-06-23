#include <Wire.h>
#include "rgb_lcd.h"
#include <WiFi.h>
#include <WebServer.h>
#include <HTTPClient.h>

const char* ssid = "YOUR_WIFI_NAME";
const char* password = "YOUR_WIFI_PASSWORD";

const char* BACKEND_URL = "http://172.20.10.4:3000/data";
const char* SETTINGS_URL = "http://172.20.10.4:3000/settings";

WebServer server(80);

const int ACS712_PIN = 34;
const int RELAY_PIN = 5;
const int LED_GREEN = 23;
const int LED_RED = 2;
const int BUTTON_PIN = 0;
const int BUZZER_PIN = 18;

rgb_lcd lcd;

float offsetOn = 0;
float offsetOff = 0;
float filtered = 0;

float current = 0.00;
float power = 0.00;
float energy_kWh = 0.000000;

const float VOLTAGE = 12.0;
const float SCALE = 260.0;
const float DEADZONE = 0.15;

float overloadLimit = 0.65;

const int RELAY_ON = LOW;
const int RELAY_OFF = HIGH;

bool tripped = false;

unsigned long overloadTimer = 0;
unsigned long lastEnergyTime = 0;
unsigned long lastPostTime = 0;
unsigned long lastSettingsTime = 0;
unsigned long ignoreOverloadUntil = 0;

const unsigned long SETTINGS_INTERVAL = 5000;

String statusText = "NORMAL";
String relayText = "ON";

void setBacklightWhite() {
  Wire.beginTransmission(0x60);
  Wire.write(0x00);
  Wire.write(0x00);
  Wire.endTransmission();

  Wire.beginTransmission(0x60);
  Wire.write(0x08);
  Wire.write(0xFF);
  Wire.endTransmission();

  Wire.beginTransmission(0x60);
  Wire.write(0x04);
  Wire.write(0xFF);
  Wire.endTransmission();

  Wire.beginTransmission(0x60);
  Wire.write(0x03);
  Wire.write(0xFF);
  Wire.endTransmission();
}

float readRawAvg(int samples) {
  long sum = 0;

  for (int i = 0; i < samples; i++) {
    sum += analogRead(ACS712_PIN);
    delayMicroseconds(500);
  }

  return sum / (float)samples;
}

void loadSettingsFromBackend() {
  if (WiFi.status() == WL_CONNECTED) {
    HTTPClient http;
    http.begin(SETTINGS_URL);

    int code = http.GET();

    if (code == 200) {
      String payload = http.getString();

      int index = payload.indexOf("\"threshold\":");

      if (index >= 0) {
        int start = index + 12;
        int end = payload.indexOf(",", start);

        if (end == -1) {
          end = payload.indexOf("}", start);
        }

        String value = payload.substring(start, end);
        float newLimit = value.toFloat();

        if (newLimit > 0.0) {
          overloadLimit = newLimit;

          Serial.print("Updated overload limit: ");
          Serial.println(overloadLimit);
        }
      }
    }

    http.end();
  }
}

void sendToBackend() {
  if (WiFi.status() == WL_CONNECTED) {
    HTTPClient http;
    http.begin(BACKEND_URL);
    http.addHeader("Content-Type", "application/json");

    String json = "{";
    json += "\"current\":" + String(current, 2) + ",";
    json += "\"power\":" + String(power, 2) + ",";
    json += "\"energy\":" + String(energy_kWh, 6) + ",";
    json += "\"status\":\"" + statusText + "\",";
    json += "\"relay\":\"" + relayText + "\"";
    json += "}";

    int code = http.POST(json);

    Serial.print("POST backend code: ");
    Serial.println(code);

    http.end();
  }
}

void handleData() {
  String json = "{";
  json += "\"current\":" + String(current, 2) + ",";
  json += "\"power\":" + String(power, 2) + ",";
  json += "\"energy\":" + String(energy_kWh, 6) + ",";
  json += "\"limit\":" + String(overloadLimit, 2) + ",";
  json += "\"status\":\"" + statusText + "\",";
  json += "\"relay\":\"" + relayText + "\",";
  json += "\"tripped\":" + String(tripped ? "true" : "false");
  json += "}";

  server.sendHeader("Access-Control-Allow-Origin", "*");
  server.send(200, "application/json", json);
}

void handleReset() {
  tripped = false;
  overloadTimer = 0;

  digitalWrite(RELAY_PIN, RELAY_ON);
  digitalWrite(LED_GREEN, HIGH);
  digitalWrite(LED_RED, LOW);
  digitalWrite(BUZZER_PIN, LOW);

  delay(1000);
  filtered = readRawAvg(400);

  ignoreOverloadUntil = millis() + 5000;

  statusText = "NORMAL";
  relayText = "ON";

  server.sendHeader("Access-Control-Allow-Origin", "*");
  server.send(200, "application/json", "{\"message\":\"Relay reset successfully\"}");
}

void calibrateOffsets() {
  digitalWrite(RELAY_PIN, RELAY_ON);
  digitalWrite(LED_GREEN, HIGH);
  digitalWrite(LED_RED, LOW);
  digitalWrite(BUZZER_PIN, LOW);

  delay(2000);
  offsetOn = readRawAvg(2000);

  digitalWrite(RELAY_PIN, RELAY_OFF);
  digitalWrite(LED_GREEN, LOW);
  digitalWrite(LED_RED, HIGH);
  digitalWrite(BUZZER_PIN, LOW);

  delay(2000);
  offsetOff = readRawAvg(2000);

  filtered = offsetOn;
}

void setup() {
  Serial.begin(115200);

  pinMode(RELAY_PIN, OUTPUT);
  pinMode(LED_GREEN, OUTPUT);
  pinMode(LED_RED, OUTPUT);
  pinMode(BUTTON_PIN, INPUT_PULLUP);
  pinMode(BUZZER_PIN, OUTPUT);
  digitalWrite(BUZZER_PIN, LOW);

  Wire.begin(21, 22);
  lcd.begin(16, 2);
  setBacklightWhite();

  lcd.setCursor(0, 0);
  lcd.print("WiFi connect...");

  WiFi.begin(ssid, password);

  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }

  Serial.println();
  Serial.print("ESP32 IP: ");
  Serial.println(WiFi.localIP());

  loadSettingsFromBackend();

  lcd.clear();
  lcd.setCursor(0, 0);
  lcd.print("IP:");
  lcd.setCursor(0, 1);
  lcd.print(WiFi.localIP());
  delay(3000);

  server.on("/data", handleData);
  server.on("/reset", handleReset);
  server.begin();

  lcd.clear();
  lcd.print("CALIBRATING");

  calibrateOffsets();

  tripped = false;
  overloadTimer = 0;

  digitalWrite(RELAY_PIN, RELAY_ON);
  digitalWrite(LED_GREEN, HIGH);
  digitalWrite(LED_RED, LOW);
  digitalWrite(BUZZER_PIN, LOW);

  filtered = offsetOn;
  lastEnergyTime = millis();

  lcd.clear();
}

void loop() {
  server.handleClient();

  if (millis() - lastSettingsTime >= SETTINGS_INTERVAL) {
    lastSettingsTime = millis();
    loadSettingsFromBackend();
  }

  if (digitalRead(BUTTON_PIN) == LOW) {
    handleReset();
    delay(700);
  }

  float raw = readRawAvg(400);
  filtered = filtered * 0.60 + raw * 0.40;

  float activeOffset = tripped ? offsetOff : offsetOn;
  float diff = abs(filtered - activeOffset);

  current = diff / SCALE;

  if (current < DEADZONE) {
    current = 0.00;
  }

  power = current * VOLTAGE;

  unsigned long now = millis();
  float hours = (now - lastEnergyTime) / 3600000.0;
  energy_kWh += (power / 1000.0) * hours;
  lastEnergyTime = now;

  if (!tripped && millis() > ignoreOverloadUntil && current >= overloadLimit) {
    if (overloadTimer == 0) {
      overloadTimer = millis();
    }

    if (millis() - overloadTimer >= 4000) {
      tripped = true;
      digitalWrite(RELAY_PIN, RELAY_OFF);
      filtered = offsetOff;
    }
  } else if (!tripped) {
    overloadTimer = 0;
  }

  if (tripped) {
    digitalWrite(RELAY_PIN, RELAY_OFF);
    digitalWrite(LED_RED, HIGH);
    digitalWrite(LED_GREEN, LOW);

    // Бузерът пищи на интервали: 100 ms звук, 900 ms пауза
    digitalWrite(BUZZER_PIN, (millis() % 1000 < 100));

    statusText = "OVERLOAD";
    relayText = "OFF";
  } else {
    digitalWrite(RELAY_PIN, RELAY_ON);
    digitalWrite(LED_GREEN, HIGH);
    digitalWrite(LED_RED, LOW);
    digitalWrite(BUZZER_PIN, LOW);

    statusText = "NORMAL";
    relayText = "ON";
  }

  if (millis() - lastPostTime >= 1000) {
    lastPostTime = millis();
    sendToBackend();
  }

  lcd.setCursor(0, 0);
  lcd.print("I:");
  lcd.print(current, 2);
  lcd.print("A P:");
  lcd.print(power, 1);
  lcd.print("W ");

  lcd.setCursor(0, 1);

  if (tripped) {
    lcd.print("OVERLOAD REL OFF");
  } else {
    lcd.print("NORMAL REL ON   ");
  }

  Serial.print("I:");
  Serial.print(current, 2);
  Serial.print("A P:");
  Serial.print(power, 2);
  Serial.print("W E:");
  Serial.print(energy_kWh, 6);
  Serial.print("kWh LIMIT:");
  Serial.print(overloadLimit, 2);
  Serial.print(" STATUS:");
  Serial.print(statusText);
  Serial.print(" RELAY:");
  Serial.println(relayText);

  delay(300);
}