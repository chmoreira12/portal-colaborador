CREATE TABLE notificacoes_convite (
    id UUID PRIMARY KEY,
    conta_id UUID NOT NULL REFERENCES contas(id) ON DELETE CASCADE,
    token_id UUID NOT NULL UNIQUE REFERENCES tokens_ativacao(id) ON DELETE CASCADE,
    estado VARCHAR(10) NOT NULL CHECK(estado IN ('PENDENTE','ENVIANDO','ENVIADO','FALHA','CANCELADO')),
    cifra BYTEA,
    nonce BYTEA CHECK(nonce IS NULL OR octet_length(nonce)=12),
    versao_chave VARCHAR(40) NOT NULL,
    destinatario_hash CHAR(64) NOT NULL CHECK(destinatario_hash ~ '^[0-9a-f]{64}$'),
    tentativas INT NOT NULL DEFAULT 0 CHECK(tentativas BETWEEN 0 AND 4),
    proxima_em TIMESTAMPTZ NOT NULL,
    lease_id UUID,
    lease_ate TIMESTAMPTZ,
    criada_em TIMESTAMPTZ NOT NULL,
    enviada_em TIMESTAMPTZ,
    ultimo_codigo VARCHAR(40),
    CHECK((estado IN ('PENDENTE','ENVIANDO'))=(cifra IS NOT NULL AND nonce IS NOT NULL)),
    CHECK((estado='ENVIANDO')=(lease_id IS NOT NULL AND lease_ate IS NOT NULL)),
    CHECK((estado='ENVIADO')=(enviada_em IS NOT NULL))
);
CREATE INDEX ix_notificacoes_elegiveis ON notificacoes_convite(proxima_em,criada_em) WHERE estado='PENDENTE';
CREATE INDEX ix_notificacoes_leases ON notificacoes_convite(lease_ate) WHERE estado='ENVIANDO';
REVOKE ALL ON notificacoes_convite FROM PUBLIC;
