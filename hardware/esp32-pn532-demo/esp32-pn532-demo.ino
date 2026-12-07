#include <Wire.h>
#include <Adafruit_PN532.h>

// ESP32 DevKit V1 pins. Change these only to match your board and wiring.
constexpr int I2C_SDA_PIN = 21;
constexpr int I2C_SCL_PIN = 22;
constexpr int PN532_IRQ_PIN = 4;
constexpr int PN532_RESET_PIN = 5;

Adafruit_PN532 nfc(PN532_IRQ_PIN, PN532_RESET_PIN, &Wire);

bool cardWasPresent = false;
unsigned long lastSeenAt = 0;
constexpr unsigned long CARD_REMOVAL_DELAY_MS = 900;
constexpr unsigned long CARD_READ_TIMEOUT_MS = 120;

void setup() {
  Serial.begin(115200);
  Serial.println("FIRMWARE_ID:BHARAT_ONEID_PN532_TEST_ONLY");
  pinMode(LED_BUILTIN, OUTPUT);
  digitalWrite(LED_BUILTIN, LOW);

  Wire.begin(I2C_SDA_PIN, I2C_SCL_PIN);
  nfc.begin();

  const uint32_t version = nfc.getFirmwareVersion();
  if (!version) {
    Serial.println("READER_NOT_FOUND: check PN532 I2C mode and wiring.");
    while (true) {
      digitalWrite(LED_BUILTIN, !digitalRead(LED_BUILTIN));
      delay(500);
    }
  }

  nfc.SAMConfig();
  Serial.println("Reader ready. Tap a demo NFC card.");
}

void loop() {
  // The UID is needed only briefly by the reader library to detect a card.
  // It is never printed, transmitted, or saved.
  uint8_t uid[7] = {};
  uint8_t uidLength = 0;
  const bool found = nfc.readPassiveTargetID(
      PN532_MIFARE_ISO14443A, uid, &uidLength, CARD_READ_TIMEOUT_MS);

  if (found) {
    lastSeenAt = millis();
    if (!cardWasPresent) {
      cardWasPresent = true;
      digitalWrite(LED_BUILTIN, HIGH);
      Serial.println("CARD_PRESENT");
    }
  } else if (cardWasPresent && millis() - lastSeenAt >= CARD_REMOVAL_DELAY_MS) {
    cardWasPresent = false;
    digitalWrite(LED_BUILTIN, LOW);
    Serial.println("READY_FOR_NEXT_CARD");
  }

  delay(30);
}
