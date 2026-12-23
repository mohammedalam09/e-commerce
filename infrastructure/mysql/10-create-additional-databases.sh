#!/bin/sh
set -eu

sql_string() {
  escaped=$(printf '%s' "$1" | sed "s/\\\\/\\\\\\\\/g; s/'/''/g")
  printf "'%s'" "$escaped"
}

sql_identifier() {
  case "$1" in
    ""|*[!A-Za-z0-9_]*)
      printf 'Invalid MySQL database name: %s\n' "$1" >&2
      exit 1
      ;;
  esac
  printf '`%s`' "$1"
}

if [ "$PAYMENT_DB_NAME" = "$SHIPPING_DB_NAME" ] ||
   [ "$PAYMENT_DB_NAME" = "$NOTIFICATION_DB_NAME" ] ||
   [ "$SHIPPING_DB_NAME" = "$NOTIFICATION_DB_NAME" ]; then
  printf 'MySQL database names must be distinct.\n' >&2
  exit 1
fi

if [ "$MYSQL_USER" = "root" ] ||
   [ "$MYSQL_USER" = "$PAYMENT_DB_USER" ] ||
   [ "$MYSQL_USER" = "$SHIPPING_DB_USER" ] ||
   [ "$MYSQL_USER" = "$NOTIFICATION_DB_USER" ] ||
   [ "$PAYMENT_DB_USER" = "$SHIPPING_DB_USER" ] ||
   [ "$PAYMENT_DB_USER" = "$NOTIFICATION_DB_USER" ] ||
   [ "$SHIPPING_DB_USER" = "$NOTIFICATION_DB_USER" ]; then
  printf 'MySQL admin and service usernames must be distinct; the admin username cannot be root.\n' >&2
  exit 1
fi

admin_user=$(sql_string "$MYSQL_USER")

payment_db=$(sql_identifier "$PAYMENT_DB_NAME")
payment_user=$(sql_string "$PAYMENT_DB_USER")
payment_password=$(sql_string "$PAYMENT_DB_PASSWORD")

shipping_db=$(sql_identifier "$SHIPPING_DB_NAME")
shipping_user=$(sql_string "$SHIPPING_DB_USER")
shipping_password=$(sql_string "$SHIPPING_DB_PASSWORD")

notification_db=$(sql_identifier "$NOTIFICATION_DB_NAME")
notification_user=$(sql_string "$NOTIFICATION_DB_USER")
notification_password=$(sql_string "$NOTIFICATION_DB_PASSWORD")

mysql --protocol=socket --user=root --password="$MYSQL_ROOT_PASSWORD" <<SQL
GRANT ALL PRIVILEGES ON *.* TO $admin_user@'%' WITH GRANT OPTION;

CREATE DATABASE IF NOT EXISTS $payment_db;
CREATE USER IF NOT EXISTS $payment_user@'%' IDENTIFIED BY $payment_password;
ALTER USER $payment_user@'%' IDENTIFIED BY $payment_password;
GRANT ALL PRIVILEGES ON $payment_db.* TO $payment_user@'%';

CREATE DATABASE IF NOT EXISTS $shipping_db;
CREATE USER IF NOT EXISTS $shipping_user@'%' IDENTIFIED BY $shipping_password;
ALTER USER $shipping_user@'%' IDENTIFIED BY $shipping_password;
GRANT ALL PRIVILEGES ON $shipping_db.* TO $shipping_user@'%';

CREATE DATABASE IF NOT EXISTS $notification_db;
CREATE USER IF NOT EXISTS $notification_user@'%' IDENTIFIED BY $notification_password;
ALTER USER $notification_user@'%' IDENTIFIED BY $notification_password;
GRANT ALL PRIVILEGES ON $notification_db.* TO $notification_user@'%';

ALTER USER 'root'@'localhost' ACCOUNT LOCK;

FLUSH PRIVILEGES;
SQL