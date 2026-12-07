-- Keep only an irreversible digest of a demo RFID UID. Fingerprint templates
-- remain inside the attached sensor; this table stores its assigned slot only.
CREATE SEQUENCE oneid_fingerprint_slot_seq MINVALUE 1 MAXVALUE 127 NO CYCLE;

CREATE TABLE oneid_hardware_credentials (
    person_id UUID PRIMARY KEY REFERENCES persons(id),
    rfid_uid_sha256 CHAR(64) NOT NULL UNIQUE,
    fingerprint_slot SMALLINT NOT NULL UNIQUE CHECK (fingerprint_slot BETWEEN 1 AND 127),
    enrolled_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

COMMENT ON TABLE oneid_hardware_credentials IS
    'Local hardware demo pairing. Stores an RFID UID digest and a sensor template slot, never a fingerprint image/template.';

REVOKE ALL ON TABLE oneid_hardware_credentials FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT ON TABLE oneid_hardware_credentials TO oneid_app;
REVOKE ALL ON SEQUENCE oneid_fingerprint_slot_seq FROM PUBLIC;
GRANT USAGE, SELECT ON SEQUENCE oneid_fingerprint_slot_seq TO oneid_app;
