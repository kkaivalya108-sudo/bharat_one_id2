#include <SPI.h>
#include <MFRC522.h>
#include <Adafruit_Fingerprint.h>

// Example wiring for an ESP32 DevKit V1 (ESP32-WROOM-32), an RC522 RFID module,
// and a UART optical fingerprint sensor supported by Adafruit's library.
constexpr int RFID_SCK_PIN = 18;
constexpr int RFID_MISO_PIN = 19;
constexpr int RFID_MOSI_PIN = 23;
constexpr int RFID_SS_PIN = 27;
constexpr int RFID_RESET_PIN = 22;
constexpr int FINGERPRINT_RX_PIN = 16; // ESP32 receives from sensor TX
constexpr int FINGERPRINT_TX_PIN = 17; // ESP32 sends to sensor RX
constexpr int GREEN_LED_PIN = 25;
constexpr int RED_LED_PIN = 26;

constexpr uint32_t FINGERPRINT_BAUD = 57600;
constexpr unsigned long FINGER_CHECK_INTERVAL_MS = 100;
constexpr unsigned long FINGER_REMOVE_TIMEOUT_MS = 30000;

MFRC522 rfid(RFID_SS_PIN, RFID_RESET_PIN);
HardwareSerial fingerprintSerial(2);
Adafruit_Fingerprint fingerprint(&fingerprintSerial);

bool fingerWasPresent = false;
bool rfidScanArmed = false;
unsigned long lastFingerCheckAt = 0;

void setResultLights(bool matched) {
  digitalWrite(GREEN_LED_PIN, matched ? HIGH : LOW);
  digitalWrite(RED_LED_PIN, matched ? LOW : HIGH);
}

void stopWithError(const char *message) {
  Serial.println(message);
  while (true) {
    digitalWrite(RED_LED_PIN, HIGH);
    digitalWrite(GREEN_LED_PIN, LOW);
    delay(250);
    digitalWrite(RED_LED_PIN, LOW);
    delay(250);
  }
}

bool captureFinger(uint8_t bufferNumber, const char *prompt) {
  Serial.println(prompt);
  const unsigned long startedAt = millis();
  while (millis() - startedAt < 30000UL) {
    const uint8_t imageResult = fingerprint.getImage();
    if (imageResult == FINGERPRINT_OK) {
      const uint8_t templateResult = fingerprint.image2Tz(bufferNumber);
      if (templateResult == FINGERPRINT_OK) return true;
      Serial.println("Could not process that scan. Try again.");
      return false;
    }
    if (imageResult != FINGERPRINT_NOFINGER) {
      Serial.println("Fingerprint sensor reported a scan error.");
      return false;
    }
    delay(100);
  }
  Serial.println("Timed out waiting for a finger.");
  return false;
}

bool waitUntilFingerRemoved() {
  Serial.println("Lift your finger from the sensor.");
  const unsigned long startedAt = millis();
  while (millis() - startedAt < FINGER_REMOVE_TIMEOUT_MS) {
    if (fingerprint.getImage() == FINGERPRINT_NOFINGER) return true;
    delay(100);
  }
  Serial.println("Timed out waiting for finger removal.");
  return false;
}

void enrollFingerprint(uint8_t slot) {
  if (slot == 0 || slot > 127) {
    Serial.println("Choose a sensor slot from 1 to 127 for this demo.");
    return;
  }

  setResultLights(false);
  Serial.println("Fingerprint enrollment starts. The template stays inside the sensor.");
  if (!captureFinger(1, "Place the same finger on the sensor.")) return;
  if (!waitUntilFingerRemoved()) return;
  if (!captureFinger(2, "Place that same finger on the sensor again.")) return;

  if (fingerprint.createModel() != FINGERPRINT_OK) {
    Serial.println("The two scans did not match. Enrollment was not saved.");
    return;
  }
  if (fingerprint.storeModel(slot) != FINGERPRINT_OK) {
    Serial.println("The sensor could not save the fingerprint template.");
    return;
  }

  setResultLights(true);
  Serial.print("FINGERPRINT_ENROLLED:");
  Serial.println(slot);
  delay(1200);
  setResultLights(false);
}

