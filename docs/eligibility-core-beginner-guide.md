# Eligibility core: beginner guide

## What this core does

The eligibility core loads a versioned set of rules for a program, compares the answers with those rules, and returns a result. In this local learning project, the program and both yes/no conditions are fictional. This does not decide eligibility for any real benefit.

When you try the application flow, answer as if you were describing an imaginary example applicant. The app evaluates the two answers in memory, then discards them. It stores the demo result and the ruleset version used, so the record can be understood later without keeping the answers.

## The example rules

The fictional version 1 ruleset has two conditions:

1. The imaginary applicant is currently enrolled in education.
2. The imaginary applicant meets the fictional sample income condition.

Both must be true for the demo result to be `ELIGIBLE`. If either is false, the result is `NOT_ELIGIBLE`. These conditions are examples for learning the software flow. Do not enter real personal or financial information.

## What “version frozen on submission” means

The app records the UUID and version number of the rules it used on each submitted application. If a future ruleset version is added, an older application's saved version remains the same. This makes it possible to explain which rules produced the demo result. Only `oneid_migrator` can change database rules; the normal app account has read-only permission.

Older practice applications were created before the evaluator existed. Flyway migration V5 links them to version 1 and labels their result `NOT_EVALUATED`; the app does not invent an outcome for an application it never evaluated.

## Files and new terms

- `eligibility/domain/EligibilityEvaluator.java` contains the small calculation. The **domain** is the part that describes the project's rules and decisions.
- `eligibility/application/EligibilityEvaluationService.java` loads the current effective ruleset and passes it to the evaluator. The **application service** coordinates the steps needed to complete an operation.
- `eligibility/persistence/` contains Java descriptions of ruleset and condition rows plus repository lookups. A **repository** is the component that reads stored records.
- `db/migration/V5__add_versioned_demo_eligibility.sql` creates ruleset version 1, its two fictional conditions, and the frozen result/version fields on applications.
- **Immutable** means the app cannot rewrite a published ruleset; a policy change should be a new version.
- **Ruleset** means one numbered collection of conditions for one program.
- **Effective date** means the point from which the app should use a ruleset for new applications.
- **Outcome** is the demo result (`ELIGIBLE`, `NOT_ELIGIBLE`, or `NOT_EVALUATED`), not a real-world decision.

## Run the current core

From the project folder, run `docker compose up --build -d app`. The app applies V5 automatically while keeping the existing PostgreSQL data. Sign in at `http://localhost:8080`, open the fictional program, answer only for an imaginary applicant, and submit the practice record. Its detail page shows the demo result and rules version.

Before adding real eligibility rules or collecting real applicant answers, the product owner must approve the criteria and privacy/legal review must define allowed data, retention, authorization, and change control.
