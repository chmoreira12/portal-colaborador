CREATE TABLE auditoria_recuperacao (
    id UUID PRIMARY KEY,
    operacao_id UUID NOT NULL REFERENCES recuperacoes_kafka(operacao_id),
    recurso VARCHAR(200) NOT NULL,
    responsavel VARCHAR(120) NOT NULL,
    motivo VARCHAR(40) NOT NULL,
    resultado VARCHAR(40) NOT NULL,
    criada_em TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp()
);
CREATE INDEX ix_auditoria_recuperacao_operacao ON auditoria_recuperacao(operacao_id);
REVOKE ALL ON auditoria_recuperacao FROM PUBLIC;
