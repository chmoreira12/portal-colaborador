# ADR-023 — Credenciais, convites e notificações persistentes

**Status:** Aceita e validada no estado integrado a350472/run49195227527, tentativa3, conforme mentor. Tentativas1/2 tiveram HTTP429 externo, sem mudança de código.
**Marco:** M03.04
**Data:** 2026-12-13

## Decisão

BCrypt via DelegatingPasswordEncoder, custo12/mínimo10, salt aleatório e prefixo{bcrypt}. Argon2id oferece resistência adicional a hardware paralelo, mas BCrypt é a decisão aprovada de interoperabilidade/maturidade. Limite72bytes UTF-8 rejeitado antes do encoder; mínimo15 pontos de códigoUnicode, sem trim. Lista local100mil SecLists/MIT, versão/checksum documentados, sem consultas externas de senhas.

Token256bits URL-safe, finalidade/conta, SHA-256 persistido: alta entropia permite hash rápido sem enfraquecer segredo. Material necessário ao SMTP terá AES-256-GCM nativo, nonce96bits/tag128bits/AAD por registro/finalidade, chave externa versionada. Não usar criptografia própria nem fallback em claro.

Ordem de locks: âncora pessoa → quarentena/restrições → Conta/Inbox → credencial/token → notificação → auditoria. Toda emissão/ativação ocorre na transação PostgreSQL; recuperação RECUPERANDO ainda impede convite. SMTP fora de transação, aquisição por lease/token e confirmação condicionada. Aceitação SMTP não é leitura/entrega final; janela pós-ACK permite duplicação física do mesmo convite (at-least-once). Revogação posterior pode concorrer com envio, mas token deve permanecer inútil.

Nenhum endpoint público, JWT/sessão, recuperação de senha ou controles M04 são antecipados. Gestão externa de chaves, autorização operacional, retenção/LGPD e logs do PostgreSQL continuam requisitos antes de produção.

## Fontes

- https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
- https://docs.spring.io/spring-boot/reference/io/email.html
- https://docs.oracle.com/en/java/javase/21/docs/api/java.base/javax/crypto/Cipher.html

## Consequências e implementação

V6–V9 preservam schema anterior; constraint diferida exige exatamente uma credencial emATIVA e nenhuma emPENDENTE. Versionamento local de Conta avança na ativação, sem mudar versão de integração/fences. Constraint do hash admite BCrypt10–14 atualmente; futura troca de algoritmo requer migration e decoder compatíveis, nunca truncamento ou hash sem identificador.

Token original só transita em memória e SMTP; banco contém hash ou cifraGCM temporária. AAD inclui notificação/conta/token/finalidade/versão, impede troca entre registros. Mapa externo de versões anteriores permite drenar pendências; perda de chave exige revogação/reemissão autorizada. ClasseMaterial usa cópias defensivas e toString protegido, sem semântica de record com arrays. Limpeza online não elimina imediatamente WAL/backups; retenção/gestão externa antes de produção.

Fila tem claim isolado, lease/fencing,4 tentativas e backoff; SMTP sem transação, confirmação condicional. Falha interna de persistência do convite suspende partição/offset em vez de culpar contrato válido. Reentrega não reemite, recuperaçãoRECUPERANDO não convida e somente reconciliação completa permite emissão.

Auditoria de mudanças é parte da transação. Rejeições são registradas após rollback em transação ordinária separada, sem entrada pessoal/conta presumida; falha dessa auditoria mantém rejeição e alerta. Métricas confirmadas após commit e sem dados pessoais. Não usar REQUIRES_NEW para criação de convite, @Async ou evento em memória como garantia.

Alternativas rejeitadas: senha inicial por e-mail; token em claro; SHA de senha em vez de função adaptativa; chave fixa; envioSMTP dentro da transação; nova geração de token a cada retry; pressupor exactly-once; desconsiderar quarentena parcial. Autenticação pública, autorização, abuso distribuído e implantação são posteriores. [Runbook](../09-OPERACAO.md), [testes](../06-TESTES.md).
