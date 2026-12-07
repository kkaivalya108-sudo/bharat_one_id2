CREATE TABLE audit_logs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    actor_ref VARCHAR(128) NOT NULL,
    action VARCHAR(120) NOT NULL,
    resource_type VARCHAR(120) NOT NULL,
    resource_ref VARCHAR(128),
    correlation_id UUID,
    outcome VARCHAR(32) NOT NULL,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb
);

CREATE INDEX idx_audit_logs_occurred_at ON audit_logs (occurred_at DESC);
CREATE INDEX idx_audit_logs_actor_ref ON audit_logs (actor_ref, occurred_at DESC);

-- oneid_migrator owns the table; oneid_app can append and read, but cannot rewrite history.
REVOKE ALL ON TABLE audit_logs FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT ON TABLE audit_logs TO oneid_app;
REVOKE ALL ON SEQUENCE audit_logs_id_seq FROM PUBLIC, oneid_app;
GRANT USAGE ON SEQUENCE audit_logs_id_seq TO oneid_app;
