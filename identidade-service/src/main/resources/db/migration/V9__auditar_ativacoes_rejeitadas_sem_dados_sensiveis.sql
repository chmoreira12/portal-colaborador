ALTER TABLE auditoria_ativacao ALTER COLUMN conta_id DROP NOT NULL;
ALTER TABLE auditoria_ativacao ADD COLUMN codigo VARCHAR(40) NOT NULL DEFAULT 'OPERACAO_CONCLUIDA';
ALTER TABLE auditoria_ativacao ADD CONSTRAINT ck_auditoria_ativacao_resultado CHECK (
    (resultado='CONCLUIDA' AND conta_id IS NOT NULL AND codigo='OPERACAO_CONCLUIDA')
    OR (resultado='REJEITADA' AND operacao='ATIVACAO' AND codigo IN ('TOKEN_INVALIDO','SENHA_INVALIDA','FALHA_INTERNA'))
);
