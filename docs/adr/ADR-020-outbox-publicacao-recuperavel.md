# ADR-020 — Claim, lease e publicação recuperável do Outbox

**Status:** Aceita no Bloco 05; implementação aguardando CI.
**Data:** 2026-12-12
**Marco:** M03.01

## Decisão

V5 adiciona estados PENDENTE/EM_ENVIO/PUBLICADO, tentativas, próxima tentativa,
lease/token UUID, confirmação e código fixo de falha. Metadados e JSONB originais
continuam imutáveis. SELECT FOR UPDATE SKIP LOCKED adquire um evento por vez em
transação REQUIRES_NEW curta; envio nunca mantém transação PostgreSQL. Um polling
processa até 100 aquisições sequenciais, sem deixar 100 leases aguardando na fila.
Statement_timestamp do PostgreSQL governa elegibilidade, leases, backoff e retenção.

Token de aquisição e lease ainda vigente condicionam confirmação e falha. Worker
antigo não conclui aquisição posterior. Lease expirado é readquirido com novo UUID;
tentativas são contabilizadas no claim, inclusive crash. Não existe limite de
tentativas ou exclusão de pendências. Versão anterior não publicada bloqueia a
posterior; V5 continua restrita à versão inicial 1. READ_COMMITTED e locks curtos
permitem múltiplas réplicas. Retenção idempotente protege qualquer estado não publicado.

## Consequências e alternativas

Transação longa durante Kafka e lease de lote inteiro foram rejeitados. Claim
individual custa mais round trips, mas evita envelhecimento de itens em fila.
ACK seguido de falha PostgreSQL exige republicação do mesmo eventId/payload/versão.
Não há exactly-once PostgreSQL/Kafka. Fencing no banco não impede mensagem atrasada
no broker após timeout/lease; timeout não prova ausência de publicação. A evolução
para múltiplas versões requer testes adicionais de ordenação e proteção no consumidor.

Eventos legados inválidos permanecem duráveis em backoff, com alerta sanitizado;
não são corrigidos ou apagados automaticamente. Recuperação exige autorização e
procedimento auditado. Retenção remove apenas PUBLICADO confirmado fora da janela.
Contexto histórico não é fabricado: observação nativa gera contexto real no envio;
nenhum Bearer, cookie ou baggage arbitrário é persistido pelo Outbox.
