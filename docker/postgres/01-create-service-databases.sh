#!/bin/sh
# Database per Service (T-08): crea una base y un usuario por microservicio.
# PostgreSQL ejecuta este script una sola vez, cuando el volumen de datos esta vacio.
# Cada usuario es dueno solo de su base y no puede conectarse a las demas.
set -eu

create_service_database() {
  database="$1"
  owner="$2"
  password="$3"

  if [ -z "$password" ]; then
    echo "Falta la clave de $owner: definela en .env" >&2
    exit 1
  fi

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
    --set=database="$database" --set=owner="$owner" --set=password="$password" <<'SQL'
CREATE ROLE :"owner" LOGIN PASSWORD :'password';
CREATE DATABASE :"database" OWNER :"owner";
REVOKE CONNECT ON DATABASE :"database" FROM PUBLIC;
GRANT CONNECT ON DATABASE :"database" TO :"owner";
SQL

  echo "Base $database creada para $owner"
}

create_service_database iam_db iam_user "${IAM_DB_PASSWORD:-}"
create_service_database energy_monitoring_db energy_monitoring_user "${ENERGY_MONITORING_DB_PASSWORD:-}"
create_service_database notifications_db notifications_user "${NOTIFICATIONS_DB_PASSWORD:-}"
create_service_database core_db core_user "${CORE_DB_PASSWORD:-}"
