CREATE TABLE eventos_outbox (
    event_id UUID PRIMARY KEY,
    pessoa_id UUID NOT NULL REFERENCES pessoas(id),
    versao_integracao BIGINT NOT NULL,
    ocorrido_em TIMESTAMP WITH TIME ZONE NOT NULL,
    registrado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    payload JSONB NOT NULL,
    estado VARCHAR(12) NOT NULL DEFAULT 'PENDENTE',
    CONSTRAINT uk_outbox_pessoa_versao UNIQUE (pessoa_id, versao_integracao),
    CONSTRAINT ck_outbox_cadastro CHECK (versao_integracao = 1 AND estado = 'PENDENTE'),
    CONSTRAINT ck_outbox_payload CHECK ((
        jsonb_typeof(payload) = 'object'
        AND payload ?& ARRAY['eventId','eventType','schemaVersion','occurredAt','producer','pessoaId','aggregateVersion','operationId','data']
        AND payload - ARRAY['eventId','eventType','schemaVersion','occurredAt','producer','pessoaId','aggregateVersion','operationId','data'] = '{}'::jsonb
        AND payload->>'eventId' = event_id::text
        AND payload->>'pessoaId' = pessoa_id::text
        AND payload->>'eventType' = 'PESSOA_CADASTRADA'
        AND payload->'schemaVersion' = '1'::jsonb
        AND payload->>'producer' = 'colaborador-service'
        AND payload->'aggregateVersion' = to_jsonb(versao_integracao)
        AND payload->'operationId' = 'null'::jsonb
        AND (payload->>'occurredAt')::timestamptz = ocorrido_em
        AND payload->>'occurredAt' LIKE '%Z'
        AND jsonb_typeof(payload->'data') = 'object'
        AND (payload->'data') ?& ARRAY['papel','emailCorporativo','situacao']
        AND (payload->'data') - ARRAY['papel','emailCorporativo','situacao'] = '{}'::jsonb
        AND payload->'data'->>'papel' IN ('GERENTE','COLABORADOR')
        AND payload->'data'->>'situacao' IN ('ATIVO','INATIVO')
        AND jsonb_typeof(payload->'data'->'emailCorporativo') = 'string'
        AND char_length(payload->'data'->>'emailCorporativo') BETWEEN 3 AND 254
        AND payload->'data'->>'emailCorporativo' = lower(payload->'data'->>'emailCorporativo')
    ) IS TRUE)
);
CREATE INDEX ix_outbox_pendentes ON eventos_outbox (registrado_em, event_id) WHERE estado = 'PENDENTE';

-- O payload e seus identificadores não podem mudar em retentativas/publicação futura.
CREATE FUNCTION proteger_payload_outbox() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF ROW(NEW.event_id, NEW.pessoa_id, NEW.versao_integracao, NEW.ocorrido_em, NEW.registrado_em, NEW.payload)
       IS DISTINCT FROM ROW(OLD.event_id, OLD.pessoa_id, OLD.versao_integracao, OLD.ocorrido_em, OLD.registrado_em, OLD.payload) THEN
        RAISE EXCEPTION 'Metadados imutáveis do Outbox' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER trg_outbox_imutavel BEFORE UPDATE ON eventos_outbox
FOR EACH ROW EXECUTE FUNCTION proteger_payload_outbox();
