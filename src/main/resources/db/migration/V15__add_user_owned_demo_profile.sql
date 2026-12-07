CREATE TABLE oneid_profiles (
    person_id UUID PRIMARY KEY REFERENCES persons(id),
    display_name VARCHAR(80) NOT NULL,
    state_or_territory VARCHAR(100) NOT NULL DEFAULT '',
    currently_enrolled BOOLEAN NOT NULL DEFAULT FALSE,
    meets_demo_income_condition BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0
);

COMMENT ON TABLE oneid_profiles IS
    'User-managed fictional profile answers for local demos; contains no government identifiers or source documents.';

REVOKE ALL ON TABLE oneid_profiles FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT, UPDATE ON TABLE oneid_profiles TO oneid_app;
