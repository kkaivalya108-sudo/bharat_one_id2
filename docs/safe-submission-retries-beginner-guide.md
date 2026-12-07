# Safe submission retries: beginner guide

## Why a retry feature is useful

Sometimes a page takes a while to respond, or someone clicks the submit button twice. Without protection, the server could create two copies of what was intended to be one application. This project now recognizes a repeated submission from the same form.

## What is an idempotency key?

An **idempotency key** is a random unique label attached to one attempt to submit a form. It is not your password, account ID, or application ID. The program details page creates one and puts it in a hidden form field, so it is sent with the form without appearing as a question on the page.

When the app receives a submission, it first checks whether that person already has an application with the same key. If it does, the app returns that existing application. It does not create a second application or add duplicate history and audit entries. A database lock makes two requests arriving at nearly the same time wait their turn while this check happens.

## What Flyway V6 changes

Flyway migration `V6__add_application_idempotency_key.sql` adds a UUID key to each application. A **UUID** is a long randomly generated identifier. The migration fills in a different key for each older practice application before requiring the column to be present, so existing data remains usable. A database uniqueness rule prevents one person's records from sharing a key accidentally.

The key is stored with the application so a retry can find the original result. It does not contain answers or personal information. The eligibility answers continue to be used only while calculating the fictional demo outcome and are not saved.

## How to try it

Rebuild and start the app with `docker compose up --build -d app`. Open the fictional program and submit a practice application. If the browser asks whether to resubmit the same form, confirming it sends the same key again and should take you back to the same saved application, rather than creating another copy.

Opening a fresh program page creates a new key. Submitting that new form is a new practice submission. This is intentional: retry protection recognizes the same form attempt, not every future application to that program.

## Files involved

- `program-details.html` includes the hidden key field in the submission form.
- `ApplicationPageController.java` creates a fresh key when the form page opens and passes the submitted key onward.
- `ServiceApplicationService.java` checks for an earlier result before doing any writes. It uses a short-lived database lock so simultaneous retries are handled safely.
- `ServiceApplication.java` maps the stored key to the application row.
- `ServiceApplicationRepository.java` looks up an application by the person's internal ID and the key.
- `V6__add_application_idempotency_key.sql` adds and protects the database column.

## New terms

- **Retry**: sending the same request again, often because the first response was slow or unclear.
- **Duplicate**: an unintended second saved copy of one action.
- **Unique constraint**: a database rule that rejects two rows with the same value (or value combination).
- **Transaction**: a group of database actions that succeed or fail together. The retry lock lasts only for that transaction.
- **Advisory lock**: a temporary PostgreSQL lock requested by the application to coordinate related requests. It does not change or reserve application data by itself.
