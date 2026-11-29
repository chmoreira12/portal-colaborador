# ADR-003 — REST versionado, Gateway e comunicação HTTP

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M02–M07

## Contexto

Os clientes precisam de APIs estáveis; os serviços precisam de confirmação síncrona em operações críticas e de proteção contra indisponibilidade de dependências.

## Decisão

- API pública `/api/v1` pelo Spring Cloud Gateway, `/internal/v1` não roteada externamente. Gateway valida entrada e JWT inicialmente, mas serviços autorizam independentemente. Descoberta por DNS de Kubernetes Services, sem Eureka.
- DTOs JSON explícitos, UUID, paginação e ordenação limitadas, RFC 9457 Problem Details, Bean Validation, ETag/If-Match com versionamento otimista e Idempotency-Key nos comandos definidos no contrato. OpenAPI versionada por incremento.
- HTTP Service Clients (`@HttpExchange` + RestClient) para comunicação entre serviços; timeouts, Resilience4j Circuit Breaker, Bulkhead e Retry somente quando seguro. Sem fallback que conceda acesso ou confirme sucesso indevido.

## Alternativas consideradas

- Chamadas via Gateway para tráfego interno: salto e dependência desnecessários; usar comunicação direta autenticada.
- OpenFeign: alternativa consolidada; o cliente HTTP declarativo do Spring atende ao escopo sem framework adicional.
- API sem versão ou retorno direto de entidades: reduz trabalho inicial, mas acopla persistência e consumidores.

## Consequências e validação

- Contratos estáveis, comportamento de erros previsível, proteção de concorrência e repetição. O custo é manutenção dos schemas, clientes e testes de compatibilidade.
- Falha de validação de sessão não pode conceder acesso; retornar erro conforme contrato. Repetição de comando só quando idempotência for garantida.
- Mudanças incompatíveis exigem nova versão e plano de migração.

## Referências normativas

- [03-ARQUITETURA.md §§7,9–10](../03-ARQUITETURA.md)
- [05-CONTRATOS.md §§1–9,11](../05-CONTRATOS.md)
- [04-SEGURANCA.md §§5,9](../04-SEGURANCA.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
