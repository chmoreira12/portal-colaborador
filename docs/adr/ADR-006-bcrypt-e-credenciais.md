# ADR-006 — BCrypt e ciclo seguro de credenciais

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M03–M04, M07

## Contexto

O portal precisa armazenar senhas de modo resistente a ataques offline e oferecer convites e recuperação de uso único, com foco em práticas Java consolidadas.

## Decisão

- `DelegatingPasswordEncoder` com BCrypt padrão, `{bcrypt}`, salt automático e custo inicial 12 (mínimo 10, validar desempenho). Senha com mínimo 15 caracteres, máximo 72 bytes UTF-8; rejeitar excesso sem truncamento e senhas comuns/comprometidas conforme segurança.
- Convites 24 h e recuperação 15 min, tokens opacos de 256 bits via SecureRandom, SHA-256 para armazenamento, uso único/revogação transacional. Troca/recuperação revoga todas as sessões; não ativa conta indevidamente nem cria login automático.
- Spring Boot Mail/SMTP, Mailpit local e SES em produção; fila persistente, payload sensível temporário protegido e sem tokens em Kafka/logs.

## Alternativas consideradas

- Argon2id: alternativa moderna, resistente a ataques com memória intensiva e preferida em orientações OWASP para sistemas novos; BCrypt foi escolhido pela maturidade e familiaridade no ecossistema alvo, não por superioridade criptográfica.
- Hash rápido ou senha reversível: inadequado para armazenamento de senhas. Envio síncrono de e-mail sem persistência: risco de perda e acoplamento com SMTP.

## Consequências e validação

- Compatibilidade com mecanismos Spring e possibilidade de evolução via identificador do encoder; limite de 72 bytes deve ser aplicado no backend sem truncamento.
- Ajustar custo com benchmark e manter controles antiabuso. Reavaliar algoritmo se política de segurança/risco exigir.
- Testar concorrência de consumo, não enumeração, expiração, revogação, reenvio e falha SMTP.

## Referências normativas

- [04-SEGURANCA.md §§6–7,12](../04-SEGURANCA.md)
- [05-CONTRATOS.md §§6–7](../05-CONTRATOS.md)
- [06-TESTES.md §7](../06-TESTES.md)
- [09-OPERACAO.md §§6,12](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
