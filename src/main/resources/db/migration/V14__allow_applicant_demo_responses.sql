ALTER TABLE application_status_events
    DROP CONSTRAINT ck_application_status_events_to_status;

ALTER TABLE application_status_events
    ADD CONSTRAINT ck_application_status_events_to_status
    CHECK (to_status IN ('SUBMITTED', 'NEEDS_INFORMATION', 'APPROVED', 'DECLINED'));

COMMENT ON TABLE application_status_events IS
    'Append-only demo review history, including applicant confirmation after a request for information.';
