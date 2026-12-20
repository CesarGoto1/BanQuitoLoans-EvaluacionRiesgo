#!/bin/sh
set -eu
psql -v ON_ERROR_STOP=1 --username postgres --dbname "$POSTGRES_DB" <<'SQL'
\getenv clave APP_PASSWORD
CREATE ROLE ms_riesgo LOGIN PASSWORD :'clave';
CREATE SCHEMA riesgo AUTHORIZATION ms_riesgo;
GRANT USAGE, CREATE ON SCHEMA riesgo TO ms_riesgo;
SQL
