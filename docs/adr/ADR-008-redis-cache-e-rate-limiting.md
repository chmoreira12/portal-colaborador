# ADR-008 — Redis para cache e proteção contra abuso

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M04, M06

## Contexto

Consultas de setores podem usar cache de baixa criticidade; autenticação exige rate limiting distribuído. Essas funções têm requisitos de consistência e disponibilidade diferentes.

## Decisão

- Spring Cache/Spring Data Redis com Cache Aside, detalhes de setor por ID, TTL inicial 60 s e invalidação após commit. Autorizar antes de acessar cache, fallback PostgreSQL para falhas de cache; integridade, situação ativa e segurança consultam fonte autoritativa.
- Spring Cloud Gateway Redis RateLimiter e limites atômicos por identificador/origem no identidade-service conforme segurança. Falha de limitador crítico ou perda de estado não confirmada exige fail closed.
- Isolar recursos do cache e limitadores em produção para que eviction do cache não remova proteção de segurança; preferir instâncias/grupos separados e noeviction nos limitadores. ACL/TLS e prefixos por ambiente/função.

## Alternativas consideradas

- Apenas cache local (Caffeine): rápido, mas invalidação entre réplicas e contadores distribuídos precisariam de outro mecanismo.
- Cache de sessões/permissões: rejeitado pelo requisito de revogação efetiva e pela fonte autoritativa já definida.
- Redis único sem isolamento de memória: eviction pode afetar contadores críticos.

## Consequências e validação

- Menor leitura repetida no banco e proteção compartilhada entre réplicas; exige monitorar hit ratio, memória, falhas, consistência eventual e carga de fallback.
- Rate limiting pode afetar disponibilidade em falhas: não liberar autenticação indevidamente. Medir comportamento sob failover, corrida de invalidação e perda de contadores.
- Não armazenar dados pessoais no cache inicial.

## Referências normativas

- [03-ARQUITETURA.md §15](../03-ARQUITETURA.md)
- [04-SEGURANCA.md §12](../04-SEGURANCA.md)
- [06-TESTES.md §8](../06-TESTES.md)
- [09-OPERACAO.md §§6,12](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
