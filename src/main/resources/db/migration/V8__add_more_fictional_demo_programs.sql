INSERT INTO programs (id, code, name, summary, status)
VALUES
    ('3c84b2e0-ea57-4e63-8a87-5dd5c338e801', 'demo-learning-materials',
     'Demo Learning Materials Program',
     'A fictional practice example for learning how multiple program rules are versioned. It is not an official service.',
     'ACTIVE'),
    ('3c84b2e0-ea57-4e63-8a87-5dd5c338e802', 'demo-community-skills',
     'Demo Community Skills Program',
     'A fictional practice example for exploring a community learning program. It is not an official service.',
     'ACTIVE');

INSERT INTO eligibility_rulesets (id, program_id, version, description, effective_from)
VALUES
    ('90d71fb5-3cc5-4107-8a6c-5a2e1a1b0801', '3c84b2e0-ea57-4e63-8a87-5dd5c338e801', 1,
     'Fictional learning-materials rules; not an official eligibility policy.', now()),
    ('90d71fb5-3cc5-4107-8a6c-5a2e1a1b0802', '3c84b2e0-ea57-4e63-8a87-5dd5c338e802', 1,
     'Fictional community-skills rules; not an official eligibility policy.', now());

INSERT INTO eligibility_conditions
    (id, ruleset_id, condition_key, expected_value, failure_code, display_message, sort_order)
VALUES
    ('ea3c9701-9b60-4b72-913d-114c1a7e0801', '90d71fb5-3cc5-4107-8a6c-5a2e1a1b0801',
     'currently_enrolled', TRUE, 'DEMO_MATERIALS_NOT_ENROLLED',
     'The fictional example expects the applicant to be enrolled in education.', 1),
    ('ea3c9701-9b60-4b72-913d-114c1a7e0802', '90d71fb5-3cc5-4107-8a6c-5a2e1a1b0801',
     'meets_demo_income_condition', TRUE, 'DEMO_MATERIALS_CONDITION_NOT_MET',
     'The fictional learning-materials example condition was not met.', 2),
    ('ea3c9701-9b60-4b72-913d-114c1a7e0803', '90d71fb5-3cc5-4107-8a6c-5a2e1a1b0802',
     'currently_enrolled', TRUE, 'DEMO_SKILLS_NOT_ENROLLED',
     'The fictional example expects the applicant to be enrolled in a learning activity.', 1);
