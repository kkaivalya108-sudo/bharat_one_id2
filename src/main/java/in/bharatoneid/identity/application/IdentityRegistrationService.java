package in.bharatoneid.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.bharatoneid.audit.application.AuditLogService;
import in.bharatoneid.identity.persistence.Person;
import in.bharatoneid.identity.persistence.PersonRepository;

@Service
public class IdentityRegistrationService {
    private final JdbcTemplate jdbc;
    private final PersonRepository people;
    private final KeycloakAccountProvisioner keycloak;
    private final OneIdProfileService profiles;
    private final AuditLogService audit;

    public IdentityRegistrationService(JdbcTemplate jdbc, PersonRepository people,
            KeycloakAccountProvisioner keycloak, OneIdProfileService profiles, AuditLogService audit) {
        this.jdbc = jdbc;
        this.people = people;
        this.keycloak = keycloak;
        this.profiles = profiles;
        this.audit = audit;
    }

    public int nextFingerprintSlot() {
        Integer slot = jdbc.queryForObject("SELECT nextval('oneid_fingerprint_slot_seq')", Integer.class);
        if (slot == null) throw new IllegalStateException("Could not reserve a fingerprint sensor slot.");
        return slot;
    }

    @Transactional(readOnly = true)
    public boolean isRfidDigestAvailable(String digest) {
        if (digest == null || !digest.matches("(?i)[0-9a-f]{64}")) return false;
        return !Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM oneid_hardware_credentials WHERE rfid_uid_sha256 = ?)
                """, Boolean.class, digest.toLowerCase()));
    }

    @Transactional(readOnly = true)
    public boolean hasHardwareForPerson(UUID personId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM oneid_hardware_credentials WHERE person_id = ?)",
                Boolean.class, personId));
    }

    @Transactional
    public void pairExistingAccount(UUID personId, int fingerprintSlot, String rfidUidDigest) {
        if (fingerprintSlot < 1 || fingerprintSlot > 127
                || rfidUidDigest == null || !rfidUidDigest.matches("(?i)[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Scan a card and enroll the assigned fingerprint before saving.");
        }
        jdbc.update("""
                INSERT INTO oneid_hardware_credentials (person_id, rfid_uid_sha256, fingerprint_slot)
                VALUES (?, ?, ?)
                """, personId, rfidUidDigest.toLowerCase(), fingerprintSlot);
    }

    @Transactional
    public String register(UUID personId, int fingerprintSlot, String rfidUidDigest,
            String displayName, String state, String gender, String birthDate, String demoPhone,
            String district, String language, String caste, String religion, String annualIncome,
            String password) {
        String oneIdNumber = "BOI-" + personId.toString().replace("-", "").toUpperCase();
        if (rfidUidDigest == null || !rfidUidDigest.matches("(?i)[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Scan the demo card again before creating this account.");
        }
        String keycloakSubject = keycloak.createAccount(oneIdNumber, displayName.strip(), password);
        try {
            Person person = new Person(personId, "http://localhost:8081/realms/bharat-oneid", keycloakSubject, Instant.now());
            people.saveAndFlush(person);
            profiles.update(personId, displayName, state, gender, birthDate, demoPhone, district, language,
                    caste, religion, annualIncome);
            jdbc.update("""
                    INSERT INTO oneid_hardware_credentials (person_id, rfid_uid_sha256, fingerprint_slot)
                    VALUES (?, ?, ?)
                    """, personId, rfidUidDigest.toLowerCase(), fingerprintSlot);
            audit.accountCreated(personId);
            return oneIdNumber;
        } catch (RuntimeException exception) {
            keycloak.deleteAccount(keycloakSubject);
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public boolean hasHardwareCredential(UUID personId, String factor, String credential) {
        if ("rfid".equals(factor)) {
            if (!validRfidUid(credential)) return false;
            String digest = digestRfidUid(credential);
            return Boolean.TRUE.equals(jdbc.queryForObject("""
                    SELECT EXISTS (SELECT 1 FROM oneid_hardware_credentials
                    WHERE person_id = ? AND rfid_uid_sha256 = ?)
                    """, Boolean.class, personId, digest));
        }
        if ("fingerprint".equals(factor)) {
            try {
                int slot = Integer.parseInt(credential);
                if (slot < 1 || slot > 127) return false;
                return Boolean.TRUE.equals(jdbc.queryForObject("""
                        SELECT EXISTS (SELECT 1 FROM oneid_hardware_credentials
                        WHERE person_id = ? AND fingerprint_slot = ?)
                        """, Boolean.class, personId, slot));
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    public static boolean validRfidUid(String value) {
        return value != null && value.matches("(?i)([0-9a-f]{8}|[0-9a-f]{14}|[0-9a-f]{20})");
    }

    public static String digestForSignup(String value) {
        return digestRfidUid(value);
    }

    private static String digestRfidUid(String value) {
        if (!validRfidUid(value)) throw new IllegalArgumentException("Tap an RC522-compatible demo card.");
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.toUpperCase().getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }
}
