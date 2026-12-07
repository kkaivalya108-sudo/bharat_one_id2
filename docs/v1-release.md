# Bharat OneID V1

## What V1 is

V1 is a complete, local student demonstration of the Bharat OneID idea. It shows privacy-conscious sign-in, a fictional service catalog, practice eligibility evaluation, application history, and supporting engineering controls. It is a single Spring Boot modular monolith with PostgreSQL and a local Keycloak identity provider.

V1 is not a government service, a production identity platform, or a real eligibility decision system. Do not enter real citizen identity, government numbers, documents, benefit applications, or answers.

## A complete demonstration path

1. Start the local Docker Compose services and sign in using the fictional Keycloak user described in the README.
2. Browse or search the fictional programs.
3. Open **OneID profile**, enter invented sample details and answers, and save the profile.
4. Open a program, confirm it is a practice flow, and create a practice application using the saved sample answers.
5. View the saved record. It shows the fictional result and exact ruleset version used; the application record does not copy the answers.
6. If using the staff demo account, review the record and request information, approve, or decline it. The citizen can confirm that they reviewed a request for information.
7. Browse the account's applications, filter them, and optionally withdraw an open practice record. The original record stays in history.
8. Review account activity, download the account's minimized JSON export, or open the provider-reliability simulation.

## Included in V1

- Local OpenID Connect sign-in through Keycloak. Bharat OneID stores a random internal account UUID and the issuer/subject pair, plus a user-owned fictional profile; it does not store the password or profile email.
- Three fictional catalog entries with search.
- A practice application journey using fictional profile answers, a frozen ruleset version, pagination, status filters, idempotent submission retries, and append-only lifecycle history.
- A separate staff role, aggregate-only dashboard, fictional review decisions, applicant response flow, and append-only decision history.
- A PostgreSQL runtime role separate from the Flyway migration owner. The runtime role cannot UPDATE or DELETE audit history. V10 adds triggers that also reject edits/deletions to audit history and published fictional rules.
- Safe account activity, a minimized account-data JSON download, and append-only export activity.
- A local Resilience4j demonstration for simulated success, failure, timeout, retries, circuit-breaker behavior, and a `PENDING_VERIFICATION` fallback.
- A scoped bearer-token API, standard API error responses, request correlation IDs, health/readiness endpoints, and protected metrics.
- Flyway migrations, Docker Compose, architecture notes, threat model, API contract, and beginner guides.

## Explicitly outside V1

- Real identity proofing, Aadhaar/PAN or other government identifiers, RFID, fingerprint/biometric checks, real provider credentials, and real benefit submissions.
- Official or configurable government eligibility policy, appeals, and official approval workflows. The current evaluator is deliberately small and fictional; it does not yet implement the full plan's priority/specificity conflict-resolution rules.
- Production MFA/recovery policy, granular consent records and Redis invalidation, notification delivery, or a real verification provider.
- Production deployment, security certification, legal/privacy approval, automated security testing, and a validated 10-million-user scaling architecture. Compose is for a developer's computer.

These require product and security decisions. Before adding real identity or benefit data, approve identity proofing, allowed data, retention/deletion, access roles, recovery/MFA, provider contract, and applicable legal/privacy review.

## Run and check the local release

From the project folder:

```powershell
docker compose up --build -d
docker compose ps
```

Wait for `app` to show `Up (healthy)`, then open [http://localhost:8080](http://localhost:8080). The readiness endpoint is [http://localhost:8080/actuator/health/readiness](http://localhost:8080/actuator/health/readiness). Do not use `docker compose down -v` unless you intend to erase the local database volume.

For setup details and local demo credentials, see [README.md](../README.md). For the provider simulation, see [the beginner reliability guide](provider-resilience-beginner-guide.md).