void handleSerialCommand() {
  if (!Serial.available()) return;
  String command = Serial.readStringUntil('\n');
  command.trim();
  if (command == "V") {
    Serial.println("FIRMWARE_ID:BHARAT_ONEID_RC522_FINGERPRINT_V2");
    return;
  }
  if (command == "R") {
    rfidScanArmed = true;
    Serial.println("RFID_SCAN_READY");
    return;
  }
  if (command == "C") {
    rfidScanArmed = false;
    Serial.println("RFID_SCAN_CANCELLED");
    return;
  }
  if (command.length() < 3 || command.charAt(0) != 'E' || command.charAt(1) != ' ') {
    Serial.println("Use R to scan one RFID card or E followed by a fingerprint slot, for example: E 1");
    return;
  }
  const int slot = command.substring(2).toInt();
  if (slot < 1 || slot > 127) {
    Serial.println("Choose a sensor slot from 1 to 127.");
    return;
  }
  enrollFingerprint(static_cast<uint8_t>(slot));
}

void reportCardTap() {
  if (!rfidScanArmed) return;
  if (!rfid.PICC_IsNewCardPresent() || !rfid.PICC_ReadCardSerial()) return;

  // The UID is sent only over the USB serial connection to the local demo app.
  // The app stores a SHA-256 digest; UIDs are copyable and are not secure proof.
  Serial.print("CARD_UID:");
  for (byte index = 0; index < rfid.uid.size; index++) {
    if (rfid.uid.uidByte[index] < 0x10) Serial.print('0');
    Serial.print(rfid.uid.uidByte[index], HEX);
  }
  Serial.println();
  rfidScanArmed = false;
  rfid.PICC_HaltA();
  rfid.PCD_StopCrypto1();
}

void checkFingerprint() {
  if (millis() - lastFingerCheckAt < FINGER_CHECK_INTERVAL_MS) return;
  lastFingerCheckAt = millis();

  const uint8_t imageResult = fingerprint.getImage();
  if (imageResult == FINGERPRINT_NOFINGER) {
    fingerWasPresent = false;
    setResultLights(false); // Red means there is no successful local match right now.
    return;
  }
  if (imageResult != FINGERPRINT_OK || fingerWasPresent) return;
  fingerWasPresent = true;

  if (fingerprint.image2Tz() != FINGERPRINT_OK ||
      fingerprint.fingerFastSearch() != FINGERPRINT_OK) {
    setResultLights(false);
    Serial.println("FINGERPRINT_NO_MATCH");
    return;
  }

  // Only the enrolled template slot is reported; no fingerprint image/template
  // or confidence score leaves the sensor.
  setResultLights(true);
  Serial.print("FINGERPRINT_MATCH:");
  Serial.println(fingerprint.fingerID);
}

void setup() {
  Serial.begin(115200);
  Serial.setTimeout(1000);
  Serial.println("FIRMWARE_ID:BHARAT_ONEID_RC522_FINGERPRINT_V2");
  pinMode(GREEN_LED_PIN, OUTPUT);
  pinMode(RED_LED_PIN, OUTPUT);
  setResultLights(false);

  SPI.begin(RFID_SCK_PIN, RFID_MISO_PIN, RFID_MOSI_PIN, RFID_SS_PIN);
  rfid.PCD_Init();
  const byte rfidVersion = rfid.PCD_ReadRegister(rfid.VersionReg);
  if (rfidVersion == 0x00 || rfidVersion == 0xFF) {
    stopWithError("RC522_NOT_FOUND: check 3.3V power, GND, SPI pins, SS and reset wiring.");
  }

  fingerprintSerial.begin(FINGERPRINT_BAUD, SERIAL_8N1, FINGERPRINT_RX_PIN, FINGERPRINT_TX_PIN);
  fingerprint.begin(FINGERPRINT_BAUD);
  if (!fingerprint.verifyPassword()) stopWithError("FINGERPRINT_SENSOR_NOT_FOUND: check UART wiring, voltage, baud rate and sensor model.");

  Serial.println("Hardware demo ready.");
  Serial.println("Website communication uses USB serial; Wi-Fi is not required.");
  Serial.println("The website sends R when it is ready to read one RFID card.");
  Serial.println("Enroll a fingerprint by typing E 1 (use a different sensor slot for each finger).");
  Serial.println("Green = fingerprint enrollment/match succeeded locally. Red = no successful match.");
  Serial.println("The local website can pair the card UID digest and fingerprint slot with a demo account.");
  Serial.println("RFID UIDs and USB messages can be copied or imitated; this is not secure authentication.");
}

void loop() {
  handleSerialCommand();
  reportCardTap();
  checkFingerprint();
  delay(10);
}
