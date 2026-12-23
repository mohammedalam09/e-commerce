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
export USER_DB_NAME="$POSTGRES_DB"
psql \
  -h 127.0.0.1 \
  -p 5432 \
  -U "$POSTGRES_USER" \
  -d "$POSTGRES_DB" \
  -v ON_ERROR_STOP=1 \
  -f /opt/create-inventory.sql

wait "$postgres_pid"
