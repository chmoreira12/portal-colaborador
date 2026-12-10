CREATE TABLE pessoas (
    id UUID NOT NULL,
    nome VARCHAR(150) NOT NULL,
    cpf VARCHAR(11) NOT NULL,
    email_corporativo VARCHAR(254) NOT NULL,
    matricula VARCHAR(40) NOT NULL,
    cargo VARCHAR(100) NOT NULL,
    setor_id UUID,
    data_admissao DATE NOT NULL,
    telefone VARCHAR(16),
    situacao VARCHAR(7) NOT NULL,
    papel VARCHAR(11) NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    versao BIGINT NOT NULL,
    versao_integracao BIGINT NOT NULL DEFAULT 1,

    CONSTRAINT pk_pessoas PRIMARY KEY (id),
    CONSTRAINT uk_pessoas_cpf UNIQUE (cpf),
    CONSTRAINT uk_pessoas_matricula UNIQUE (matricula),
    CONSTRAINT uk_pessoas_email_corporativo UNIQUE (email_corporativo),
    CONSTRAINT fk_pessoas_setor FOREIGN KEY (setor_id) REFERENCES setores (id),
    CONSTRAINT ck_pessoas_nome CHECK (
        nome = btrim(nome) AND nome ~ '[^[:space:]]'
    ),
    CONSTRAINT ck_pessoas_cpf CHECK (cpf COLLATE "C" ~ '^[0-9]{11}$'),
    CONSTRAINT ck_pessoas_email_corporativo CHECK (
        email_corporativo = btrim(email_corporativo)
        AND email_corporativo = lower(email_corporativo)
        AND email_corporativo ~ '[^[:space:]]'
    ),
    CONSTRAINT ck_pessoas_matricula CHECK (matricula COLLATE "C" ~ '^[A-Z0-9_-]{1,40}$'),
    CONSTRAINT ck_pessoas_cargo CHECK (
        cargo = btrim(cargo) AND cargo ~ '[^[:space:]]'
    ),
    CONSTRAINT ck_pessoas_telefone CHECK (
        telefone IS NULL OR telefone COLLATE "C" ~ '^[+][1-9][0-9]{1,14}$'
    ),
    CONSTRAINT ck_pessoas_situacao CHECK (situacao IN ('ATIVO', 'INATIVO')),
    CONSTRAINT ck_pessoas_papel CHECK (papel IN ('GERENTE', 'COLABORADOR')),
    CONSTRAINT ck_pessoas_setor_obrigatorio CHECK (papel <> 'COLABORADOR' OR setor_id IS NOT NULL),
    CONSTRAINT ck_pessoas_versao CHECK (versao >= 0),
    CONSTRAINT ck_pessoas_versao_integracao CHECK (versao_integracao >= 1)
);

CREATE INDEX idx_pessoas_setor_id ON pessoas (setor_id);
