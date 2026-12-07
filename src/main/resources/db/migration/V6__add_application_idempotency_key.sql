ALTER TABLE service_applications
    ADD COLUMN idempotency_key UUID;

UPDATE service_applications
SET idempotency_key = gen_random_uuid()
WHERE idempotency_key IS NULL;

ALTER TABLE service_applications
    ALTER COLUMN idempotency_key SET NOT NULL;

ALTER TABLE service_applications
    ADD CONSTRAINT uq_service_applications_person_idempotency
        UNIQUE (person_id, idempotency_key);

COMMENT ON COLUMN service_applications.idempotency_key IS
    'Unique request key per person; repeated submission requests return the original application.';
