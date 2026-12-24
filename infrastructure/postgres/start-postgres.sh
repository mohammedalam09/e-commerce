#!/usr/bin/env bash
set -Eeuo pipefail

/usr/local/bin/docker-entrypoint.sh postgres -c wal_level=logical &
postgres_pid=$!

shutdown_postgres() {
  kill -TERM "$postgres_pid" 2>/dev/null || true
  wait "$postgres_pid" || true
  exit 0
}

trap shutdown_postgres TERM INT

until pg_isready -h 127.0.0.1 -p 5432 -U "$POSTGRES_USER" -d "$POSTGRES_DB"; do
  if ! kill -0 "$postgres_pid" 2>/dev/null; then
    wait "$postgres_pid"
    exit $?
  fi
  sleep 1
done

export PGPASSWORD="$POSTGRES_PASSWORD"
psql \
  -h 127.0.0.1 \
  -p 5432 \
  -U "$POSTGRES_USER" \
  -d "$POSTGRES_DB" \
  -v ON_ERROR_STOP=1 \
  -v user_db="$POSTGRES_DB" \
  -v user_user="$USER_SERVICE_DB_USER" \
  -v user_password="$USER_SERVICE_DB_PASSWORD" \
  -v inventory_db="$INVENTORY_DB_NAME" \
  -v inventory_user="$INVENTORY_DB_USER" \
  -v inventory_password="$INVENTORY_DB_PASSWORD" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'user_user', :'user_password')
WHERE NOT EXISTS (
  SELECT FROM pg_roles WHERE rolname = :'user_user'
)
\gexec

SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L', :'user_user', :'user_password')
\gexec

SELECT format('ALTER DATABASE %I OWNER TO %I', :'user_db', :'user_user')
\gexec

SELECT format('CREATE ROLE %I LOGIN PASSWORD %L', :'inventory_user', :'inventory_password')
WHERE NOT EXISTS (
  SELECT FROM pg_roles WHERE rolname = :'inventory_user'
)
\gexec

SELECT format('ALTER ROLE %I WITH LOGIN PASSWORD %L', :'inventory_user', :'inventory_password')
\gexec

SELECT format('CREATE DATABASE %I OWNER %I', :'inventory_db', :'inventory_user')
WHERE NOT EXISTS (
  SELECT FROM pg_database WHERE datname = :'inventory_db'
)
\gexec

SELECT format('ALTER DATABASE %I OWNER TO %I', :'inventory_db', :'inventory_user')
\gexec
SQL

wait "$postgres_pid"