-- Spring Security 7.1.3: oauth2-registered-client-schema.sql (Apache-2.0).
-- Estrutura JDBC oficial, timestamps adaptados para PostgreSQL/UTC;
-- constraints do perfil Client Credentials e estado complementar de habilitação.
CREATE TABLE oauth2_registered_client (
    id VARCHAR(100) PRIMARY KEY CHECK(id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    client_id VARCHAR(100) NOT NULL UNIQUE CHECK(client_id ~ '^[a-z][a-z0-9-]{0,99}$'),
    client_id_issued_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP NOT NULL,
    client_secret VARCHAR(200) NOT NULL CHECK(client_secret ~ '^[{]bcrypt[}][$]2[aby][$]1[0-4][$][./A-Za-z0-9]{53}$'),
    client_secret_expires_at TIMESTAMPTZ,
    client_name VARCHAR(200) NOT NULL CHECK(length(trim(client_name))>0),
    client_authentication_methods VARCHAR(1000) NOT NULL CHECK(client_authentication_methods='client_secret_basic'),
    authorization_grant_types VARCHAR(1000) NOT NULL CHECK(authorization_grant_types='client_credentials'),
    redirect_uris VARCHAR(1000) CHECK(coalesce(redirect_uris,'')=''),
    post_logout_redirect_uris VARCHAR(1000) CHECK(coalesce(post_logout_redirect_uris,'')=''),
    scopes VARCHAR(1000) NOT NULL CHECK(scopes<>'' AND string_to_array(scopes,',') <@ ARRAY['sessoes:validar','reautenticacoes:consumir','identidade:sincronizar']::TEXT[]),
    client_settings VARCHAR(2000) NOT NULL CHECK(jsonb_typeof(client_settings::JSONB)='object'),
    token_settings VARCHAR(2000) NOT NULL CHECK(jsonb_typeof(token_settings::JSONB)='object'),
    habilitado BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_cliente_secret_prazo CHECK(client_secret_expires_at IS NULL OR client_secret_expires_at>client_id_issued_at)
);
-- PK e UNIQUE já sustentam os acessos; não criar índice redundante por boolean.
REVOKE ALL ON oauth2_registered_client FROM PUBLIC;
