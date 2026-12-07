# Account activity: beginner guide

## What changed

The signed-in home page shows the five most recent recorded actions for the current account, such as signing in, submitting a practice application, or downloading a data export. Choose **View all activity** to open the full history in pages of 20 events. An approved API client can request the same safe activity through `GET /api/v1/me/activity`. Both views read the existing append-only audit table. No new personal information is collected and no database migration was needed.

The list is restricted to the internal account ID of the signed-in person. It displays a friendly action description and a readable UTC time; it does not display resource IDs, example answers, or audit metadata. The browser also retains the exact timestamp in the page's machine-readable `datetime` value.

## How it works

1. After sign-in, the home page gets the person's internal account record.
2. The audit service asks PostgreSQL for the newest audit rows whose actor reference matches that account.
3. The service translates stored action names into simple descriptions for the page.
4. Thymeleaf places those descriptions and UTC times in the Recent activity section.

The full history page uses **pagination**: it asks PostgreSQL for one small page at a time, rather than loading every event into memory. The page number is checked and moved to the last available page if it is too large.

The API version also uses pagination, with `page` starting at zero and `size` defaulting to 20 (maximum 50). It identifies the account from the signed access token. There is no `personId` query parameter, so a caller cannot request another account's history by changing the URL.

The history is **append-only**: the application role can add and read audit events, but it cannot edit or delete them. The list is a small recent view, not a full audit export.

## New terms

- **Audit event**: a small record of an action, such as a successful sign-in. It helps explain what happened later.
- **Actor**: the account that performed the action. Here, it is identified by the app's internal account reference.
- **Append-only**: new events may be added, but the normal application account cannot rewrite or delete earlier events.
- **UTC time**: a standard time format that is not tied to a particular local time zone.
- **Machine-readable date**: the exact date and time stored in a standard format so browsers and other tools can understand it.
- **SQL query**: a request sent to PostgreSQL to read or change database information. This page's query only reads rows for the current account.
- **Pagination**: dividing a long list into smaller pages, with Previous and Next links.

## Files involved

- `audit/application/AuditLogService.java` reads recent events for one internal account and turns action keys into safe descriptions.
- `audit/application/RecentActivity.java` is the small Java data shape used to pass one description and timestamp to the page.
- `web/HomeController.java` asks the audit service for the signed-in person's activity.
- `templates/home.html` displays the Recent activity list.
- `audit/web/AccountActivityPageController.java` handles the signed-in `/activity` page request.
- `templates/activity.html` displays the full history and its page links.
- `common/web/UtcTimeFormatter.java` turns exact UTC timestamps into a shorter format for people to read.
- `audit/api/AccountActivityApiController.java` exposes the protected own-account API route and its JSON response shape.
- `security/SecurityConfiguration.java` requires the existing API audience permission for the API route.
- `V1__create_append_only_audit_logs.sql` created the audit table and granted the app role read and insert access.
