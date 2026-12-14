CREATE TABLE controle_administrativo (
    id SMALLINT PRIMARY KEY CHECK (id=1),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO controle_administrativo(id) VALUES (1);
CREATE TABLE auditoria_continuidade (
    id UUID PRIMARY KEY,
    pessoa_id UUID NOT NULL,
    restricao_id UUID NOT NULL UNIQUE REFERENCES restricoes_pessoa(id),
    resultado VARCHAR(24) NOT NULL CHECK (resultado='RESTRICAO_APLICADA'),
    ocorrido_em TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_auditoria_continuidade_pessoa ON auditoria_continuidade(pessoa_id,ocorrido_em);
REVOKE ALL ON controle_administrativo, auditoria_continuidade FROM PUBLIC;
