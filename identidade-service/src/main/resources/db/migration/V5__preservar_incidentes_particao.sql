CREATE TABLE incidentes_particao (
    topico VARCHAR(160) NOT NULL CHECK(topico='portal.pessoas.cadastro.v1'),
    particao INTEGER NOT NULL CHECK(particao>=0),
    offset_origem BIGINT NOT NULL CHECK(offset_origem>=0),
    codigo VARCHAR(64) NOT NULL CHECK(codigo ~ '^[A-Z0-9_]+$'),
    criada_em TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp(),
    resolvida_em TIMESTAMPTZ,
    PRIMARY KEY(topico,particao,offset_origem)
);
REVOKE ALL ON incidentes_particao FROM PUBLIC;
INSERT INTO incidentes_particao(topico,particao,offset_origem,codigo,criada_em,resolvida_em)
SELECT topico,particao,offset_bloqueado,codigo,criada_em,liberada_em FROM particoes_suspensas;
