# V1 architecture decisions

## Decisions

1. **Modular monolith.** One deployable Spring Boot application and one PostgreSQL database keep the student project operable. Code is organized by business capability when those capabilities are added; modules communicate through public Java interfaces and do not reach into another module's persistence internals.
2. **Java 21, Spring Boot 3.5, PostgreSQL 17.** Java 21 is the LTS baseline available for development. Framework-managed dependency versions come from Spring Boot's Maven parent where possible.
3. **Flyway owns schema changes.** Every schema change is a forward-only, reviewed SQL migration. Hibernate is set to `validate`; it does not generate production schema changes.
4. **Three database identities.** `oneid_bootstrap` initializes the local container; `oneid_migrator` owns the schema and runs Flyway; `oneid_app` is used for normal application traffic. The application login cannot assume the migration role.
5. **Append-only audit permission boundary.** The migration role owns `audit_logs`; the runtime role receives only SELECT and INSERT. PostgreSQL denies runtime UPDATE/DELETE at the database boundary. This protects against use of the application credential, not a privileged DBA/superuser.
6. **UTC instants.** Persist event times as `TIMESTAMPTZ`; serialize and operate on instants in UTC.
7. **Health, request correlation, and protected metrics.** Actuator exposes health and info, with health detail hidden. Each request receives a safe UUID that is returned in `X-Correlation-ID` and included in application log lines. The read-only metrics endpoint requires the same API audience scope as the versioned API. The local provider-reliability page demonstrates Resilience4j around a simulator; distributed tracing and a real external provider remain later milestones.
8. **Local-only credentials.** Compose supports environment overrides, and `.env` is ignored by Git. The example values are explicitly unsuitable outside local development. PostgreSQL's init scripts run only for an empty data volume.
9. **OIDC authentication.** A local Keycloak service handles demo sign-in. Spring Security uses a browser session for the server-rendered page and a stateless bearer-token flow for APIs. API tokens are checked for signature, issuer, expiry, audience, and required scope. The application does not store login passwords.
10. **Fail closed for routes.** Health and info endpoints are public for local health checks. Current-user, activity, export, program-catalog, application, and read-only metrics routes require a valid access token with the API audience and scope; unknown API routes are denied.
11. **Minimal local account mapping.** On successful Keycloak sign-in, the app creates or reuses a `persons` row identified by an internal UUID and the issuer/subject pair. It does not copy email or other profile fields into PostgreSQL.
12. **Audit identity events.** A newly inserted `persons` row produces one `identity.account.created` event in the same database transaction. Each successful browser sign-in produces an `identity.sign-in.succeeded` event. Events use the internal account UUID and empty metadata; the request correlation UUID is included when available.
13. **Request correlation ID.** Every HTTP response gets a UUID in `X-Correlation-ID`. A valid UUID from the incoming request is preserved; malformed values are replaced. The value is request-scoped and is not an authentication credential.

## Package structure

The root package is `in.bharatoneid`. Capability packages include `identity`, `eligibility`, `applications`, `audit`, and `provider`. Each module should separate API/application/domain/persistence concerns as needed, rather than creating a project-wide layer with broad cross-module access. The provider module currently contains a boundary, Resilience4j policy, and an in-process simulator; it contains no real provider integration. Shared code belongs in a small `common` package only when it has stable cross-module meaning.

## Request flow (target)

```text
HTTP adapter -> application use case -> domain policy -> module-owned persistence port
                                           |
                                           +-> provider port -> Resilience4j boundary
```

The application has no real identity-proofing or eligibility policy. Its practice-only flow evaluates two fictional yes/no answers in memory against a versioned demo ruleset. The saved application freezes the ruleset UUID and demo outcome but not the answers. The flow does not contact an external service. A successful sign-in creates or reuses one minimal internal account row; `GET /api/v1/me` reads or creates that same row for a valid API token.

## Conceptual future data model

The future entity map and lifecycle notes are in [data-model.md](data-model.md). It is a planning ERD, not a claim that those tables are already implemented.

## Decisions before real identity data or live public-service workflows

- Approve identity proofing scope, minimum identifiers, retention/deletion, and legal/privacy review. Aadhaar or another government ID is not a default.
- Choose the production identity provider and approve its MFA, account recovery, and session policy. Local Keycloak is only for development.
- Define production secret provisioning and rotation; local `.env` values are not production secrets.
- Define staff roles and record-level permissions before a real review workflow. V1 has no staff approvals.
- Select and contract a real verification provider before sending identity data; V1 uses an in-process simulator only.
- Approve official eligibility criteria, priority/specificity conflict behavior, notifications, and consent/retention behavior before implementing these as real services.
