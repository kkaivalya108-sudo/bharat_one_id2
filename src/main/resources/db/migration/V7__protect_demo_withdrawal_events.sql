CREATE UNIQUE INDEX uq_application_events_demo_withdrawn
    ON application_events (application_id)
    WHERE event_type = 'demo.application.withdrawn';

COMMENT ON INDEX uq_application_events_demo_withdrawn IS
    'A demo application can have at most one withdrawal event.';
