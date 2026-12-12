ALTER TABLE eventos_outbox DROP CONSTRAINT ck_outbox_cadastro;
ALTER TABLE eventos_outbox
    ADD COLUMN tentativas BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN proxima_tentativa TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN aquisicao_token UUID,
    ADD COLUMN lease_expira_em TIMESTAMP WITH TIME ZONE,
    ADD COLUMN publicado_em TIMESTAMP WITH TIME ZONE,
    ADD COLUMN ultima_falha VARCHAR(32),
    ADD CONSTRAINT ck_outbox_cadastro CHECK (versao_integracao = 1),
    ADD CONSTRAINT ck_outbox_tentativas CHECK (tentativas >= 0),
    ADD CONSTRAINT ck_outbox_estado CHECK (
        (estado = 'PENDENTE' AND aquisicao_token IS NULL AND lease_expira_em IS NULL AND publicado_em IS NULL)
        OR (estado = 'EM_ENVIO' AND aquisicao_token IS NOT NULL AND lease_expira_em IS NOT NULL AND publicado_em IS NULL)
        OR (estado = 'PUBLICADO' AND aquisicao_token IS NULL AND lease_expira_em IS NULL AND publicado_em IS NOT NULL)),
    ADD CONSTRAINT ck_outbox_falha CHECK (ultima_falha IS NULL OR ultima_falha IN
        ('KAFKA_INDISPONIVEL', 'ACK_INCERTO', 'CONTRATO_INVALIDO', 'CONFIRMACAO_FALHOU', 'ENVIO_INTERROMPIDO'));
DROP INDEX ix_outbox_pendentes;
CREATE INDEX ix_outbox_elegiveis ON eventos_outbox (proxima_tentativa, registrado_em, event_id)
    WHERE estado <> 'PUBLICADO';
CREATE INDEX ix_outbox_retencao ON eventos_outbox (publicado_em, event_id) WHERE estado = 'PUBLICADO';
-- Payload e metadados originais continuam protegidos pelo trigger da V3.
