INSERT INTO eligibility_rulesets (id, program_id, version, description, effective_from)
VALUES ('90d71fb5-3cc5-4107-8a6c-5a2e1a1b0803', '3c84b2e0-ea57-4e63-8a87-5dd5c338e802', 2,
        'Fictional community-skills rules version 2; not an official eligibility policy.', now());

INSERT INTO eligibility_conditions
    (id, ruleset_id, condition_key, expected_value, failure_code, display_message, sort_order)
VALUES
    ('ea3c9701-9b60-4b72-913d-114c1a7e0804', '90d71fb5-3cc5-4107-8a6c-5a2e1a1b0803',
     'currently_enrolled', TRUE, 'DEMO_SKILLS_NOT_ENROLLED',
     'The fictional example expects the applicant to be enrolled in a learning activity.', 1),
    ('ea3c9701-9b60-4b72-913d-114c1a7e0805', '90d71fb5-3cc5-4107-8a6c-5a2e1a1b0803',
     'meets_demo_income_condition', TRUE, 'DEMO_SKILLS_CONDITION_NOT_MET',
     'The fictional community-skills example condition was not met.', 2);
