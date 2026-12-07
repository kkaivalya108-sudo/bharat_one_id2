ALTER TABLE oneid_profiles
    ADD COLUMN annual_household_income BIGINT;
ALTER TABLE oneid_profiles
    DROP COLUMN aadhaar_suffix,
    DROP COLUMN pan_suffix;

ALTER TABLE oneid_profiles
    ADD CONSTRAINT ck_oneid_profiles_annual_income CHECK (annual_household_income IS NULL OR annual_household_income BETWEEN 0 AND 1000000000);

CREATE TABLE oneid_documents (
    id UUID PRIMARY KEY,
    person_id UUID NOT NULL REFERENCES persons(id),
    category VARCHAR(32) NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    mime_type VARCHAR(32) NOT NULL,
    image_bytes BYTEA NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_oneid_documents_category CHECK (category IN ('IDENTITY_CARD', 'TAX_CARD', 'CASTE_CERTIFICATE', 'INCOME_CERTIFICATE', 'OTHER')),
    CONSTRAINT ck_oneid_documents_image_type CHECK (mime_type IN ('image/png', 'image/jpeg')),
    CONSTRAINT ck_oneid_documents_image_size CHECK (octet_length(image_bytes) BETWEEN 1 AND 5242880)
);

CREATE INDEX idx_oneid_documents_person_category ON oneid_documents(person_id, category, uploaded_at DESC);
COMMENT ON TABLE oneid_documents IS 'Private user-owned sample image uploads. Only generated sample images belong here.';

CREATE TABLE program_criteria (
    program_id UUID NOT NULL REFERENCES programs(id),
    min_age_years SMALLINT,
    max_annual_income BIGINT,
    required_caste_category VARCHAR(16),
    required_document_category VARCHAR(32),
    criteria_summary VARCHAR(1000) NOT NULL,
    source_name VARCHAR(120) NOT NULL DEFAULT 'Admin entered',
    source_url VARCHAR(1000) NOT NULL DEFAULT '',
    version INTEGER NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_program_criteria_age CHECK (min_age_years IS NULL OR min_age_years BETWEEN 0 AND 120),
    CONSTRAINT ck_program_criteria_income CHECK (max_annual_income IS NULL OR max_annual_income >= 0),
    CONSTRAINT ck_program_criteria_category CHECK (required_caste_category IS NULL OR required_caste_category IN ('GENERAL', 'OBC', 'SC', 'ST', 'OTHER')),
    CONSTRAINT ck_program_criteria_document CHECK (required_document_category IS NULL OR required_document_category IN ('IDENTITY_CARD', 'TAX_CARD', 'CASTE_CERTIFICATE', 'INCOME_CERTIFICATE', 'OTHER')),
    CONSTRAINT ck_program_criteria_version CHECK (version >= 0),
    PRIMARY KEY (program_id, version)
);

ALTER TABLE programs ADD COLUMN criteria_version INTEGER NOT NULL DEFAULT 0;
ALTER TABLE service_applications ADD COLUMN program_criteria_version INTEGER NOT NULL DEFAULT 0;
INSERT INTO program_criteria (program_id, criteria_summary, source_name, version)
    SELECT id, 'Eligibility is checked using the current OneID practice answers and program rules.', 'Student demo rules', 0 FROM programs;
ALTER TABLE service_applications
    ADD CONSTRAINT fk_service_applications_program_criteria
        FOREIGN KEY (program_id, program_criteria_version) REFERENCES program_criteria(program_id, version);

COMMENT ON TABLE program_criteria IS 'Admin-entered demo criteria shown before application; source and version are retained for clarity.';

REVOKE ALL ON TABLE oneid_documents, program_criteria FROM PUBLIC, oneid_app;
GRANT SELECT, INSERT, DELETE ON TABLE oneid_documents TO oneid_app;
GRANT SELECT, INSERT ON TABLE program_criteria TO oneid_app;
GRANT INSERT ON TABLE programs TO oneid_app;
GRANT INSERT ON TABLE eligibility_rulesets, eligibility_conditions TO oneid_app;
