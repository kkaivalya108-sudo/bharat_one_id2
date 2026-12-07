# Program catalog: beginner guide

## What this feature does

The program catalog is a read-only list of service or benefit programs that Bharat OneID may support later. It contains three **fictional demo programs**. Each has sample yes/no rules for learning; they are not rules from a real government program.

The API route is `GET /api/v1/programs`. `GET` means “read information.” The route requires the same valid API access token as `/api/v1/me`. It returns only programs whose status is `ACTIVE`. An optional `q` search looks for words in a program's name or summary, without caring about upper/lowercase. For example, `GET /api/v1/programs?q=learning` lists active fictional programs whose name or description contains that word.

## How a request reaches the database

1. `ProgramPageController.java` receives the browser search text and passes it to the catalog service. `ProgramCatalogController.java` handles the API route and converts database records to a small JSON response.
2. `ProgramCatalogService.java` trims and checks the search text, then asks for matching active programs. A **service** contains the application task and keeps controllers from talking to the database directly.
3. `ProgramRepository.java` asks PostgreSQL for active rows matching the search. A **repository** is the code component responsible for database lookups.
4. `Program.java` describes one row in the `programs` table. `ProgramStatus.java` limits status values to `DRAFT`, `ACTIVE`, or `INACTIVE`.
5. The app database role can only read the catalog. The schema migration role owns it and adds the fictional sample rows.

This organization is part of the **modular monolith** structure: one Spring Boot application, with each capability kept in its own package (`program`).

## Database migration

`V3__create_demo_program_catalog.sql` creates the table and inserts the first sample program. `V8__add_more_fictional_demo_programs.sql` adds two more catalog entries and their first rules. `V9__add_second_community_demo_ruleset.sql` publishes a second rules version for one example without changing the old one. A **Flyway migration** is a numbered SQL change that Flyway applies once and remembers. Do not edit a migration after it has run; later changes should use a new versioned migration.

## View it in the browser

1. Start or rebuild the project from the repository folder with `docker compose up --build -d`.
2. Open `http://localhost:8080`, sign in, and choose **Browse demo programs**.
3. Choose **View details and try the demo application** to read the fictional example and continue to the practice flow.
4. Use the search box to match program names or descriptions. The search works across all three fictional examples.

## What this does not do

The catalog itself does not collect personal details. The connected practice flow evaluates imaginary answers against each program's versioned fictional ruleset, but it does not represent an official benefit application or eligibility decision. Search text is used only to find catalog entries and is not stored.
