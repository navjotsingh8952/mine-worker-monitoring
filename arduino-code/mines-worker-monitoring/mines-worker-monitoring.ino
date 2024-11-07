#include "TinyGPS++.h"
#define DEBUG true
#include <Adafruit_MPU6050.h>
#include <Adafruit_Sensor.h>
#include <Wire.h>
#include <WiFi.h>
#include <HTTPClient.h>
#include <WiFiClient.h>
#include <Arduino_JSON.h>
#include <WiFiClientSecure.h>
#define SSID "ADMIN12345"
#define PASS "ADMIN12345"
#define ID 32
#define PULSE_SENSOR_PIN 0  // (GPIO36)
Adafruit_MPU6050 mpu;       // SDA(GPIO21), SCL(GPIO22)
TinyGPSPlus gps;
HTTPClient http;
WiFiClient wifiClient;
HardwareSerial gpsSerial(1); // Use Serial1 on ESP32 for GPS

void setup() {
  Serial.begin(9600);
  gpsSerial.begin(9600, SERIAL_8N1, 16, 17); // GPS baud rate, with RX = GPIO 16, TX = GPIO 17
  mpu.begin();

  delay(100);
  mpu.setAccelerometerRange(MPU6050_RANGE_8_G);
  mpu.setGyroRange(MPU6050_RANGE_500_DEG);
  mpu.setFilterBandwidth(MPU6050_BAND_5_HZ);
  Serial.println("MPU6050 Found!");
  initWiFi();
  Serial.println("Initialized all modules");
  delay(1000);
}

float heartRateValue;
float temperatureValue;
float accXValue, accYValue, accZValue;
String fallStatus = "";
String locLat = "30.3564242", locLong = "76.3647012";
void loop() {
  getGps();
  getAccelerometer();
  getHeartRate();
  doOperation();
  Serial.println(String("Location : https://www.google.com/maps?q=") + locLat + String(",") + locLong);
  sendDataToServer();
  delay(1000);
}
void doOperation() {
  if (accXValue > 5 || accYValue > 5 || accZValue < 10) {
    fallStatus = "Fall";
  } else {
    fallStatus = "Normal";
  }
  Serial.println(fallStatus);
}
void getHeartRate() {
  heartRateValue = analogRead(PULSE_SENSOR_PIN);
  if (DEBUG) {
    Serial.println(heartRateValue);
  }
}
void getAccelerometer() {

  sensors_event_t a, g, temp;
  mpu.getEvent(&a, &g, &temp);

  accXValue = a.acceleration.x + 3.9;
  accYValue = a.acceleration.y - 0.7;
  accZValue = a.acceleration.z + 8.4;
  temperatureValue = temp.temperature;
  if (DEBUG) {
    Serial.print("Acceleration X: ");
    Serial.print(accXValue);
    Serial.print(", Y: ");
    Serial.print(accYValue);
    Serial.print(", Z: ");
    Serial.print(accZValue);
    Serial.println(" m/s^2");


    Serial.print("Temperature: ");
    Serial.print(temperatureValue);
    Serial.println(" degC");
  }
}
void getGps() {
  while (gpsSerial.available())    //While there are characters to come from the GPS
    gps.encode(gpsSerial.read());  //This feeds the serial NMEA data into the library one char at a time
  if (gps.location.isUpdated()) {  //This will pretty much be fired all the time anyway but will at least reduce it to only after a package of NMEA data comes in
    //Get the latest info from the gps object which it derived from the data sent by the GPS unit
    locLat = gps.location.lat();
    locLong = gps.location.lng();
    if (DEBUG) {
      Serial.print("Satellite Count: ");
      Serial.println(gps.satellites.value());
      Serial.print("Latitude: ");
      Serial.println(locLat);
      Serial.print("Longitude: ");
      Serial.println(locLong);
      Serial.print("Speed MPH: ");
      Serial.println(gps.speed.mph());
      Serial.print("Altitude Feet: ");
      Serial.println(gps.altitude.feet());
    }
  }
}
void sendDataToServer() {
  if (WiFi.status() == WL_CONNECTED) {
    String url = String("https://codingprojects.help/api/set_values.php?id=") + String(ID) + "&field1=" + locLat + "," + locLong + "&field2=" + String(heartRateValue) + "&field3=" + fallStatus + "&field4=" + String(temperatureValue);
    Serial.println(url);
    WiFiClientSecure client;
    client.setInsecure();  // Skip SSL certificate verification (not recommended for production)
    HTTPClient https;
    https.begin(client, url);  // Specify the URL and client
    int code = https.GET();
    if (code == 200) {
      String payload = https.getString();
      Serial.println(payload);
      https.end();  // Close the connection
    } else {
      Serial.print("HTTP GET request failed with code: ");
      Serial.println(code);
      https.end();  // Close the connection
    }
  } else {
    initWiFi();
  }
}
void initWiFi() {
  WiFi.mode(WIFI_STA);
  WiFi.begin(SSID, PASS);
  unsigned long s_time = millis();
  Serial.println("Connecting to WiFi ..");
  while (WiFi.status() != WL_CONNECTED) {
    Serial.print('.');
    if (millis() - s_time > 5000)
      break;
    delay(500);
  }
  Serial.print("WiFi Connected ");
  Serial.println(WiFi.localIP());
}
