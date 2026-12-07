CREATE TABLE service_applications (
    id UUID PRIMARY KEY,
    person_id UUID NOT NULL REFERENCES persons(id),
    program_id UUID NOT NULL REFERENCES programs(id),
    status VARCHAR(24) NOT NULL,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_service_applications_status CHECK (status IN ('SUBMITTED'))
);

CREATE INDEX idx_service_applications_person_submitted
    ON service_applications (person_id, submitted_at DESC);

CREATE TABLE application_events (
    id UUID PRIMARY KEY,
    application_id UUID NOT NULL REFERENCES service_applications(id),
    event_type VARCHAR(80) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_application_events_application_time
    ON application_events (application_id, occurred_at);

COMMENT ON TABLE service_applications IS 'Demo submissions only; contains internal references and no form or identity data.';
COMMENT ON TABLE application_events IS 'Append-only lifecycle events for service applications.';

REVOKE ALL ON TABLE service_applications FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT ON TABLE service_applications TO oneid_app;
REVOKE ALL ON TABLE application_events FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT ON TABLE application_events TO oneid_app;
