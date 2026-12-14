-- Marcador necessário à revalidação sem retornar hash da senha ao chamador.
ALTER TABLE credenciais ADD COLUMN versao BIGINT NOT NULL DEFAULT 0 CHECK (versao >= 0);
CREATE FUNCTION versionar_credencial() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.conta_id,NEW.criada_em) IS DISTINCT FROM ROW(OLD.conta_id,OLD.criada_em) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='CREDENCIAL_METADADOS_INVALIDOS';
    END IF;
    NEW.versao := OLD.versao + CASE WHEN NEW.senha_hash IS DISTINCT FROM OLD.senha_hash THEN 1 ELSE 0 END;
    RETURN NEW;
END $$;
CREATE TRIGGER tr_versionar_credencial BEFORE UPDATE ON credenciais
    FOR EACH ROW EXECUTE FUNCTION versionar_credencial();
