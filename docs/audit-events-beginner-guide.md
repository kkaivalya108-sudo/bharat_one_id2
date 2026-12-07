# First audit event: beginner guide

## What we added

When a person signs in for the first time, Bharat OneID creates a small private `persons` row and writes an `identity.account.created` history entry. After every successful browser sign-in, it also writes an `identity.sign-in.succeeded` entry. Downloading a personal demo-data copy also adds an `identity.personal-data.exported` entry. That way, a returning demo account still produces visible sign-in and export events.

An **audit event** is a small history entry that helps answer “what happened?” It is not a copy of the user's profile. This first event contains the internal random account ID, the event name, the result, and (when the request has one) a correlation ID. Its metadata is an empty JSON object. It does not contain an email address, password, access token, Keycloak subject, national ID, or document.

## How the pieces work together

1. `CorrelationIdFilter.java` checks whether the request has an `X-Correlation-ID` header containing a UUID. If it does not, the filter creates a random UUID.
2. The filter returns that UUID in the response header and keeps it in temporary log context while the request is being handled. A **correlation ID** is a tracking label used to connect a request with its logs; it is not a password or proof of identity.
3. `IdentityAccountService.java` asks PostgreSQL to create the account only if the issuer/subject pair has no existing row.
4. PostgreSQL reports whether it inserted a row. Only when it inserted a new row does the service call `AuditLogService.java`.
5. `AuditLogService.java` inserts the event using the normal `oneid_app` database account. PostgreSQL permits that account to insert audit rows but does not permit it to edit or delete them.

The account insert and audit insert run in the same database transaction. A **transaction** is a group of database changes that succeed or fail together. If the audit insert fails, the account creation is rolled back too; this avoids creating an account without its required history event.

## Why use `JdbcTemplate` here?

`JdbcTemplate` is Spring's direct helper for sending SQL statements to a database. We use it for this one insert because the audit table is append-only and the app needs only a small, explicit `INSERT`. It runs with the same restricted application database login; it does not use the migration-owner password.

## What it does not guarantee

The app database account cannot rewrite audit rows, but a PostgreSQL administrator can. This protection is against changes made with the app's normal database credentials, not against a database superuser. Local development credentials are not production credentials.

## Files involved

- `src/main/java/in/bharatoneid/common/web/CorrelationIdFilter.java` — creates/returns a request tracking ID.
- `src/main/java/in/bharatoneid/audit/application/AuditLogService.java` — writes the account-created history row.
- `src/main/java/in/bharatoneid/identity/application/IdentityAccountService.java` — calls audit logging only after a new account row is inserted.
- `src/main/resources/db/migration/V1__create_append_only_audit_logs.sql` — creates the history table and grants the app only SELECT/INSERT.
