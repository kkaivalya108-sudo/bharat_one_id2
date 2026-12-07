CREATE TABLE application_status_events (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES service_applications(id),
    actor_person_id UUID NOT NULL REFERENCES persons(id),
    from_status VARCHAR(24) NOT NULL CHECK (from_status IN ('SUBMITTED', 'NEEDS_INFORMATION')),
    to_status VARCHAR(24) NOT NULL,
    reason_code VARCHAR(80) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_application_status_transition CHECK (from_status <> to_status)
);

ALTER TABLE application_status_events
    ADD CONSTRAINT ck_application_status_events_to_status
    CHECK (to_status IN ('NEEDS_INFORMATION', 'APPROVED', 'DECLINED'));

CREATE INDEX idx_application_status_events_latest
    ON application_status_events(application_id, occurred_at DESC, id DESC);

CREATE TRIGGER application_status_events_reject_mutation
    BEFORE UPDATE OR DELETE ON application_status_events
    FOR EACH ROW EXECUTE FUNCTION reject_immutable_record_change();

REVOKE ALL ON TABLE application_status_events FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT ON TABLE application_status_events TO oneid_app;
