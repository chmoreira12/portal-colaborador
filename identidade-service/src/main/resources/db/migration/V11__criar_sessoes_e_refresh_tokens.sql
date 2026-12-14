CREATE TABLE sessoes (
    id UUID PRIMARY KEY,
    conta_id UUID NOT NULL REFERENCES contas(id),
    criado_em TIMESTAMPTZ NOT NULL,
    renovado_em TIMESTAMPTZ NOT NULL,
    expira_inatividade_em TIMESTAMPTZ NOT NULL,
    expira_absoluta_em TIMESTAMPTZ NOT NULL,
    revogado_em TIMESTAMPTZ,
    motivo_revogacao VARCHAR(64),
    CONSTRAINT ck_sessoes_prazos CHECK (
        criado_em <= renovado_em AND renovado_em < expira_inatividade_em
        AND expira_inatividade_em <= expira_absoluta_em
    ),
    CONSTRAINT ck_sessoes_revogacao CHECK (
        (revogado_em IS NULL AND motivo_revogacao IS NULL)
        OR (revogado_em IS NOT NULL AND revogado_em >= renovado_em
            AND motivo_revogacao IS NOT NULL AND motivo_revogacao ~ '^[A-Z][A-Z0-9_]{0,63}$')
    )
);
CREATE INDEX ix_sessoes_conta ON sessoes(conta_id);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    sessao_id UUID NOT NULL REFERENCES sessoes(id),
    token_hash CHAR(64) NOT NULL,
    emitido_em TIMESTAMPTZ NOT NULL,
    expira_em TIMESTAMPTZ NOT NULL,
    consumido_em TIMESTAMPTZ,
    revogado_em TIMESTAMPTZ,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE(token_hash),
    CONSTRAINT ck_refresh_tokens_hash CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_refresh_tokens_prazos CHECK (
        emitido_em < expira_em
        AND (consumido_em IS NULL OR (consumido_em >= emitido_em AND consumido_em < expira_em))
        AND (revogado_em IS NULL OR revogado_em >= emitido_em)
    )
);
CREATE INDEX ix_refresh_tokens_sessao ON refresh_tokens(sessao_id,emitido_em,id);

-- A janela deslizante pode crescer, mas nunca deslocar o prazo absoluto original.
CREATE FUNCTION proteger_limites_sessao() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.id,NEW.conta_id,NEW.criado_em,NEW.expira_absoluta_em)
       IS DISTINCT FROM ROW(OLD.id,OLD.conta_id,OLD.criado_em,OLD.expira_absoluta_em)
       OR NEW.renovado_em < OLD.renovado_em
       OR NEW.expira_inatividade_em < OLD.expira_inatividade_em
       OR (OLD.revogado_em IS NOT NULL AND ROW(NEW.revogado_em,NEW.motivo_revogacao,NEW.renovado_em,NEW.expira_inatividade_em)
           IS DISTINCT FROM ROW(OLD.revogado_em,OLD.motivo_revogacao,OLD.renovado_em,OLD.expira_inatividade_em)) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='SESSAO_ESTADO_INVALIDO';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER tr_proteger_limites_sessao BEFORE UPDATE ON sessoes
    FOR EACH ROW EXECUTE FUNCTION proteger_limites_sessao();

-- CHECK não pode consultar a linha pai: validar os limites em trigger local.
CREATE FUNCTION conferir_refresh_token() RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE sessao sessoes%ROWTYPE;
BEGIN
    IF TG_OP='UPDATE' THEN
        IF ROW(NEW.id,NEW.sessao_id,NEW.token_hash,NEW.emitido_em,NEW.expira_em)
           IS DISTINCT FROM ROW(OLD.id,OLD.sessao_id,OLD.token_hash,OLD.emitido_em,OLD.expira_em)
           OR (OLD.consumido_em IS NOT NULL AND NEW.consumido_em IS DISTINCT FROM OLD.consumido_em)
           OR (OLD.revogado_em IS NOT NULL AND NEW.revogado_em IS DISTINCT FROM OLD.revogado_em) THEN
            RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='REFRESH_ESTADO_INVALIDO';
        END IF;
    END IF;
    SELECT * INTO sessao FROM sessoes WHERE id=NEW.sessao_id;
    IF FOUND AND (NEW.emitido_em < sessao.criado_em
                  OR NEW.expira_em > sessao.expira_inatividade_em
                  OR NEW.expira_em > sessao.expira_absoluta_em) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='REFRESH_PRAZO_INVALIDO';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER tr_conferir_refresh_token BEFORE INSERT OR UPDATE ON refresh_tokens
    FOR EACH ROW EXECUTE FUNCTION conferir_refresh_token();
REVOKE ALL ON sessoes, refresh_tokens FROM PUBLIC;
