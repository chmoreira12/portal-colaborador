CREATE TABLE eventos_inbox (
    event_id UUID PRIMARY KEY,
    pessoa_id UUID NOT NULL REFERENCES protecoes_pessoa(pessoa_id),
    aggregate_version BIGINT NOT NULL CHECK(aggregate_version>=1),
    tipo_evento VARCHAR(40) NOT NULL CHECK(tipo_evento='PESSOA_CADASTRADA'),
    hash_conteudo CHAR(64) NOT NULL CHECK(hash_conteudo ~ '^[0-9a-f]{64}$'),
    processado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_inbox_pessoa_versao UNIQUE(pessoa_id,aggregate_version)
);
-- Nenhuma limpeza automática; horizonte mínimo 90 dias, sem apagar versões/fences.
