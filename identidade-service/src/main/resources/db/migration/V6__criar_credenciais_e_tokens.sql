CREATE TABLE credenciais (
    conta_id UUID PRIMARY KEY REFERENCES contas(id) ON DELETE CASCADE,
    senha_hash VARCHAR(255) NOT NULL CHECK (senha_hash ~ '^\{bcrypt\}\$2[aby]\$(1[0-4])\$[./A-Za-z0-9]{53}$'),
    criada_em TIMESTAMPTZ NOT NULL
);
CREATE TABLE tokens_ativacao (
    id UUID PRIMARY KEY,
    conta_id UUID NOT NULL REFERENCES contas(id) ON DELETE CASCADE,
    finalidade VARCHAR(20) NOT NULL CHECK (finalidade='ATIVACAO'),
    token_hash CHAR(64) NOT NULL UNIQUE CHECK(token_hash ~ '^[0-9a-f]{64}$'),
    estado VARCHAR(10) NOT NULL CHECK(estado IN ('ATIVO','CONSUMIDO','REVOGADO','EXPIRADO')),
    criado_em TIMESTAMPTZ NOT NULL,
    expira_em TIMESTAMPTZ NOT NULL CHECK(expira_em>criado_em),
    encerrado_em TIMESTAMPTZ,
    CHECK((estado='ATIVO')=(encerrado_em IS NULL))
);
CREATE UNIQUE INDEX uk_token_ativo_conta ON tokens_ativacao(conta_id,finalidade) WHERE estado='ATIVO';
CREATE INDEX ix_tokens_expiracao ON tokens_ativacao(expira_em) WHERE estado='ATIVO';
CREATE TABLE auditoria_ativacao (
    id UUID PRIMARY KEY,
    conta_id UUID NOT NULL,
    operacao VARCHAR(24) NOT NULL CHECK(operacao IN ('EMISSAO','REEMISSAO','REVOGACAO','ATIVACAO')),
    resultado VARCHAR(24) NOT NULL,
    ocorrido_em TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_auditoria_ativacao_conta ON auditoria_ativacao(conta_id,ocorrido_em);
CREATE FUNCTION conferir_credencial_conta() RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE alvo UUID; estado VARCHAR(20); quantidade BIGINT;
BEGIN
    IF TG_TABLE_NAME='contas' THEN alvo=COALESCE(NEW.id,OLD.id); ELSE alvo=COALESCE(NEW.conta_id,OLD.conta_id); END IF;
    SELECT estado_ativacao INTO estado FROM contas WHERE id=alvo;
    IF estado IS NULL THEN RETURN NULL; END IF;
    SELECT count(*) INTO quantidade FROM credenciais WHERE conta_id=alvo;
    IF (estado='ATIVA' AND quantidade<>1) OR (estado='PENDENTE_ATIVACAO' AND quantidade<>0) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='CREDENCIAL_ESTADO_INVALIDO';
    END IF;
    RETURN NULL;
END $$;
CREATE CONSTRAINT TRIGGER ct_credencial_conta AFTER INSERT OR UPDATE ON contas
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION conferir_credencial_conta();
CREATE CONSTRAINT TRIGGER ct_credencial_estado AFTER INSERT OR UPDATE OR DELETE ON credenciais
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION conferir_credencial_conta();
REVOKE ALL ON credenciais,tokens_ativacao,auditoria_ativacao FROM PUBLIC;
