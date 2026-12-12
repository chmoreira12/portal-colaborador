# ADR-004 — Kafka, Transactional Outbox e consumo idempotente

**Status:** Aceita; publicação aprovada integradamente em16ea815. Consumo/Inbox implementados no Bloco06, aguardando CI; demais mecanismos permanecem planejados.
**Data do registro:** 2026-11-28  
**Marco(s):** M02–M03, M07

## Contexto

O cadastro inicia provisionamento de identidade e sincronização de eventos sem acesso cruzado a bancos. Persistir e publicar separadamente sem controle cria risco de perda ou duplicidade.

## Decisão

- Spring Kafka, tópico `portal.pessoas.cadastro.v1`, chave `pessoaId`, envelope JSON versionado e snapshot mínimo. Publicação com Outbox na mesma transação do negócio, Polling Publisher (1 s inicial, lote 100), controle por agregado e confirmação Kafka antes de marcar publicado.
- Consumo at-least-once com Inbox persistente, versão por agregado e efeitos na mesma transação local; offset após commit ou tratamento de falha durável. Duplicatas não repetem efeitos. Versionar schema JSON antes do produtor.
- Retry bloqueante limitado, DLT e quarentena durável por agregado, conforme contrato. Recuperação auditada mantém eventId e ordem; eventos não desbloqueiam contas ou concluem sagas isoladamente.

## Alternativas consideradas

- Publicar diretamente após gravar no banco: falha entre as duas operações pode perder o evento.
- CDC com Debezium/Kafka Connect: opção válida para escala e menor polling; aumenta a infraestrutura e a operação inicial.
- Transação distribuída PostgreSQL/Kafka: não adotada; idempotência do produtor Kafka sozinha não torna a operação fim a fim exatamente uma vez.

## Consequências e validação

- Publicação recuperável e redução de efeitos duplicados; consistência eventual, tabelas adicionais, monitoramento e possibilidade de duplicatas continuam existindo.
- Preservar eventos pendentes, leases, offsets e fences; testar crashes, ordem, DLT, reconciliação e retenção. Falha de quarentena ou DLT não autoriza avanço indevido do offset.
- Não usar mensagens para senhas, tokens, CPF ou matrícula.

## Referências normativas

- [03-ARQUITETURA.md §8](../03-ARQUITETURA.md)
- [05-CONTRATOS.md §§8–10](../05-CONTRATOS.md)
- [06-TESTES.md §8](../06-TESTES.md)
- [09-OPERACAO.md §§6,12](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.

**Avanço M02.04:** persistência Outbox e composição idempotente implementadas no
Bloco 03, aguardando CI (ADR-018). Publicação, ACK/lease, Inbox, Kafka, DLT e
provisionamento continuam planejados; esta entrega não valida publicação/consumo.

**Aprovação integrada M02.04:** 9bfcab5/run 48920754891 tentativa 2, 254 testes/gates conforme mentor. Publicação Kafka, autorização, agendamento de limpeza e logs PostgreSQL permanecem pendentes.

**Avanço M03.01 — Bloco 05:** produtor Spring Kafka, claim/lease/fencing, ACK,
polling/retenção e testes reais implementados, aguardando CI; protocolo no
[ADR-020](ADR-020-outbox-publicacao-recuperavel.md). Inbox, consumo produtivo,
DLT/quarentena e provisionamento continuam pendentes. Esta atualização não
atribui aprovação remota ao código novo.

### Aprovação integrada M03.01

16ea815/run49007205144, primeira tentativa, aprovados pelo mentor: 349 testes (215 unitários/MVC e134 integração, 15KafkaOutboxIT), sem falhas/erros/ignorados; Maven/Docker/Trivy/JaCoCo/Quality Gate aprovados. M03.01 CONCLUÍDA; M03.02 é a próxima implementação. Falhas anteriores preservadas: af8c32b falhou em tipo do teste (corrigido em74edecd); 74edecd passou testes/Docker e falhou no Trivy (corrigido em16ea815). Overrides LZ4/Snappy são temporários até gerenciamento upstream corrigido efetivamente adotado e validado. ACK incerto continua permitindo duplicatas; sem exactly-once. Segurança produtiva e logs PostgreSQL pendentes.

**Avanço Bloco06:** identidade independente, Inbox/conta transacionais e consumer fail-closed implementados conforme ADR-021, aguardando validação integrada. Não entrega retry/DLT/quarentena, convite ou segurança produtiva.
