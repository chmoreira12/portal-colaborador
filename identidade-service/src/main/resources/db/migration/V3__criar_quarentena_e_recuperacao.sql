CREATE TABLE quarentenas_pessoa (
    pessoa_id UUID PRIMARY KEY REFERENCES protecoes_pessoa(pessoa_id),
    estado VARCHAR(12) NOT NULL CHECK (estado IN ('ABERTA','RECUPERANDO','RESOLVIDA')),
    aberta_em TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp(),
    encerrada_em TIMESTAMPTZ,
    CHECK ((estado='RESOLVIDA') = (encerrada_em IS NOT NULL))
);
CREATE TABLE ocorrencias_kafka (
    id UUID PRIMARY KEY,
    topico VARCHAR(160) NOT NULL CHECK (topico='portal.pessoas.cadastro.v1'),
    particao INTEGER NOT NULL CHECK(particao>=0),
    offset_origem BIGINT NOT NULL CHECK(offset_origem>=0),
    pessoa_id UUID NOT NULL REFERENCES quarentenas_pessoa(pessoa_id),
    event_id UUID,
    aggregate_version BIGINT CHECK(aggregate_version>=1),
    payload TEXT CHECK(octet_length(payload)<=65536),
    hash_original CHAR(64) NOT NULL CHECK(hash_original ~ '^[0-9a-f]{64}$'),
    codigo VARCHAR(64) NOT NULL CHECK(codigo ~ '^[A-Z0-9_]+$'),
    origem VARCHAR(10) NOT NULL CHECK(origem IN ('ORIGEM','POSTERIOR')),
    estado_dlt VARCHAR(12) NOT NULL CHECK(estado_dlt IN ('PENDENTE','CONFIRMADA','NAO_EXIGIDA')),
    estado VARCHAR(10) NOT NULL DEFAULT 'PENDENTE' CHECK(estado IN ('PENDENTE','PROCESSADO')),
    criada_em TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp(),
    dlt_confirmada_em TIMESTAMPTZ,
    resolvida_em TIMESTAMPTZ,
    UNIQUE(topico,particao,offset_origem),
    CHECK((origem='ORIGEM' AND estado_dlt IN ('PENDENTE','CONFIRMADA')) OR (origem='POSTERIOR' AND estado_dlt='NAO_EXIGIDA')),
    CHECK((estado_dlt='CONFIRMADA') = (dlt_confirmada_em IS NOT NULL)),
    CHECK((estado='PROCESSADO') = (resolvida_em IS NOT NULL))
);
CREATE INDEX ix_ocorrencias_pessoa_pendentes ON ocorrencias_kafka(pessoa_id,particao,offset_origem) WHERE estado='PENDENTE';
CREATE TABLE particoes_suspensas (
    topico VARCHAR(160) NOT NULL CHECK(topico='portal.pessoas.cadastro.v1'),
    particao INTEGER NOT NULL CHECK(particao>=0),
    offset_bloqueado BIGINT NOT NULL CHECK(offset_bloqueado>=0),
    codigo VARCHAR(64) NOT NULL CHECK(codigo ~ '^[A-Z0-9_]+$'),
    estado VARCHAR(10) NOT NULL DEFAULT 'SUSPENSA' CHECK(estado IN ('SUSPENSA','LIBERADA')),
    criada_em TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp(),
    liberada_em TIMESTAMPTZ,
    PRIMARY KEY(topico,particao),
    CHECK((estado='LIBERADA') = (liberada_em IS NOT NULL))
);
CREATE TABLE recuperacoes_kafka (
    operacao_id UUID PRIMARY KEY,
    recurso VARCHAR(200) NOT NULL,
    responsavel VARCHAR(120) NOT NULL,
    motivo VARCHAR(40) NOT NULL,
    resultado VARCHAR(40) NOT NULL,
    criada_em TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp()
);
CREATE FUNCTION preservar_material_kafka() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.id,NEW.topico,NEW.particao,NEW.offset_origem,NEW.pessoa_id,NEW.event_id,NEW.aggregate_version,NEW.payload,NEW.hash_original,NEW.codigo,NEW.origem,NEW.criada_em)
        IS DISTINCT FROM ROW(OLD.id,OLD.topico,OLD.particao,OLD.offset_origem,OLD.pessoa_id,OLD.event_id,OLD.aggregate_version,OLD.payload,OLD.hash_original,OLD.codigo,OLD.origem,OLD.criada_em) THEN
        RAISE EXCEPTION USING ERRCODE='23514', MESSAGE='MATERIAL_KAFKA_IMUTAVEL';
    END IF;
    RETURN NEW;
END; $$;
CREATE TRIGGER trg_material_kafka_imutavel BEFORE UPDATE ON ocorrencias_kafka FOR EACH ROW EXECUTE FUNCTION preservar_material_kafka();
REVOKE ALL ON quarentenas_pessoa,ocorrencias_kafka,particoes_suspensas,recuperacoes_kafka FROM PUBLIC;
