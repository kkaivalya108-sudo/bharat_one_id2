ALTER TABLE oneid_profiles
    ADD COLUMN gender VARCHAR(20);

ALTER TABLE oneid_profiles
    ADD CONSTRAINT ck_oneid_profiles_gender
        CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'TRANSGENDER'));

ALTER TABLE oneid_profiles
    DROP CONSTRAINT IF EXISTS ck_oneid_profiles_practice_program_code,
    DROP COLUMN IF EXISTS practice_program_code;

ALTER TABLE oneid_profiles
    DROP COLUMN currently_enrolled,
    DROP COLUMN meets_demo_income_condition;

ALTER TABLE program_criteria
    ADD COLUMN eligible_state_or_territory VARCHAR(100);

ALTER TABLE program_criteria
    ADD CONSTRAINT ck_program_criteria_state_length
        CHECK (eligible_state_or_territory IS NULL OR length(eligible_state_or_territory) <= 100);

UPDATE programs
SET status = 'INACTIVE'
WHERE code IN ('demo-education-support', 'demo-learning-materials', 'demo-community-skills');

INSERT INTO programs (id, code, name, summary, status, criteria_version, created_at) VALUES
    ('619c811a-61aa-42e8-a331-2e55b97523dc', 'maharashtra-punjabrao-hostel-allowance',
     'Dr. Punjabrao Deshmukh Vasatigruh Nirvah Bhatta Yojna',
     'A preliminary profile match for the Maharashtra hostel maintenance allowance. Course, admission, hostel and other official conditions still apply.',
     'ACTIVE', 1, now()),
    ('c97a65cf-4340-4954-9b79-557c36eeef2b', 'maharashtra-rajarshi-shahu-fee-scholarship',
     'Rajarshi Chhatrapati Shahu Maharaj Shikshan Shulk Shishyavrutti Yojna',
     'A preliminary profile match for the Maharashtra open-category fee scholarship. Course, admission, domicile and other official conditions still apply.',
     'ACTIVE', 1, now()),
    ('a5a42e82-7ee4-4945-b87c-77280baae206', 'maharashtra-post-matric-obc-scholarship',
     'Post Matric Scholarship to OBC Students',
     'A preliminary profile match for the Maharashtra OBC post-matric scholarship. Study, admission and other official conditions still apply.',
     'ACTIVE', 1, now()),
    ('2f5b822b-9374-4971-aed7-ed9a32e038ca', 'maharashtra-post-matric-sc-scholarship',
     'Government of India Post-Matric Scholarship for SC Students',
     'A preliminary profile match for the Maharashtra SC post-matric scholarship. Post-matric study and additional official conditions still apply.',
     'ACTIVE', 1, now()),
    ('0d7c7ea1-548b-4f57-9e25-30c548fa2ea6', 'gujarat-mukhyamantri-yuva-swavalamban',
     'Mukhyamantri Yuva Swavalamban Yojana',
     'A preliminary profile match for Gujarat MYSY. Academic marks, course and other official conditions still apply.',
     'ACTIVE', 1, now());

INSERT INTO program_criteria
    (program_id, eligible_state_or_territory, max_annual_income, required_caste_category,
     criteria_summary, source_name, source_url, version, updated_at)
VALUES
    ('619c811a-61aa-42e8-a331-2e55b97523dc', 'Maharashtra', 800000, 'GENERAL',
     'Profile pre-screen: Maharashtra; Open/General category; annual family income up to ₹8,00,000. Official scheme also checks course/admission, domicile, hostel, attendance and other requirements.',
     'MahaDBT — Dr. Punjabrao Deshmukh (DTE)',
     'https://mahadbt.maharashtra.gov.in/SchemeData/SchemeData?str=E9DDFA703C38E51AEB31D461DD8183B67F07C60D4AAAA2026FB7F4DCFD673D35', 1, now()),
    ('c97a65cf-4340-4954-9b79-557c36eeef2b', 'Maharashtra', 800000, 'GENERAL',
     'Profile pre-screen: Maharashtra; Open/General category; annual family income up to ₹8,00,000. Official scheme also checks course/admission through CAP, domicile and other requirements.',
     'MahaDBT — Rajarshi Chhatrapati Shahu Maharaj (DTE)',
     'https://mahadbt.maharashtra.gov.in/SchemeData/SchemeData?str=E9DDFA703C38E51A7F4D327BDEB7125DE0BA4AE1C51180C272281017EBEF6F7C', 1, now()),
    ('a5a42e82-7ee4-4945-b87c-77280baae206', 'Maharashtra', 250000, 'OBC',
     'Profile pre-screen: Maharashtra; OBC category; annual family income up to ₹2,50,000. Official scheme also requires post-matric study and additional conditions.',
     'MahaDBT — Post Matric Scholarship to OBC Students',
     'https://mahadbt.maharashtra.gov.in/SchemeData/SchemeData?str=E9DDFA703C38E51AB02E984835E89FEFDB316E301CE6A991F41C5D42B01A7D7E', 1, now()),
    ('2f5b822b-9374-4971-aed7-ed9a32e038ca', 'Maharashtra', 250000, 'SC',
     'Profile pre-screen: Maharashtra; SC category; annual family income up to ₹2,50,000. Official scheme also requires post-matric study and additional conditions.',
     'MahaDBT — Government of India Post-Matric Scholarship',
     'https://mahadbt.maharashtra.gov.in/SchemeData/SchemeData?str=E9DDFA703C38E51ACE99921E698B1EE85995B38445F14746E1B0DD7E66FFF88B', 1, now()),
    ('0d7c7ea1-548b-4f57-9e25-30c548fa2ea6', 'Gujarat', 600000, 'GENERAL',
     'Profile pre-screen: Gujarat; Open/General category; annual family income up to ₹6,00,000. Official MYSY also checks qualifying marks and course/admission conditions.',
     'Government of Gujarat — MYSY FAQ',
     'https://mysy.guj.nic.in/Noticeboard/FAQs.pdf', 1, now());

INSERT INTO eligibility_rulesets (id, program_id, version, description, effective_from) VALUES
    ('d2e786c7-9989-4eb6-b6a1-0392268de400', '619c811a-61aa-42e8-a331-2e55b97523dc', 1, 'Profile pre-screen only; official conditions must be checked.', now()),
    ('3cf1a964-f142-4de8-a0b1-813bde4a2436', 'c97a65cf-4340-4954-9b79-557c36eeef2b', 1, 'Profile pre-screen only; official conditions must be checked.', now()),
    ('4151a495-4aab-4141-9a02-d9cfce9c82eb', 'a5a42e82-7ee4-4945-b87c-77280baae206', 1, 'Profile pre-screen only; official conditions must be checked.', now()),
    ('463ae933-23c3-4e98-b41d-77950612558f', '2f5b822b-9374-4971-aed7-ed9a32e038ca', 1, 'Profile pre-screen only; official conditions must be checked.', now()),
    ('ecbbd6af-46d6-4763-a94b-fe55efebc9bd', '0d7c7ea1-548b-4f57-9e25-30c548fa2ea6', 1, 'Profile pre-screen only; official conditions must be checked.', now());
