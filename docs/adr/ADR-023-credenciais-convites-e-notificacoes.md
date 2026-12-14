# ADR-023 — Credenciais, convites e notificações persistentes

**Status:** Aceita para implementação no Bloco08; validação integrada pendente.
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
