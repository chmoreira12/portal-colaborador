CREATE TABLE comandos_idempotentes (
    id UUID PRIMARY KEY,
    ator_id UUID NOT NULL,
    metodo VARCHAR(8) NOT NULL,
    recurso VARCHAR(100) NOT NULL,
    chave UUID NOT NULL,
    hash_entrada CHAR(64) NOT NULL,
    tipo_resultado VARCHAR(8) NOT NULL,
    estado VARCHAR(12) NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    concluido_em TIMESTAMP WITH TIME ZONE,
    expira_em TIMESTAMP WITH TIME ZONE,
    pessoa_id UUID REFERENCES pessoas(id),
    resposta JSONB,
    CONSTRAINT uk_idempotencia_escopo UNIQUE (ator_id, metodo, recurso, chave),
    CONSTRAINT ck_idempotencia_metodo CHECK (metodo IN ('POST','PUT')),
    CONSTRAINT ck_idempotencia_tipo CHECK (tipo_resultado IN ('PESSOA','SETOR')),
    CONSTRAINT ck_idempotencia_hash CHECK (hash_entrada ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_idempotencia_estado CHECK ((
        (estado = 'PENDENTE' AND resposta IS NULL AND concluido_em IS NULL AND expira_em IS NULL AND pessoa_id IS NULL)
        OR (estado = 'CONCLUIDA' AND jsonb_typeof(resposta) = 'object'
            AND concluido_em IS NOT NULL AND expira_em > concluido_em
            AND ((tipo_resultado = 'PESSOA' AND pessoa_id IS NOT NULL AND resposta->>'id' = pessoa_id::text)
                OR (tipo_resultado = 'SETOR' AND pessoa_id IS NULL)))
    ) IS TRUE)
);
CREATE INDEX ix_idempotencia_retencao ON comandos_idempotentes (expira_em, id) WHERE estado = 'CONCLUIDA';
