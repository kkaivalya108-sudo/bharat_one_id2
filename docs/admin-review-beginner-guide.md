# Staff application review: beginner guide

This guide describes the local, fictional staff review area. It is for learning how a web application can separate applicant and staff actions. It does not connect to a government service and its decisions have no legal effect.

## What staff can do

An account with the `oneid-admin` role can open `/admin` and:

- see aggregate account and demo application counts;
- filter the fictional application queue by status;
- request more information, mark a record approved, or mark it declined;
- view the record's decision history.

The staff page intentionally hides applicant names, email, phone, profile details, and identity-provider IDs. Decisions are limited to fictional application metadata. The application stores each decision as a new history row; it does not edit an earlier decision. A user can confirm that they reviewed a request for information, after which staff can review that demo record again. This confirmation does not upload documents or answers.

## Try it on a new local setup

On a fresh Keycloak data volume, the local realm import creates:

- Citizen: `demo-citizen` / `local-demo-change-me`
- Staff: `demo-admin` / `local-admin-change-me`

These are sample development credentials only. Change them before sharing the project. Sign in as `demo-citizen`, create a fictional program application, then sign out and sign in as `demo-admin`. Open [http://localhost:8080/admin](http://localhost:8080/admin), open the review queue, and record one demo decision. Sign in again as the citizen to see the updated status and history.

The development realm has role mapping configured on the web client, and the application converts the Keycloak `oneid-admin` realm role into its staff permission. The server checks that permission for every `/admin/**` request; hiding the link in the navigation is only a convenience and is not the security control.

## Existing local setup

Keycloak imports the sample realm only when its data store is first created. If you already had a running realm before this staff role was added, the import may skip that existing realm. Keep your existing users and data; add the role manually instead of deleting the Keycloak or PostgreSQL volume:

1. Open [http://localhost:8081/admin](http://localhost:8081/admin) and sign in using the Keycloak administrator credentials from your local `.env` file (`KEYCLOAK_ADMIN_USERNAME` and `KEYCLOAK_ADMIN_PASSWORD`).
2. Select the `bharat-oneid` realm.
3. Open **Realm roles**, create a role named `oneid-admin`, and save it.
4. Open **Users**, select the staff user you want to grant access to, then open **Role mapping**.
5. Choose **Assign role**, select the `oneid-admin` realm role, and save.
6. Sign out of Bharat OneID, sign back in so Keycloak issues a new token, and open `/admin`.

If the role is assigned but access is denied, check the newly issued token in Keycloak's client session or token view and confirm it contains `realm_access.roles` with `oneid-admin`. Do not paste tokens into chat or commit them to the project.

## What the statuses mean

- **SUBMITTED**: the fictional application was created or the citizen confirmed a requested-information step.
- **NEEDS_INFORMATION**: staff asked the citizen to review a request. This demo does not collect a written reply or documents.
- **APPROVED** / **DECLINED**: a staff member recorded a sample decision. These words do not represent a real benefit or government decision.
- **WITHDRAWN**: the citizen withdrew the demo application. Its earlier history remains visible.

Staff actions and applicant confirmation are recorded in `application_status_events`, an append-only history table. The separate `audit_logs` table also records that staff reviewed the application. The app database role can insert history rows but cannot update or delete them.

## Beginner terms

- **Role**: a named permission group. Here, `oneid-admin` allows access to the staff pages.
- **Realm**: Keycloak's separate space for users, roles, and login settings. This project uses the `bharat-oneid` realm.
- **Token**: a signed message Keycloak gives the app after sign-in. The app checks its signature and roles; a role change is picked up after signing in again.
- **Append-only history**: new events can be added, but existing event rows cannot be edited or deleted by the application account.
- **Aggregate count**: a total such as “12 demo applications,” without revealing the people behind the records.
