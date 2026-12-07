# Programs page: beginner guide

## What this feature does

After signing in to Bharat OneID in a browser, choose **Browse demo programs** to open `/programs`. The page reads active program descriptions from PostgreSQL and displays them. At the moment the database contains one fictional example. You can open its details and try a practice-only eligibility/application flow using imaginary answers.

## How the page is built

- `src/main/java/in/bharatoneid/program/web/ProgramPageController.java` handles the browser address `/programs`. A **controller** is the part that receives a web request and selects the response.
- `ProgramPageController` calls `ProgramCatalogService`, which already reads active entries from the database. A **service** holds an app operation so the page controller does not need to know how database queries work.
- `src/main/resources/templates/programs.html` is the **Thymeleaf template**. It is an HTML page where Spring inserts the program names and summaries when it renders the page.
- The home page in `templates/home.html` now links to the catalog after sign-in.
- The browser security rules require sign-in for `/programs`. The catalog API remains a separate developer-facing route.

## View it locally

Start or rebuild the local app with `docker compose up --build -d`. Then open `http://localhost:8080`, sign in with the local fictional Keycloak demo account, and choose **Browse demo programs**. The catalog page is at `http://localhost:8080/programs` and requires the browser session created by sign-in.

## New terms

- **Browser session:** a temporary sign-in record held by the browser and app so you can open pages without signing in on every click.
- **Active program:** a catalog row marked as available for display. It does not mean the program is real or that a person is eligible.
- **Template:** an HTML page with placeholders that Spring fills with data.
