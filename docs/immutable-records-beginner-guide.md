# Beginner guide: protecting history and published rules

## What changed?

Flyway migration V10 asks PostgreSQL to reject attempts to edit or delete rows in three tables:

- `audit_logs`: the account's security and activity history
- `eligibility_rulesets`: published versions of the fictional practice rules
- `eligibility_conditions`: the individual fictional rules inside each version

The application can still add a new audit event. A later Flyway migration can publish a new ruleset version. Neither can rewrite an older record in place.

## New terms

- **Append-only** means information can be added at the end, but existing entries cannot be edited or removed through the normal application path. Think of writing a new line in a logbook instead of erasing an old line.
- **Database trigger** is a small rule PostgreSQL runs automatically when software tries a particular operation. V10 uses triggers to stop `UPDATE` (edit) and `DELETE` (remove) on the three protected tables.
- **Migration** is a numbered SQL change to the database. Flyway applies V10 after V1 through V9 and records that it has been applied, so it does not normally repeat it on the next startup.
- **Defense in depth** means using more than one protection for the same important data. The app login already lacks permission to update or delete `audit_logs`; the new trigger is an extra guard against a future permission mistake.
- **Ruleset version** is a numbered snapshot of fictional eligibility conditions. If the practice rules change, the project should add a new version so old applications still point to the rules that were used when they were submitted.

## What this does not protect against

Database administrators with superuser access are trusted. A superuser can disable a trigger or otherwise change the database. Production systems need restricted administrator access, backups, and monitoring as well.

## How it takes effect

When the app next starts against its PostgreSQL database, Flyway applies V10 automatically. Existing rows remain as they are. No database reset is needed. Do not delete the Docker database volume just to apply this migration; doing so would erase local demo accounts and applications.
