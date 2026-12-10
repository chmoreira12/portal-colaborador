CREATE TABLE setores (
    id UUID NOT NULL,
    nome VARCHAR(150) NOT NULL,
    sigla VARCHAR(20) NOT NULL,
    descricao VARCHAR(500),
    situacao VARCHAR(7) NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao BIGINT NOT NULL,

    CONSTRAINT pk_setores PRIMARY KEY (id),
    CONSTRAINT uk_setores_sigla UNIQUE (sigla),
    CONSTRAINT ck_setores_nome CHECK (
        nome = btrim(nome) AND char_length(nome) BETWEEN 1 AND 150
        AND nome ~ '[^[:space:]]'
    ),
    CONSTRAINT ck_setores_sigla CHECK (sigla COLLATE "C" ~ '^[A-Z0-9_-]{1,20}$'),
    CONSTRAINT ck_setores_descricao CHECK (
        descricao IS NULL OR (
            descricao = btrim(descricao) AND char_length(descricao) BETWEEN 1 AND 500
        )
    ),
    CONSTRAINT ck_setores_situacao CHECK (situacao IN ('ATIVO', 'INATIVO')),
    CONSTRAINT ck_setores_versao CHECK (versao >= 0)
);
