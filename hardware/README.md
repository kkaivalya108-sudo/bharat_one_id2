# Bharat OneID hardware learning prototype

This folder contains a standalone PN532 card test and the combined RC522/fingerprint sketch used by the local website. The combined board communicates with the website through USB serial; it does not need Wi-Fi. Browser sign-in still uses the OneID number and password through Keycloak.

## Which example should I use?

- [`esp32-pn532-demo/`](esp32-pn532-demo/) is an optional card-presence test for a separate PN532 reader. It deliberately discards card IDs and is **not** the Bharat OneID signup firmware. Do not upload it for an RC522.
- [`esp32-fingerprint-rfid-demo/`](esp32-fingerprint-rfid-demo/) is the required combined example for your **RC522**. It combines the RC522, a supported UART fingerprint sensor, and red/green LEDs. It enrolls a test fingerprint into the sensor's own memory and sends the scanned card UID over USB serial to the signup page, which stores a digest rather than the raw ID.

The combined example assumes an **ESP32 DevKit V1 / ESP32-WROOM-32**, an **RC522 / MFRC522 board**, and a UART optical fingerprint module supported by the Adafruit Fingerprint Sensor library (many AS608/R307-style modules are compatible, but check your exact sensor's documentation and baud rate). If your parts differ, do not guess at supply voltage, pin labels or serial settings.

## Parts

- ESP32 DevKit V1 board with USB data cable
- RC522 / MFRC522 RFID reader for the combined example (or PN532 for the optional older card-only example)
- Supported UART fingerprint module
- Blank 13.56 MHz RFID card/tag supported by your RC522 (or by the PN532 for its separate example)
- One red LED and one green LED
- Two 220–330 ohm resistors, one for each LED
- Breadboard and jumper wires

### Beginner terms

- **GPIO** is a numbered pin on the ESP32 that can read a signal or control something, such as an LED.
- **I2C** is a two-wire way for the ESP32 to communicate with the PN532. The wires are named SDA and SCL.
- **UART** is a serial connection for the fingerprint module. Connect sensor TX to ESP32 RX, and sensor RX to ESP32 TX; the names cross over.
- **SPI** is a four-wire connection used by the RC522: SCK is the clock, MOSI sends data from ESP32 to the reader, MISO sends data back, and SS selects the reader.
- On many RC522 boards, the pin marked **SDA** is actually the SPI select pin (SS/NSS). It is not the I2C SDA connection.
- **Resistor** limits electrical current. Use one in series with each LED so the LED and ESP32 pin are not overloaded.
- **Template** is the fingerprint sensor's internal mathematical representation used to compare scans. This demo asks the sensor to store and compare templates; the sketch does not read them out.
- **UID** is the public serial number some RFID cards expose. The website shows it briefly during enrollment and stores only its SHA-256 digest. A basic UID can be copied, so it is not strong proof of identity.

## Combined example wiring

Power everything off before wiring. The RC522 uses SPI, so connect its labeled pins as listed. Join all grounds together.

| Part pin | ESP32 DevKit V1 connection |
| --- | --- |
| RC522 3.3V | ESP32 3V3 (do not use 5V) |
| RC522 GND | GND |
| RC522 SDA / SS / NSS | GPIO 27 (chip select) |
| RC522 SCK | GPIO 18 |
| RC522 MOSI | GPIO 23 |
| RC522 MISO | GPIO 19 |
| RC522 RST | GPIO 22 |
| RC522 IRQ | Leave unconnected |
| Fingerprint sensor TX | GPIO 16 (ESP32 UART2 RX) |
| Fingerprint sensor RX | GPIO 17 (ESP32 UART2 TX) |
| Fingerprint sensor GND | GND |
| Fingerprint sensor VCC | The voltage printed in that exact sensor's datasheet |
| Green LED long leg (anode) | GPIO 25 through a 220–330 ohm resistor |
| Green LED short leg (cathode) | GND |
| Red LED long leg (anode) | GPIO 26 through a 220–330 ohm resistor |
| Red LED short leg (cathode) | GND |

**Voltage warning:** Power the RC522 from **3.3V**, never 5V. ESP32 GPIO pins use 3.3V logic and must not receive 5V. Some fingerprint boards accept 5V power but still use 3.3V UART; others differ. Check the exact module manual. If its TX output can be 5V, add a suitable logic-level shifter before connecting it to GPIO 16. Never connect a sensor's 5V output directly to an ESP32 input. Keep grounds connected together.

## Install and run the combined example

1. Install Arduino IDE and install **esp32 by Espressif Systems** using Boards Manager.
2. In Arduino IDE Library Manager, install **MFRC522** (by GithubCommunity / Miguel Balboa) and **Adafruit Fingerprint Sensor Library**. The PN532-only example uses **Adafruit PN532** instead.
3. Open **exactly** `hardware/esp32-fingerprint-rfid-demo/esp32-fingerprint-rfid-demo.ino`. No Wi-Fi name or password is needed. The `esp32-pn532-demo` sketch only reports card presence and discards the ID; it cannot register an RC522 card in Bharat OneID. The current sketch identifies itself as `FIRMWARE_ID:BHARAT_ONEID_RC522_FINGERPRINT_V2`.
4. Wire the parts using the table above. Double-check voltage, orientation, and that each LED has a resistor.
5. Connect the ESP32 with a USB data cable. In Arduino IDE, select the matching ESP32 board and COM port.
6. Upload the sketch. To inspect startup messages, open **Tools → Serial Monitor**, set **115200 baud**, and select **Newline**. It should show the combined firmware ID and `Hardware demo ready.` when both sensors were found. `RC522_NOT_FOUND` or `FINGERPRINT_SENSOR_NOT_FOUND` means that sensor did not initialize. USB monitor speed is 115200; the fingerprint sensor's separate UART speed is 57600 in this example.
7. Close Serial Monitor before using the website. A serial port can be read by only one program at a time; if Arduino IDE is using it, the browser cannot receive the scans.
8. Open the site and choose **Set up card and fingerprint** (or browse to `/hardware-demo`). Connect the ESP32 in the browser and approve its COM port.
9. First choose **Enroll RFID card**. The page sends `R`; wait for `RFID_SCAN_READY`, then tap once. The ESP32 prints `CARD_UID:<number>` on USB serial; the website displays the same number and stores only its SHA-256 digest in the signup session.
10. After the card has been recorded, choose **Enroll fingerprint**. The page sends `E <slot>`. Follow the prompts and scan the same finger twice, lifting it between scans. Finger placement and removal each time out after 30 seconds instead of hanging forever. The template is stored inside the fingerprint sensor; the website records only its slot number.
11. Continue to signup and create the OneID. Signup reuses the staged card digest and fingerprint slot rather than asking for another enrollment. The database links them to the newly created person record.
12. Later, after signing in, either tap the paired card after starting its scan or place the enrolled finger. The app grants the short profile-edit window only if that card digest or fingerprint slot matches the signed-in account's saved hardware record. An unpaired card or finger does not authorize editing.

The PN532 sketch is a standalone reader test for a PN532 board only. It prints a generic card-presence event and intentionally discards the ID. It cannot be used for Bharat OneID enrollment. Only one sketch can control the ESP32 at a time.

## What is and is not connected

The Hardware Demo captures the card first, then enrolls a fingerprint. The server session keeps the card digest and fingerprint slot until signup creates a OneID row in the local database. Ordinary sign-in still uses the OneID number and password. Either a matching sensor slot or paired card digest can open the profile editor briefly after sign-in. All board-to-site messages travel through USB serial. LED color reports a local sensor result only; green does not mean that Keycloak or the website approved a login.

This is a learning integration, not secure account verification. The ESP32 does not cryptographically prove its identity to the server, so a browser or USB serial tool can imitate sensor messages. The RC522 does not authenticate a card and its UID can be cloned. Fingerprint matching stays inside the sensor and only the matched slot leaves it. A card tap or fingerprint match never automatically reveals a profile; the user must already be signed in.

This is an educational hardware demo, not a production identity or access-control device. Use invented project data only; do not enroll real users' fingerprints or cards.
