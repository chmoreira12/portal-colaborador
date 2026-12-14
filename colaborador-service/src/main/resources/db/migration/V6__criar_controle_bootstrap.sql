CREATE TABLE controle_bootstrap (
    id SMALLINT PRIMARY KEY CHECK(id=1),
    estado VARCHAR(20) NOT NULL CHECK(estado IN ('NAO_INICIALIZADO','INICIALIZADO')),
    operacao_id UUID UNIQUE,
    pessoa_id UUID REFERENCES pessoas(id),
    evento_id UUID,
    concluido_em TIMESTAMPTZ,
    responsavel VARCHAR(120),
    chave_versao VARCHAR(40),
    impressao BYTEA CHECK(impressao IS NULL OR octet_length(impressao)=32),
    canonicalizacao SMALLINT CHECK(canonicalizacao IS NULL OR canonicalizacao=1),
    CONSTRAINT ck_bootstrap_integral CHECK (
        (estado='NAO_INICIALIZADO' AND operacao_id IS NULL AND pessoa_id IS NULL AND evento_id IS NULL AND concluido_em IS NULL AND responsavel IS NULL AND chave_versao IS NULL AND impressao IS NULL AND canonicalizacao IS NULL)
        OR (estado='INICIALIZADO' AND operacao_id IS NOT NULL AND pessoa_id IS NOT NULL AND evento_id IS NOT NULL AND concluido_em IS NOT NULL AND responsavel IS NOT NULL AND chave_versao IS NOT NULL AND impressao IS NOT NULL AND canonicalizacao=1))
);
INSERT INTO controle_bootstrap(id,estado) VALUES (1,'NAO_INICIALIZADO');
CREATE TABLE auditoria_bootstrap (
    id UUID PRIMARY KEY,
    operacao_id UUID,
    responsavel VARCHAR(120),
    resultado VARCHAR(40) NOT NULL,
    pessoa_id UUID,
    evento_id UUID,
    ocorrido_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_auditoria_bootstrap_operacao ON auditoria_bootstrap(operacao_id,ocorrido_em);
CREATE FUNCTION proteger_bootstrap_concluido() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF OLD.estado='INICIALIZADO' THEN
        IF TG_OP='DELETE' THEN RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='BOOTSTRAP_IMUTAVEL'; END IF;
        IF NEW IS DISTINCT FROM OLD THEN RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='BOOTSTRAP_IMUTAVEL'; END IF;
    END IF;
    IF TG_OP='DELETE' THEN RETURN OLD; END IF;
    RETURN NEW;
END $$;
CREATE TRIGGER trg_bootstrap_imutavel BEFORE UPDATE OR DELETE ON controle_bootstrap FOR EACH ROW EXECUTE FUNCTION proteger_bootstrap_concluido();
REVOKE ALL ON controle_bootstrap,auditoria_bootstrap FROM PUBLIC;
