# Demo application lifecycle: beginner guide

## What changed

You can now withdraw one of your own practice applications from its details page. This changes the displayed demo status to `WITHDRAWN`. The feature teaches how an application can keep a history of actions over time.

This is only a fictional local exercise. It does not send a request to a government service, assess a real benefit, or create an official application. There is no staff review, approval, or rejection step.

## What happens when you withdraw

1. The details page sends a form using the normal signed-in browser session. Spring Security's **CSRF protection** checks that the request came through the app's page.
2. The server looks up the application using both its ID and your internal account ID. If it belongs to another account or does not exist, the app does not let you change it.
3. The app adds a `demo.application.withdrawn` event to the history and an audit entry. It does not edit or delete the original submission row.
4. The page derives the current display status from the event history. A withdrawal event means `WITHDRAWN`; otherwise the initial status remains `SUBMITTED`.
5. If the same withdraw form is sent again, the app recognizes the existing event and does not add a duplicate. Flyway V7 also adds a database uniqueness rule as a final safeguard.

The page asks you to confirm before sending. The record remains visible in your list and history after withdrawal.

## Filter your records

The **My demo applications** page has a **Status** menu and a **Program** menu. Choose **Submitted** to see practice records that have no withdrawal event, or **Withdrawn** to see records with a withdrawal event. Choose **All statuses** to see every status. The Program menu can show only records for one fictional program. You can use both menus together. Choose **All programs** to remove the program filter. The page count and previous/next links apply to the selected filters.

The status is calculated from the event history. **Calculated** means the app checks saved events to decide what status to display. For example, a submitted record becomes `WITHDRAWN` in the display when its history contains a withdrawal event; the original application row is not edited.

When you open a record from a filtered or later page, its **Back to my applications** link remembers the page, status, and program you selected. The same place is restored after withdrawing a practice record.

The protected API list supports both filters, for example `GET /api/v1/service-applications?status=WITHDRAWN&programId=<program-uuid>`. This route still requires the signed-in account's API token.

## New terms

- **Lifecycle**: the stages or events a record passes through over time.
- **Append-only**: new rows can be added, while existing history rows cannot be changed or erased by the normal app account.
- **Event**: a saved fact that something happened at a particular time, such as a submission or withdrawal.
- **Derived status**: a status calculated from saved history. Here, the app checks whether a withdrawal event exists.
- **CSRF protection**: a browser security check that helps stop another website from secretly submitting a form using your signed-in session.
- **Partial unique index**: a database rule that makes a value unique only for rows matching a condition. V7 applies it to withdrawal events, allowing at most one such event per application.
- **Filter**: a choice that shows only records matching a condition, such as one status.
- **Pagination**: splitting a long list into pages. The total count and page links use the selected filter.
- **Program ID**: the program's unique database identifier. The browser provides the program name in its menu, while the API uses this ID.
- **Return link**: a link that takes you back to the list location you came from, including its selected filters and page number.

## Files involved

- `templates/application-details.html` shows the withdrawal button and confirms the action.
- `applications/web/ApplicationPageController.java` receives the browser form and identifies the signed-in account.
- `applications/application/ServiceApplicationService.java` checks record ownership, safely handles repeats, appends history, and derives the displayed status.
- `applications/persistence/ApplicationEvent.java` represents the immutable history row.
- `audit/application/AuditLogService.java` adds a matching security audit record.
- `db/migration/V7__protect_demo_withdrawal_events.sql` makes duplicate withdrawal events impossible in the database.
- `templates/applications.html` provides the status menu and keeps the filter when moving between pages.
- `applications/persistence/ServiceApplicationRepository.java` applies the status filter in PostgreSQL before it counts and returns a page.

## Try it

Rebuild the app from the project folder with `docker compose up --build -d app`. Open `http://localhost:8080`, sign in, go to **My demo applications**, open a practice record, and select **Withdraw this demo application**. Confirm the browser prompt. The details page should show `WITHDRAWN` and a new history entry; the record remains in your list.
