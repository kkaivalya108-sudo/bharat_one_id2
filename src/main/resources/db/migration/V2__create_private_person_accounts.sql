-- A private app-owned account record links a local OneID UUID to the trusted OIDC identity.
-- Do not add email, government identifiers, or profile documents to this table.
CREATE TABLE persons (
    id UUID PRIMARY KEY,
    identity_issuer VARCHAR(255) NOT NULL,
    identity_subject VARCHAR(255) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_persons_identity UNIQUE (identity_issuer, identity_subject)
);

COMMENT ON TABLE persons IS 'Minimal internal account references; no direct personal profile data.';

REVOKE ALL ON TABLE persons FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT ON TABLE persons TO oneid_app;
