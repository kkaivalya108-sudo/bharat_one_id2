ALTER TABLE oneid_profiles
    ADD COLUMN birth_date DATE,
    ADD COLUMN demo_phone VARCHAR(10) NOT NULL DEFAULT '',
    ADD COLUMN district VARCHAR(80) NOT NULL DEFAULT '',
    ADD COLUMN preferred_language VARCHAR(40) NOT NULL DEFAULT '',
    ADD COLUMN caste_category VARCHAR(16) NOT NULL DEFAULT 'NOT_SET',
    ADD COLUMN religion VARCHAR(16) NOT NULL DEFAULT 'NOT_SET',
    ADD COLUMN aadhaar_suffix VARCHAR(4) NOT NULL DEFAULT '',
    ADD COLUMN pan_suffix VARCHAR(4) NOT NULL DEFAULT '';

ALTER TABLE oneid_profiles
    ADD CONSTRAINT ck_oneid_profile_demo_phone_digits CHECK (demo_phone ~ '^[0-9]{0,10}$'),
    ADD CONSTRAINT ck_oneid_profile_aadhaar_suffix CHECK (aadhaar_suffix ~ '^[0-9]{0,4}$'),
    ADD CONSTRAINT ck_oneid_profile_pan_suffix CHECK (pan_suffix ~ '^[A-Z0-9]{0,4}$'),
    ADD CONSTRAINT ck_oneid_profile_caste_category CHECK (caste_category IN ('NOT_SET', 'GENERAL', 'OBC', 'SC', 'ST', 'OTHER')),
    ADD CONSTRAINT ck_oneid_profile_religion CHECK (religion IN ('NOT_SET', 'HINDU', 'MUSLIM', 'CHRISTIAN', 'SIKH', 'BUDDHIST', 'JAIN', 'OTHER'));

COMMENT ON COLUMN oneid_profiles.demo_phone IS 'Optional demo contact field; capped at 10 digits and intended only for made-up values.';
COMMENT ON COLUMN oneid_profiles.caste_category IS 'Optional demo category; never used for program eligibility.';
COMMENT ON COLUMN oneid_profiles.religion IS 'Optional demo category; never used for program eligibility.';
COMMENT ON COLUMN oneid_profiles.aadhaar_suffix IS 'Demo-only suffix, capped in application and database at four digits; never a full identifier.';
COMMENT ON COLUMN oneid_profiles.pan_suffix IS 'Demo-only suffix, capped in application and database at four characters; never a full identifier.';
COMMENT ON TABLE oneid_profiles IS 'User-managed local practice profile. Sensitive-category examples and short identifier suffixes are optional, capped, and must only contain made-up values.';
