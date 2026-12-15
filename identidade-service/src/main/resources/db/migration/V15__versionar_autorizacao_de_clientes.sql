CREATE SEQUENCE revisoes_clientes_oauth2 AS BIGINT;
ALTER TABLE oauth2_registered_client ADD COLUMN revisao BIGINT NOT NULL DEFAULT nextval('revisoes_clientes_oauth2') CHECK(revisao>0);
CREATE FUNCTION versionar_cliente_oauth2() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.id,NEW.client_id,NEW.client_id_issued_at) IS DISTINCT FROM ROW(OLD.id,OLD.client_id,OLD.client_id_issued_at) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='IDENTIDADE_CLIENTE_IMUTAVEL';
    END IF;
    NEW.revisao := CASE WHEN ROW(NEW.client_secret,NEW.client_secret_expires_at,NEW.habilitado,NEW.scopes,
        NEW.client_authentication_methods,NEW.authorization_grant_types,NEW.client_settings::JSONB,NEW.token_settings::JSONB)
        IS DISTINCT FROM ROW(OLD.client_secret,OLD.client_secret_expires_at,OLD.habilitado,OLD.scopes,
        OLD.client_authentication_methods,OLD.authorization_grant_types,OLD.client_settings::JSONB,OLD.token_settings::JSONB)
        THEN nextval('revisoes_clientes_oauth2') ELSE OLD.revisao END;
    RETURN NEW;
END $$;
CREATE TRIGGER tr_versionar_cliente_oauth2 BEFORE UPDATE ON oauth2_registered_client FOR EACH ROW EXECUTE FUNCTION versionar_cliente_oauth2();
REVOKE ALL ON SEQUENCE revisoes_clientes_oauth2 FROM PUBLIC;
