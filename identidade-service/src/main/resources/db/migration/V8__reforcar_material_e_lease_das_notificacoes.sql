ALTER TABLE notificacoes_convite ADD CONSTRAINT ck_notificacao_material_integral CHECK (
    (estado IN ('PENDENTE','ENVIANDO') AND cifra IS NOT NULL AND nonce IS NOT NULL AND octet_length(cifra)=59)
    OR (estado NOT IN ('PENDENTE','ENVIANDO') AND cifra IS NULL AND nonce IS NULL)
);
ALTER TABLE notificacoes_convite ADD CONSTRAINT ck_notificacao_lease_integral CHECK (
    (estado='ENVIANDO' AND lease_id IS NOT NULL AND lease_ate IS NOT NULL)
    OR (estado<>'ENVIANDO' AND lease_id IS NULL AND lease_ate IS NULL)
);
ALTER TABLE notificacoes_convite ADD CONSTRAINT ck_notificacao_versao_chave CHECK (versao_chave ~ '^[A-Za-z0-9_-]{1,40}$');
CREATE INDEX ix_notificacoes_conta_pendente ON notificacoes_convite(conta_id) WHERE estado IN ('PENDENTE','ENVIANDO');
