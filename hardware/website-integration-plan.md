# How hardware should connect to the website

This records the local USB demo flow and separates it from what would be required before physical hardware could protect a real account.

## Current USB demo connection

For a new account, `/hardware-demo` connects to the combined RC522/fingerprint sketch over USB serial. It verifies the firmware ID, requests one card scan first, displays the received UID, and stores only a SHA-256 digest in the signup session. After that it asks the sensor to enroll a fingerprint in a reserved sensor slot; the template stays inside the sensor and only the slot is stored in the session. `/signup` reuses these values and account creation inserts the account-to-card-digest/slot row. For existing signed-in accounts without a hardware row, `/profile/hardware?purpose=pair` uses the same capture sequence. After pairing, either a card digest match or fingerprint slot match can authorize a short profile-edit window.

The client enforces card-first order and the server rechecks the current session, challenge, factor value, and duplicate card digest before recording it. This remains an educational account-pairing demo, not secure authorization: local serial messages can be imitated and the RC522 only exposes a copyable public UID.

## The user experience you asked for

1. The new user enrolls the demo card and fingerprint in `/hardware-demo` before filling out signup.
2. The user taps the card first. The page shows the UID for comparison and the server session holds only its digest.
3. The user enrolls the fingerprint twice in the sensor. The server session holds the assigned sensor slot, not a biometric template.
4. Signup reuses both values; account creation persists the relationship to that new person.
5. Normal website sign-in remains username/password.
6. After sign-in, a matching card digest or sensor slot can grant the short demo edit window.
7. A real deployment still needs cryptographic credential proof, a trusted device identity, fresh server challenges, replay protection, explicit consent and reviewed recovery.

## Why the current sketches cannot do this yet

The combined ESP32 sketch sends structured events and accepts commands over USB serial. It has no device certificate or signed server challenge. Anyone who can send a fake serial message could imitate a local sensor result. Therefore its green LED means **the fingerprint module enrolled or found a local match**, not **Bharat OneID approved an account action**.

The RC522 reads and reports a card UID, but does not authenticate the card. A basic RFID UID is often readable and copyable. The demo compares a digest to deny different UIDs, but a cloned UID can match; this is not a production security boundary.

## Safe integration shape

```mermaid
sequenceDiagram
    actor User
    participant Browser as Bharat OneID website
    participant Server as Bharat OneID server
    participant Device as Paired ESP32
    participant Sensor as Fingerprint sensor
    participant Card as Secure NFC credential

    User->>Browser: Sign in with existing account
    Browser->>Server: Request one-time device pairing challenge
    Server-->>Browser: Short-lived pairing code
    User->>Device: Approve pairing and enroll locally
    Device->>Sensor: Store/compare template inside sensor
    Device->>Card: Verify a fresh cryptographic challenge
    Device->>Server: Prove device identity and answer one-time challenge
    Server->>Server: Bind device to signed-in account
    Note over Browser,Server: Ordinary future sign-in still uses username/password
    User->>Browser: Request protected profile edit
    Browser->>Server: Ask for an additional hardware check
    Server-->>Device: Fresh, expiring challenge for this edit
    Device->>Sensor: Match finger locally OR
    Device->>Card: Verify secure card proof
    Device->>Server: Return signed result for this challenge
    Server-->>Browser: Allow or deny the edit
```

The diagram is a teaching picture. The server must issue a different, expiring random challenge for each action, verify a cryptographic device signature, prevent replay of old answers, and allow only the action the user just approved. It should fail closed (deny the edit) when the device is offline or cannot be verified. The LEDs should show the **server-verified result** in an integrated version; the current sketch only reports the local sensor result.

## Hardware/security choices before integration

- Use a secure NFC card/credential that supports challenge-response; do not use a static UID as authentication.
- Keep fingerprint matching and templates inside a suitable sensor or secure local authenticator. Do not upload images/templates to the server.
- Protect device keys with a secure element or appropriate ESP32 secure boot/flash encryption configuration before production use.
- Use authenticated encrypted communication (TLS), per-device credentials, short-lived one-time challenges, replay protection, and revocation when a device/card is lost.
- Require the normal signed-in user session as well as the optional hardware proof before editing profile data. A tap should not disclose profile fields or automatically fetch documents.
- Record only the minimum security event needed for auditing. Never log card UIDs, fingerprints, device secrets, or profile contents.
- Keep a safe account-recovery route if the sensor or card is lost. A hardware factor must not permanently lock someone out of their demo account.

## Suggested order for the next implementation work

1. Complete the local bench test using the combined sketch and invented/demo data only.
2. Pick the exact ESP32 board, RC522 board, fingerprint sensor model, and compatible card type. Confirm their voltage levels and manuals.
3. Design account pairing and device challenge endpoints in Spring Boot before adding Wi-Fi/network code to the device.
4. Add a signed-in setup screen that clearly explains enrollment and allows cancellation.
5. Implement the server's challenge lifecycle, device-key verification, revocation, audit records, and recovery before allowing profile edits.
6. Connect the firmware over authenticated TLS and test wrong finger, wrong card, old challenge, lost network, revoked device, and repeated request cases.

The current local demo is not approved for real biometric or identity data. Use fictional/test accounts and never enroll another person's fingerprint without informed permission.
