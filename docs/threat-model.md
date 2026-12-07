# V1 security threat model

## Scope and assumptions

This is the security baseline for V1, not a completed security assessment. Browser pages use a Keycloak sign-in session; protected APIs validate bearer-token signature, issuer, audience, expiry, and scope. Account-owned application/activity/export routes derive the account from that authenticated identity. Staff roles are implemented for aggregate demo review and cannot view profile details. V1 stores a minimal local account mapping (internal UUID, issuer, and subject), audit events, and a user-managed profile in PostgreSQL. That profile includes optional demographic/contact examples and short Aadhaar/PAN suffix fields capped at four characters. Profile categories and suffixes are not shown to staff or used by current eligibility rules; practice application rows do not copy them. The hardware demo pairs an RFID UID digest and a fingerprint sensor slot with an account for a local edit check; RC522 UIDs are copyable and USB serial messages can be imitated, so these signals do not prove real identity and are not production authentication. The local Compose stack is for development only. Production deployment, privacy/legal review, deletion/retention design, encryption/key management, and security testing remain future work. Do not enter real personal information. See the [real-data readiness checklist](real-data-readiness.md).

## Assets

- Database credentials and migration authority
- Audit history and future identity/application records
- Availability and integrity of migration state
- Future provider credentials and citizen sessions

## Trust boundaries

```text
Developer machine -> Compose network -> Spring Boot runtime -> PostgreSQL
                                      \\-> Flyway migrator identity
PostgreSQL bootstrap/superuser is a separate, highly trusted admin boundary.
```

## Main threats and controls

| Threat | Current control | Remaining work |
|---|---|---|
| App credential used to rewrite/delete audit records | Separate object owner; explicit SELECT/INSERT only for `oneid_app` | Verify grants in integration/security tests; controlled admin access and backups |
| A later permission mistake or accidental SQL rewrites audit history or published demo rules | V10 database triggers reject UPDATE/DELETE on `audit_logs`, `eligibility_rulesets`, and `eligibility_conditions`; the app role still has no audit UPDATE/DELETE grant | A PostgreSQL superuser can disable triggers; administrators remain trusted; security tests should verify grants and trigger behavior |
| App credential escalates into migration owner | Separate logins; app is not a member of migrator role | Production credential provisioning/rotation and connection auditing |
| Secret committed to Git | `.env` ignored; local example only | Secret manager and rotation before any shared deployment |
| Schema drift or unsafe ORM DDL | Flyway versioned SQL; Hibernate `validate` | Migration review, restore testing, production rollout policy |
| Sensitive values leak through logs/audit metadata | The first audit event uses only an internal UUID and empty metadata; request correlation IDs are random UUIDs | Keep future event fields allowlisted; add redaction, retention and access review |
| Malicious or abusive API requests | Unknown routes are denied; demo route requires a validated JWT with the API audience and scope | Fine-grained user/record authorization, rate limiting, input validation and abuse monitoring before business APIs |
| Dependency or image compromise | Pinned major/minor image tag and managed Maven dependency versions | Automated dependency/image scanning, patch cadence, immutable production digests |
| Slow or unavailable verification provider causes requests to hang or invent a result | Local Resilience4j demo shows a bounded timeout/retry/circuit breaker and falls back to `PENDING_VERIFICATION`; no real provider is called | The simulator is not production integration; set provider contract, data minimization, credentials, and operational limits before connecting any real provider |
| DBA/superuser modifies audit rows | Not prevented; administrators are trusted | Restrict/admin audit, backups, external append-only archive or cryptographic evidence if threat model requires it |

## Security gate before real identity data or business workflows

Before handling real identity data: select and configure the production identity provider; approve recovery/MFA; design role and subject-level authorization; define data classification and minimization; specify encryption and key management; define retention/deletion and incident response; review applicable law with qualified counsel; add security tests for database privileges and access denials. Never use production identity records for development fixtures.
