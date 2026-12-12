# ADR-018 — Outbox e idempotência de comandos locais

**Status:** Aceita no Bloco 03 autorizado, implementação incremental aguardando CI.
**Data:** 2026-12-11
**Marco:** M02.04

## Contexto e decisão — Outbox

Contrato Kafka foi versionado antes do registro de eventos. Evento tipado contém
somente snapshot de identidade e metadados; payload é JSON serializado pelo Jackson
Boot e persistido como JSONB, sem compartilhar classes com outros serviços.
RegistroOutbox usa MANDATORY, nunca REQUIRES_NEW; integra a transação existente.
V3 garante UUID/eventId, UNIQUE pessoa/versão, consistência payload/metadados e
imutabilidade do payload via mapeamento e trigger; FK preserva referências.
Índice parcial atende pendências sem repetir índices de PK/UNIQUE. Somente estado
PENDENTE nesta etapa; campos/estados de publicação serão migrations aditivas M03.01.
Não há polling, claim, lease, scheduler, ACK ou descarte automático de pendentes.

## Alternativas e consequências

Publicação direta ou transação separada poderia perder eventos. JSONB normaliza
representação textual, mas preserva conteúdo original imutável para futura repetição.
Custos: tabela/índice, armazenamento durável e posterior monitoramento/retensão.
Testes devem validar serialização real, schema, constraints e rollback no CI.
