# Demo application: beginner guide

## What you can do

Sign in, open **OneID profile**, and enter invented sample answers. Then open **Browse demo programs**, choose a fictional program, and submit a practice record. **My demo applications** shows records linked to your signed-in internal account. Choose **View details and history** to see the demo result, frozen rules version, and event history. This is a learning exercise. It is not an official application, does not contact a government service, and does not decide real eligibility. Use imaginary answers only.

## What happens after you press the button

1. The browser sends your confirmation that you understand this is a demo. Spring's built-in **CSRF protection** checks that the form came from a page created by this app.
2. The app uses the signed-in Keycloak identity to find your internal `persons` row. It does not copy your password, email, or Keycloak subject into the application record.
3. The eligibility service reads the two fictional answers from your OneID demo profile, loads the latest effective ruleset version for the program, and evaluates the result. The application record does not copy the answers; they remain in your profile until you change them.
4. The app creates a row with an internal application UUID, your internal person UUID, program UUID, demo status, timestamp, ruleset UUID/version, and the demo result. A **frozen ruleset** means later policy versions do not rewrite the version recorded on this application.
5. In the same database transaction, the app records a `demo.application.submitted` history event and append-only audit events. If any write fails, all writes roll back together.
6. The app opens the new practice record directly and shows a confirmation. The details page displays the reference, result, and history. You can return to **My demo applications**, which lists only records belonging to the signed-in person.

The list shows up to 10 records per page, newest first. Use **Previous** and **Next** at the bottom to move between pages. If a page number is no longer available (for example, after records change), the website returns to the last available page.

## Files and terms

- `src/main/resources/db/migration/V4__create_demo_service_applications.sql` creates the two database tables and grants the app role only the read and insert permissions needed by this demo.
- `src/main/resources/db/migration/V5__add_versioned_demo_eligibility.sql` creates versioned demo rules, grants the app read-only access to them, and adds the saved ruleset/outcome to application records.
- `eligibility/domain/EligibilityEvaluator.java` is the core calculation. It compares answers with rule conditions and produces a result plus reason codes.
- `eligibility/application/EligibilityEvaluationService.java` loads the effective rule version and asks the evaluator to calculate the demo result.
- `applications/persistence/ServiceApplication.java` maps one application row to a Java object. The `@Version` field is a **version counter**; JPA uses it to detect conflicting edits if updates are added later.
- `applications/persistence/ApplicationEvent.java` maps a history event. The database role cannot edit or delete these events.
- `applications/application/ServiceApplicationService.java` coordinates checking the program and writing the submission and event.
- `applications/web/ApplicationPageController.java` handles the browser pages and form submission. When showing one application, it asks for both the application ID and the signed-in person's internal ID.
- `templates/program-details.html` is the program confirmation page. `templates/applications.html` lists the signed-in person's demo records. `templates/application-details.html` shows one record and its event history.
- The browser's application list uses the same page lookup as the API but shows 10 records at a time. **Pagination** means splitting a long list into smaller numbered groups.
- A **database transaction** groups database changes. Here, the application and its history/audit entries succeed or fail together.

## Run it

From the project folder run `docker compose up --build -d app`, then open `http://localhost:8080`. Sign in, choose **Browse demo programs**, open the example, check the demo-only confirmation box, and select **Create demo application**. The site opens the new practice record so you can see its confirmation and submission event right away.

The demo rules are fictional and exist only to exercise the core flow. A staff demo account can request information or mark a practice record approved or declined. The applicant can confirm they reviewed a request; no written answer or document is collected. These are not real decisions.
