#!/bin/bash
# Runs once when the data volume is empty.
# Creates the app's own non-superuser role and its database.
# App (db/start!) runs the migrations as this role.
set -euo pipefail

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
     -v app_password="$APP_DB_PASSWORD" <<'EOSQL'
CREATE ROLE chilli_sintagma LOGIN PASSWORD :'app_password';
CREATE DATABASE chilli_sintagma OWNER chilli_sintagma;
EOSQL
