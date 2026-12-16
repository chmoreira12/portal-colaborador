# Registro de decisões arquiteturais — Portal do Colaborador

**Base:** commit `7c531587bada2ef1c94eabcf8111f419b097efb5`, branch `main`, consultado em 2026-11-28.

ADRs 001–013 consolidados em M00.04; ADR-014 acrescentado na M02.01 antes da implementação cadastral e ADR-015 na M02.02 antes dos DTOs/Mapper. Status Aceita representa escolha de arquitetura, não implementação ou validação. Nos registros iniciais, alternativas foram explicitadas retrospectivamente a partir das decisões vigentes; não constituem histórico de experimentos ou benchmarks. A documentação oficial e AGENTS permanecem fontes normativas; não usar ADR para redefinir requisitos silenciosamente.

| ADR | Decisão | Marco(s) | Status |
|---|---|---|---|
| [001](ADR-001-fronteiras-e-persistencia.md) | Microsserviços por domínio e persistência isolada | M01–M07 | Aceita |
| [002](ADR-002-stack-java-e-organizacao.md) | Java 21, Spring Boot 4 e arquitetura interna | M01 | Aceita |
| [003](ADR-003-contratos-rest-e-gateway.md) | REST versionado, Gateway e comunicação HTTP | M02–M07 | Aceita |
| [004](ADR-004-kafka-outbox-e-inbox.md) | Kafka, Transactional Outbox e consumo idempotente | M02–M03, M07 | Aceita |
| [005](ADR-005-jwt-sessoes-e-oauth2.md) | JWT, sessões revogáveis e OAuth2 interno | M03–M04, M07 | Aceita |
| [006](ADR-006-bcrypt-e-credenciais.md) | BCrypt e ciclo seguro de credenciais | M03–M04, M07 | Aceita |
| [007](ADR-007-saga-e-continuidade-administrativa.md) | Saga Orquestrada e proteção do último gerente | M03, M07 | Aceita |
| [008](ADR-008-redis-cache-e-rate-limiting.md) | Redis para cache e proteção contra abuso | M04, M06 | Aceita |
| [009](ADR-009-angular-e-seguranca-do-cliente.md) | Angular SPA e armazenamento de credenciais | M04, M08 | Aceita |
| [010](ADR-010-testes-e-quality-gates.md) | Testes automatizados e Quality Gates | M01–M12 | Aceita |
| [011](ADR-011-observabilidade.md) | Observabilidade distribuída e diagnóstico | M01–M02, M09 | Aceita |
| [012](ADR-012-kubernetes-aws-e-terraform.md) | Docker, Kubernetes, Helm e AWS com Terraform | M01, M10–M12 | Aceita |
| [013](ADR-013-ci-cd-e-promocao.md) | CI/CD e promoção imutável de releases | M01, M09–M12 | Aceita |
| [014](ADR-014-modelagem-cadastral.md) | Setor e Pessoa, sem herança e com unicidade global entre papéis | M02 | Aceita; implementação incremental |
| [015](ADR-015-mapstruct-e-dtos.md) | MapStruct e DTOs em Java Records | M02.02 | Aceita; geração, compilação e testes aprovados em bb330bd |
| [016](ADR-016-concorrencia-setores.md) | Versão cadastral, bloqueio de escrita e protocolo de associação a setor | M02.02–M02.03 | Aceita; Setor integrado aprovado em f26581f; aplicação a pessoas aprovada em 30685ef |
| [017](ADR-017-dominio-pessoas-e-locks.md) | Núcleo interno não sensível e ordem Pessoa → Setor de destino | M02.03 | Aceita; domínio integrado aprovado em 30685ef |
| [018](ADR-018-outbox-e-idempotencia.md) | Outbox e comandos idempotentes locais | M02.04 | Aceita; M02.04 aprovada em 9bfcab5 |
| [019](ADR-019-http-isolado-e-contratos.md) | Controllers fora do scan e contratos HTTP em testes isolados | M02.05 | Aceita; CI pendente |

