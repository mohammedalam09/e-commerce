\getenv inventory_db_name INVENTORY_DB_NAME
\getenv inventory_db_user INVENTORY_DB_USER
\getenv inventory_db_password INVENTORY_DB_PASSWORD
\getenv user_db_name USER_DB_NAME
\getenv user_db_user USER_SERVICE_DB_USER
\getenv user_db_password USER_SERVICE_DB_PASSWORD
\getenv admin_user POSTGRES_USER

SELECT :'inventory_db_name' <> :'user_db_name'
    AND :'inventory_db_user' <> :'user_db_user'
    AND :'inventory_db_user' <> :'admin_user'
    AND :'user_db_user' <> :'admin_user' AS database_settings_are_distinct
\gset

\if :database_settings_are_distinct
SELECT format('CREATE ROLE %I', :'user_db_user')
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_roles
    WHERE rolname = :'user_db_user'
)
\gexec
SELECT format(
    'ALTER ROLE %I WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION PASSWORD %L',
    :'user_db_user',
    :'user_db_password'
)
\gexec

SELECT format('CREATE ROLE %I', :'inventory_db_user')
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_roles
    WHERE rolname = :'inventory_db_user'
)
\gexec
SELECT format(
    'ALTER ROLE %I WITH LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE REPLICATION PASSWORD %L',
    :'inventory_db_user',
    :'inventory_db_password'
)
\gexec
\else
\echo 'PostgreSQL admin, user-service, and inventory-service roles must be distinct; database names must also differ.'
\quit 1
\endif

SELECT format('CREATE DATABASE %I OWNER %I', :'user_db_name', :'user_db_user')
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_database
    WHERE datname = :'user_db_name'
)
\gexec

SELECT format('ALTER DATABASE %I OWNER TO %I', :'user_db_name', :'user_db_user')
\gexec
SELECT format('REVOKE ALL ON DATABASE %I FROM PUBLIC', :'user_db_name')
\gexec
SELECT format('GRANT CONNECT, TEMP ON DATABASE %I TO %I', :'user_db_name', :'user_db_user')
\gexec

\connect :user_db_name
SELECT format('ALTER SCHEMA public OWNER TO %I', :'user_db_user')
\gexec
SELECT format('ALTER TABLE %I.%I OWNER TO %I', schemaname, tablename, :'user_db_user')
FROM pg_tables
WHERE schemaname = 'public'
\gexec
SELECT format('ALTER SEQUENCE %I.%I OWNER TO %I', schemaname, sequencename, :'user_db_user')
FROM pg_sequences
WHERE schemaname = 'public'
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'inventory_db_name', :'inventory_db_user')
WHERE NOT EXISTS (
    SELECT 1
    FROM pg_database
    WHERE datname = :'inventory_db_name'
)
\gexec

SELECT format('ALTER DATABASE %I OWNER TO %I', :'inventory_db_name', :'inventory_db_user')
\gexec
SELECT format('REVOKE ALL ON DATABASE %I FROM PUBLIC', :'inventory_db_name')
\gexec
SELECT format('GRANT CONNECT, TEMP ON DATABASE %I TO %I', :'inventory_db_name', :'inventory_db_user')
\gexec

\connect :inventory_db_name
SELECT format('ALTER SCHEMA public OWNER TO %I', :'inventory_db_user')
\gexec
SELECT format('ALTER TABLE %I.%I OWNER TO %I', schemaname, tablename, :'inventory_db_user')
FROM pg_tables
WHERE schemaname = 'public'
\gexec
SELECT format('ALTER SEQUENCE %I.%I OWNER TO %I', schemaname, sequencename, :'inventory_db_user')
FROM pg_sequences
WHERE schemaname = 'public'
\gexec
