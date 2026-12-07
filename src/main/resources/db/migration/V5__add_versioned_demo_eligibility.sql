CREATE TABLE eligibility_rulesets (
    id UUID PRIMARY KEY,
    program_id UUID NOT NULL REFERENCES programs(id),
    version INTEGER NOT NULL,
    description VARCHAR(300) NOT NULL,
    effective_from TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_eligibility_rulesets_program_version UNIQUE (program_id, version),
    CONSTRAINT chk_eligibility_rulesets_version CHECK (version > 0)
);

CREATE TABLE eligibility_conditions (
    id UUID PRIMARY KEY,
    ruleset_id UUID NOT NULL REFERENCES eligibility_rulesets(id),
    condition_key VARCHAR(80) NOT NULL,
    expected_value BOOLEAN NOT NULL,
    failure_code VARCHAR(80) NOT NULL,
    display_message VARCHAR(300) NOT NULL,
    sort_order INTEGER NOT NULL,
    CONSTRAINT uq_eligibility_conditions_ruleset_key UNIQUE (ruleset_id, condition_key),
    CONSTRAINT uq_eligibility_conditions_ruleset_order UNIQUE (ruleset_id, sort_order)
);

CREATE INDEX idx_eligibility_rulesets_program_effective
    ON eligibility_rulesets (program_id, effective_from DESC, version DESC);

INSERT INTO eligibility_rulesets (id, program_id, version, description, effective_from)
SELECT '15e11a5f-ef1d-4d67-925b-ece14785fdc4', id, 1,
       'Fictional learning ruleset; not an official eligibility policy.', now()
FROM programs
WHERE code = 'demo-education-support';

INSERT INTO eligibility_conditions (id, ruleset_id, condition_key, expected_value, failure_code, display_message, sort_order)
VALUES
    ('340585c4-312d-4f3d-9e71-4fc1b21a0781', '15e11a5f-ef1d-4d67-925b-ece14785fdc4',
     'currently_enrolled', TRUE, 'DEMO_NOT_ENROLLED', 'The fictional example expects the applicant to be enrolled in education.', 1),
    ('ecbfc909-45de-456b-a14c-98d94197192a', '15e11a5f-ef1d-4d67-925b-ece14785fdc4',
     'meets_demo_income_condition', TRUE, 'DEMO_CONDITION_NOT_MET', 'The fictional example condition was not met.', 2);

ALTER TABLE service_applications
    ADD COLUMN eligibility_ruleset_id UUID,
    ADD COLUMN eligibility_outcome VARCHAR(24);

UPDATE service_applications application
SET eligibility_ruleset_id = ruleset.id,
    eligibility_outcome = 'NOT_EVALUATED'
FROM eligibility_rulesets ruleset
WHERE ruleset.program_id = application.program_id
  AND ruleset.version = 1;

ALTER TABLE service_applications
    ALTER COLUMN eligibility_ruleset_id SET NOT NULL,
    ALTER COLUMN eligibility_outcome SET NOT NULL,
    ADD CONSTRAINT fk_service_applications_ruleset
        FOREIGN KEY (eligibility_ruleset_id) REFERENCES eligibility_rulesets(id),
    ADD CONSTRAINT chk_service_applications_eligibility_outcome
        CHECK (eligibility_outcome IN ('ELIGIBLE', 'NOT_ELIGIBLE', 'NOT_EVALUATED'));

COMMENT ON TABLE eligibility_rulesets IS 'Immutable, versioned fictional eligibility policies for the learning demo.';
COMMENT ON TABLE eligibility_conditions IS 'Boolean conditions belonging to an immutable eligibility ruleset.';
COMMENT ON COLUMN service_applications.eligibility_ruleset_id IS 'Ruleset version used when the application decision was made; frozen for this record.';
COMMENT ON COLUMN service_applications.eligibility_outcome IS 'Demo outcome only; does not represent an official eligibility decision.';

REVOKE ALL ON TABLE eligibility_rulesets, eligibility_conditions FROM PUBLIC, oneid_app;
GRANT SELECT ON TABLE eligibility_rulesets, eligibility_conditions TO oneid_app;