## Manutenção

- Novas decisões significativas recebem próximo número disponível, título, data, status, contexto, decisão, alternativas, consequências e referências. Não criar ADR para cada parâmetro ordinário.
- Ao substituir decisão aceita, registrar novo ADR, marcar anterior como Substituída e incluir referência cruzada; manter histórico. Proposta não aprovada permanece Proposta ou Rejeitada, conforme o caso.
- Atualizar documentos normativos e `../08-PROGRESSO.md` no mesmo incremento; conflitos devem ser explicitados e tratados conforme `../../AGENTS.md`.
- Validar versões, parâmetros, custos e comportamento no marco pertinente. Não registrar decisões como implementadas sem evidência. Alterações externas dependem de autorização do usuário.

## Referências complementares

- AWS Prescriptive Guidance — ADRs: https://docs.aws.amazon.com/prescriptive-guidance/latest/architectural-decision-records/
- AWS — Transactional Outbox: https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/transactional-outbox.html
- AWS — Saga Orchestration: https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/saga-orchestration.html
- Spring Boot — requisitos: https://docs.spring.io/spring-boot/system-requirements.html
- OWASP — Password Storage: https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- AWS EKS — boas práticas: https://docs.aws.amazon.com/eks/latest/best-practices/
- Terraform — backend S3: https://developer.hashicorp.com/terraform/language/backend/s3

- [ADR-020 — Publicação recuperável do Outbox](ADR-020-outbox-publicacao-recuperavel.md): lease, SKIP LOCKED, fencing e limites de entrega; aprovado em16ea815/run49007205144 conforme mentor.

- [ADR-021 — Identidade, proteção por pessoa e Inbox](ADR-021-identidade-inbox-e-provisionamento.md): estados independentes e locks; aprovado no estado integrado16032bc/run49150730669.

- [ADR-022 — Retry, quarentena e recuperação](ADR-022-kafka-quarentena-e-recuperacao.md): fronteiras transacionais, material restrito, DLT confirmada e isolamento; aprovado no estado integrado d7dcda0/run49183866657, conforme mentor.

### Encerramento M03.03 e início do Bloco08

Mentor confirmou d7dcda0d9079d63aabbed1abc1a05ecb18ca64ab/run49183866657 tentativa1 SUCCESS:413 testes (349 cadastrais,63 identidade,1 distribuído), zero falhas/erros/ignorados, Docker Build, Trivy e Sonar Quality Gate aprovados. Aprovação integrada, sem atribuir execução individual aos commits. M03.03 CONCLUÍDA; M03.04 EM ANDAMENTO. Provisionamento pendente não equivale a ativação/autenticação/autorização. Bloco08 autorizado nos incrementos112–122, com validações locais sequenciais, sem push/M03.05/M04.

- [ADR-023 — Credenciais e convites](ADR-023-credenciais-convites-e-notificacoes.md): validado no estado integrado a350472/run49195227527 tentativa3, conforme mentor.

- [ADR-024 — Bootstrap e continuidade](ADR-024-bootstrap-e-continuidade-administrativa.md): validado no estado integrado c67d1b5/run49295505656, 488 testes e gates, origem mentor.

- [ADR-025 — Autenticação, JWT, sessões e refresh](ADR-025-autenticacao-jwt-sessoes-e-refresh.md): M04.01 concluída em e8feff8/run49433447509,549 testes e gates aprovados pelo mentor.

- [ADR-026 — Authorization Server e clientes de serviço](ADR-026-authorization-server-e-clientes-de-servico.md): implementada e validada localmente na M04.02; emissão, invalidação, HTTP interno e resiliência; aprovação integrada remota pendente.

- [ADR-027 — Resource Server e autorização de usuário](ADR-027-resource-server-e-autorizacao-de-usuario.md): em implementação na M04.03;12A–12E aprovados no PR#1,12F consolidação distribuída implementada aguardando CI integral.
