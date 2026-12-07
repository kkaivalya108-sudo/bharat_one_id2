ALTER TABLE oneid_profiles
    ADD COLUMN practice_program_code VARCHAR(80);

ALTER TABLE oneid_profiles
    ADD CONSTRAINT ck_oneid_profiles_practice_program_code
        CHECK (practice_program_code IS NULL OR practice_program_code IN (
            'demo-education-support',
            'demo-learning-materials',
            'demo-community-skills'
        ));

COMMENT ON COLUMN oneid_profiles.practice_program_code IS
    'Selected fictional practice scenario used to evaluate the matching built-in demo programme.';
