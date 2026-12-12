CREATE TABLE protecoes_pessoa (
    pessoa_id UUID PRIMARY KEY,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE contas (
    id UUID PRIMARY KEY,
    pessoa_id UUID NOT NULL REFERENCES protecoes_pessoa(pessoa_id),
    email_corporativo VARCHAR(254) NOT NULL,
    papel VARCHAR(11) NOT NULL,
    situacao_cadastral VARCHAR(7) NOT NULL,
    estado_ativacao VARCHAR(20) NOT NULL,
    versao_observada BIGINT NOT NULL,
    versao_seguranca_efetivada BIGINT NOT NULL DEFAULT 0,
    versao BIGINT NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    alterado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_contas_pessoa UNIQUE(pessoa_id),
    CONSTRAINT uk_contas_email UNIQUE(email_corporativo),
    CONSTRAINT ck_contas_email CHECK(email_corporativo=lower(btrim(email_corporativo)) AND email_corporativo ~ '^[^[:space:]]+@[^[:space:]]+$'),
    CONSTRAINT ck_contas_papel CHECK(papel IN ('GERENTE','COLABORADOR')),
    CONSTRAINT ck_contas_situacao CHECK(situacao_cadastral IN ('ATIVO','INATIVO')),
    CONSTRAINT ck_contas_ativacao CHECK(estado_ativacao IN ('PENDENTE_ATIVACAO','ATIVA')),
    CONSTRAINT ck_contas_versoes CHECK(versao_observada>=1 AND versao_seguranca_efetivada>=0 AND versao>=0)
);
CREATE TABLE restricoes_pessoa (
    id UUID PRIMARY KEY,
    pessoa_id UUID NOT NULL REFERENCES protecoes_pessoa(pessoa_id),
    tipo VARCHAR(16) NOT NULL CHECK(tipo IN ('CADASTRAL','SEGURANCA')),
    versao_fence BIGINT NOT NULL CHECK(versao_fence>=0),
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX ix_restricoes_pessoa ON restricoes_pessoa(pessoa_id);
