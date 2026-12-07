-- Runs once on an empty local development volume as the container bootstrap superuser.
-- Application and migration identities are deliberately separate from the bootstrap identity.
\getenv migrator_password POSTGRES_MIGRATOR_PASSWORD
\getenv app_password POSTGRES_APP_PASSWORD
CREATE ROLE oneid_migrator LOGIN PASSWORD :'migrator_password';
CREATE ROLE oneid_app LOGIN PASSWORD :'app_password';
ALTER DATABASE oneid OWNER TO oneid_migrator;
REVOKE ALL ON DATABASE oneid FROM PUBLIC;
GRANT CONNECT ON DATABASE oneid TO oneid_migrator, oneid_app;
\connect oneid
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
ALTER SCHEMA public OWNER TO oneid_migrator;
GRANT USAGE ON SCHEMA public TO oneid_app;
-- Runtime table and sequence privileges are granted explicitly by each Flyway migration.
