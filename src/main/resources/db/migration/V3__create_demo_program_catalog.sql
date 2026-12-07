CREATE TABLE programs (
    id UUID PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    summary VARCHAR(1000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_programs_status CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE'))
);

COMMENT ON TABLE programs IS 'Small demo catalog; program records contain public descriptions only.';

INSERT INTO programs (id, code, name, summary, status)
VALUES (
    'f04c2567-9dfd-4f70-99da-686aa1e7a303',
    'demo-education-support',
    'Demo Education Support Program',
    'A fictional example used to learn the Bharat OneID program catalog. It is not an official benefit and has no real eligibility rules.',
    'ACTIVE'
);

-- The app can show catalog entries but cannot change this reference data.
REVOKE ALL ON TABLE programs FROM PUBLIC, oneid_app;
GRANT SELECT ON TABLE programs TO oneid_app;
