
#!/bin/bash

set -euo pipefail

: "${POSTGRES_COLABORADOR_PASSWORD:?Senha obrigatória}"
: "${POSTGRES_IDENTIDADE_PASSWORD:?Senha obrigatória}"

psql --username "$POSTGRES_USER" \
     --dbname "$POSTGRES_DB" \
     --no-psqlrc \
     --set ON_ERROR_STOP=1 <<'SQL'

\getenv colaborador_password POSTGRES_COLABORADOR_PASSWORD
\getenv identidade_password POSTGRES_IDENTIDADE_PASSWORD

CREATE ROLE colaborador_user
    WITH LOGIN
    NOSUPERUSER NOCREATEDB NOCREATEROLE
    PASSWORD :'colaborador_password';

CREATE ROLE identidade_user
    WITH LOGIN
    NOSUPERUSER NOCREATEDB NOCREATEROLE
    PASSWORD :'identidade_password';

CREATE DATABASE colaborador_db OWNER colaborador_user;
CREATE DATABASE identidade_db OWNER identidade_user;

REVOKE ALL ON DATABASE colaborador_db FROM PUBLIC;
REVOKE ALL ON DATABASE identidade_db FROM PUBLIC;

SQL
