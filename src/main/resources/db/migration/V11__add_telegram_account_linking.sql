CREATE TABLE telegram_link_codes (
    code_hash VARCHAR(64) PRIMARY KEY,
    person_id UUID NOT NULL REFERENCES persons(id),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ
);

CREATE INDEX idx_telegram_link_codes_person ON telegram_link_codes(person_id);

CREATE TABLE telegram_accounts (
    person_id UUID PRIMARY KEY REFERENCES persons(id),
    telegram_chat_id VARCHAR(32) NOT NULL UNIQUE,
    linked_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE telegram_notification_preferences (
    person_id UUID PRIMARY KEY REFERENCES persons(id),
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    granted_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE telegram_bot_state (
    state_key VARCHAR(80) PRIMARY KEY,
    state_value VARCHAR(200) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE telegram_notification_outbox (
    id UUID PRIMARY KEY,
    person_id UUID NOT NULL REFERENCES persons(id),
    application_id UUID NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'FAILED')),
    attempts SMALLINT NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    available_at TIMESTAMPTZ NOT NULL,
    lease_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    sent_at TIMESTAMPTZ,
    CONSTRAINT uq_telegram_notification_event UNIQUE (person_id, application_id, event_type)
);

CREATE INDEX idx_telegram_notification_pending
    ON telegram_notification_outbox(status, available_at, created_at);

REVOKE ALL ON TABLE telegram_link_codes, telegram_accounts, telegram_notification_preferences, telegram_bot_state, telegram_notification_outbox FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE telegram_link_codes, telegram_accounts, telegram_notification_preferences, telegram_bot_state, telegram_notification_outbox TO oneid_app;
