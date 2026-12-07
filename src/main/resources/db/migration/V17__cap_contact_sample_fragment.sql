ALTER TABLE oneid_profiles
    DROP CONSTRAINT ck_oneid_profile_demo_phone_digits,
    ALTER COLUMN demo_phone TYPE VARCHAR(4);

ALTER TABLE oneid_profiles
    ADD CONSTRAINT ck_oneid_profile_demo_phone_digits CHECK (demo_phone ~ '^[0-9]{0,4}$');

COMMENT ON COLUMN oneid_profiles.demo_phone IS 'Optional contact sample fragment capped at four digits; not a complete phone number.';
COMMENT ON TABLE oneid_profiles IS 'User-managed local practice profile. Sensitive-category examples and short identifier suffixes are optional, capped, and must only contain made-up values.';
