CREATE TABLE registration_appointment_slots (
    slot_code VARCHAR(12) PRIMARY KEY,
    center_name VARCHAR(160) NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity BETWEEN 1 AND 100),
    booking_open BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_appointment_slot_center_time UNIQUE (center_name, starts_at)
);

CREATE TABLE registration_appointments (
    id UUID PRIMARY KEY,
    slot_code VARCHAR(12) NOT NULL REFERENCES registration_appointment_slots(slot_code),
    booking_reference VARCHAR(16) NOT NULL UNIQUE,
    telegram_chat_id VARCHAR(32),
    status VARCHAR(16) NOT NULL CHECK (status IN ('BOOKED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_appointment_contact_retention CHECK
        ((status = 'BOOKED' AND telegram_chat_id IS NOT NULL) OR (status = 'CANCELLED' AND telegram_chat_id IS NULL))
);

CREATE UNIQUE INDEX uq_appointment_one_active_booking_per_chat
    ON registration_appointments(telegram_chat_id) WHERE status = 'BOOKED';
CREATE INDEX idx_appointment_bookings_slot_status
    ON registration_appointments(slot_code, status);
CREATE INDEX idx_appointment_expiration
    ON registration_appointments(expires_at);

-- Seed fictional slots for the local demo; these are not real enrollment centers.
INSERT INTO registration_appointment_slots (slot_code, center_name, starts_at, capacity)
SELECT 'D' || lpad(day_number::text, 2, '0') || time_code,
       'Sample OneID registration desk (fictional)',
       (date_trunc('day', now() AT TIME ZONE 'Asia/Kolkata')
           + day_number * interval '1 day' + hour_offset) AT TIME ZONE 'Asia/Kolkata',
       5
FROM generate_series(1, 14) AS days(day_number)
CROSS JOIN (VALUES ('A', interval '10 hours'), ('B', interval '14 hours')) AS times(time_code, hour_offset);

REVOKE ALL ON TABLE registration_appointment_slots, registration_appointments FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE registration_appointment_slots, registration_appointments TO oneid_app;
