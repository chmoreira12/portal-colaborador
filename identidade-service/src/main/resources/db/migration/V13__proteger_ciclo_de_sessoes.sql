ALTER TABLE sessoes ADD COLUMN versao_credencial BIGINT CHECK (versao_credencial>=0);
-- A fundação anterior não comprovava autenticação: preservar histórico sem conceder acesso.
UPDATE sessoes SET revogado_em=GREATEST(statement_timestamp(),renovado_em),motivo_revogacao='LEGADO_SEM_REVALIDACAO'
    WHERE revogado_em IS NULL;
UPDATE refresh_tokens SET revogado_em=GREATEST(statement_timestamp(),emitido_em)
    WHERE consumido_em IS NULL AND revogado_em IS NULL;
CREATE UNIQUE INDEX uk_refresh_utilizavel_sessao ON refresh_tokens(sessao_id)
    WHERE consumido_em IS NULL AND revogado_em IS NULL;
CREATE TABLE auditoria_sessoes (
    id UUID PRIMARY KEY,
    pessoa_id UUID,
    conta_id UUID,
    sessao_id UUID,
    operacao VARCHAR(24) NOT NULL CHECK(operacao IN ('AUTENTICACAO','CRIACAO','RENOVACAO','REUTILIZACAO','REVOGACAO','REVOGACAO_GLOBAL','CRIPTOGRAFIA')),
    resultado VARCHAR(12) NOT NULL CHECK(resultado IN ('CONCLUIDA','REJEITADA','FALHA')),
    codigo VARCHAR(40) NOT NULL CHECK(codigo ~ '^[A-Z][A-Z0-9_]{0,39}$'),
    ocorrido_em TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_auditoria_sessoes_conta ON auditoria_sessoes(conta_id,ocorrido_em);
REVOKE ALL ON auditoria_sessoes FROM PUBLIC;

CREATE FUNCTION preservar_revisao_sessao() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.versao_credencial IS NOT NULL AND NEW.versao_credencial IS DISTINCT FROM OLD.versao_credencial THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='SESSAO_REVISAO_IMUTAVEL';
    END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER tr_preservar_revisao_sessao BEFORE UPDATE OF versao_credencial ON sessoes
    FOR EACH ROW EXECUTE FUNCTION preservar_revisao_sessao();

-- Revisão não pode reiniciar se uma credencial for excluída/reinserida na mesma conta.
CREATE SEQUENCE revisoes_credencial AS BIGINT;
SELECT setval('revisoes_credencial',COALESCE((SELECT max(versao) FROM credenciais),0)+1,false);
ALTER TABLE credenciais ALTER COLUMN versao SET DEFAULT nextval('revisoes_credencial');
CREATE OR REPLACE FUNCTION versionar_credencial() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.conta_id,NEW.criada_em) IS DISTINCT FROM ROW(OLD.conta_id,OLD.criada_em) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='CREDENCIAL_METADADOS_INVALIDOS';
    END IF;
    NEW.versao := CASE WHEN NEW.senha_hash IS DISTINCT FROM OLD.senha_hash THEN nextval('revisoes_credencial') ELSE OLD.versao END;
    RETURN NEW;
END $$;
REVOKE ALL ON SEQUENCE revisoes_credencial FROM PUBLIC;
