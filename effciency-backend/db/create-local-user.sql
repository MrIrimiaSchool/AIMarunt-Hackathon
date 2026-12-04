-- One-time setup for a locally installed PostgreSQL (development only).
-- Run as a superuser, e.g.:
--   psql -h localhost -U postgres -d postgres -f db/create-local-user.sql
-- or paste it into pgAdmin's Query Tool on the "postgres" database.
--
-- Creates the login used by appsettings.Development.json. The API then creates the
-- "efficiency" database and its tables itself (EF Core code-first migrations) on first start.

DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'efficiency') THEN
        CREATE ROLE efficiency LOGIN PASSWORD 'efficiency' CREATEDB;
    ELSE
        ALTER ROLE efficiency LOGIN PASSWORD 'efficiency' CREATEDB;
    END IF;
END
$$;

-- If an "efficiency" database already exists (e.g. created by "postgres"), hand it to the efficiency login:
-- since PostgreSQL 15 only the database owner may create tables in its "public" schema.
SELECT 'ALTER DATABASE efficiency OWNER TO efficiency'
WHERE EXISTS (SELECT FROM pg_database WHERE datname = 'efficiency')
\gexec
