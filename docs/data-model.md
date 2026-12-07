# Data model and migration strategy

## Implemented so far

`audit_logs` is the only application table created by Flyway V1. It records an event time, pseudonymous actor/resource references, action, outcome, correlation UUID, and JSONB metadata. Indexes support time-ordered and actor-scoped investigation. The metadata field must be populated only with an allowlist and must not hold secrets or raw identity attributes.

`persons` is added by Flyway V2 as a minimal internal account mapping. It contains a random internal UUID, the trusted identity provider issuer and subject, and a creation time. A unique constraint on issuer plus subject prevents the same external account from receiving multiple internal records. It contains no email, government identifier, address, or identity-document data. The runtime role can read and insert rows but cannot update or delete them.

The runtime database identity may read and append audit rows. It cannot update or delete them. The migration owner owns this table. PostgreSQL administrators remain trusted and outside this permission boundary.

`programs` is added by Flyway V3 as a read-only catalog. It holds public program codes, names, summaries, and a small status value. The migration adds one clearly fictional learning example. The app role has SELECT only; changing catalog entries requires a reviewed migration for now. No citizen data or eligibility rules are stored here.

`service_applications` and `application_events` are added by Flyway V4 for a practice-only submission flow. A service application contains only an internal person UUID, a program UUID, the demo status, a submission timestamp, and a JPA version number. It contains no form fields, identity credentials, or eligibility decision. The app role may SELECT and INSERT these rows; it cannot rewrite or delete submissions or events. Each demo submission also adds a minimal append-only `audit_logs` event.

`eligibility_rulesets` and `eligibility_conditions` are added by Flyway V5. Version 1 has two fictional boolean conditions for the sample program. `service_applications` now also stores the immutable ruleset UUID and the demo outcome. Existing demo submissions are backfilled as `NOT_EVALUATED`; new submissions are evaluated against the latest effective version and freeze that version's UUID. The answers are used in memory and are not stored. The app database role may SELECT the rules but cannot change them.

Flyway V6 adds a random `idempotency_key` to each `service_applications` row and a unique constraint on `(person_id, idempotency_key)`. When a browser retries the same submission, the app returns the matching original record without adding another application, event, or audit entry. Existing records receive unique keys during migration. This key is a retry-safety mechanism, not a credential or secret.

Flyway V7 adds a partial unique index that permits at most one `demo.application.withdrawn` event per application. The account owner can append this event from the browser. The app derives the displayed status as `WITHDRAWN` when that event exists; otherwise it shows the stored initial `SUBMITTED` status. The original application row remains unchanged, and repeated withdrawal requests are safe. This demo has no staff review, approval, or rejection workflow.

Flyway V8 adds two more fictional catalog entries and an immutable version 1 ruleset for each. Flyway V9 publishes version 2 for the community-skills example with the same two fictional answer keys used by the shared practice form; version 1 remains unchanged. Program search matches the name or summary of active catalog rows; search text is not saved.

Flyway V10 adds database triggers that reject UPDATE and DELETE on `audit_logs`, `eligibility_rulesets`, and `eligibility_conditions`. The application role still has no UPDATE/DELETE grant on `audit_logs`; the trigger is a second guard in case a later permission change accidentally grants one. Published demo rules must be changed by inserting a new ruleset version and its conditions, not by editing an old version. A database superuser can disable triggers, so database administrators remain trusted.

## Relationship sketch: implemented and planned

```mermaid
erDiagram
    PERSON ||--o{ IDENTITY_CREDENTIAL : proves
    PERSON ||--o{ SERVICE_APPLICATION : submits
    PROGRAM ||--o{ ELIGIBILITY_RULESET : versions
    PROGRAM ||--o{ SERVICE_APPLICATION : receives
    ELIGIBILITY_RULESET ||--o{ SERVICE_APPLICATION : frozen_at_submission
    SERVICE_APPLICATION ||--o{ APPLICATION_EVENT : records
    PERSON ||--o{ AUDIT_LOG : actor_reference
```

This is a domain sketch only. Before implementing it, decide retention/deletion policy, identity proofing, encryption/key management, and whether the platform stores any directly identifying data. Prefer opaque internal identifiers and references to an approved identity provider over copying source identity documents into this application.

## Migration rules

- Use monotonically increasing names such as `V2__add_identity_foundation.sql`; never edit a migration that has reached a shared environment.
- Keep each migration narrow and review its locking, backfill, rollback/recovery, and permission implications.
- Schema/table/sequence owners are `oneid_migrator`; runtime objects are accessed through explicit grants.
- Grant runtime access per object. Future migrations must preserve the special audit restriction even though ordinary tables may receive broader default runtime grants.
- Use expand-and-contract changes when an application rollout can overlap schema versions.
- Keep seed/reference data separate from schema migrations when it changes independently.
- Take and restore-test backups before production migrations; the local Compose volume is not a backup.

## Current and planned table sketch

| Table | Purpose | Key relationship | Status and sensitive-data note |
|---|---|---|---|
| `persons` | Internal account mapping | one-to-many credentials and applications | Implemented in V2; opaque UUID plus issuer/subject only |
| `identity_credentials` | Verified credential references/status | belongs to person | Planned; store provider references, not document images by default |
| `programs` | Service/benefit catalog | one-to-many rulesets and applications | Implemented in V3 as public metadata with fictional demo data |
| `eligibility_rulesets` | Immutable, versioned policy inputs | belongs to program | Implemented in V5 with a fictional version 1 policy; runtime role can read only |
| `eligibility_conditions` | Individual rules within a ruleset | belongs to ruleset | Implemented in V5 with two fictional boolean conditions |
| `service_applications` | Demo submission record | person, program, frozen ruleset | Implemented in V4–V6; stores demo outcome/version and retry key, no answers or personal form data |
| `application_events` | Application lifecycle history | belongs to application | Implemented in V4 and extended in V7; append-only submission/withdrawal events; avoid duplicating identity data |
| `audit_logs` | Security/business audit event stream | actor/resource opaque references | Implemented in V1; append-only for runtime DB role |
