# ADR-005 — JWT, sessões revogáveis e OAuth2 interno

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M03–M04, M07

## Contexto

RF-016 a RF-019 exigem que revogações tenham efeito mesmo antes da expiração do JWT. Serviços internos também precisam de identidade e autorização próprias.

## Decisão

- Spring Security com JWT RS256 e JWKS/kid, Access Token de 5 minutos, Refresh Token opaco rotativo de 7 dias e limite absoluto de sessão de 30 dias. Refresh armazenado por hash SHA-256, detecção de reutilização e revogação transacional; conta e sessão no PostgreSQL primário.
- Validar JWT localmente e confirmar sessão/conta em toda requisição protegida de usuário; identidade consulta localmente, colaborador consulta identidade via HTTP autenticado. Fail Closed, sem cache positivo. RBAC e titularidade via contexto autenticado, `@PreAuthorize` quando aplicável.
- Authorization Server do Spring Security no identidade-service para OAuth2 Client Credentials, clientes/scopes/audiência próprios, tokens de serviço distintos dos de usuário. Login de usuário é REST próprio, não password grant. TLS em produção.

## Alternativas consideradas

- JWT completamente stateless com revogação apenas por expiração: incompatível com bloqueio efetivo imediato exigido.
- Sessões/caches de segurança em Redis: possível em outro desenho, mas não adotado como fonte de verdade nem cache positivo.
- IdP externo (por exemplo Keycloak/Cognito): reduz responsabilidades próprias, mas o objetivo educacional e a arquitetura aprovada incluem implementar o ciclo de identidade no Spring.

## Consequências e validação

- Controle central de revogação, isolamento de tokens e autorização consistente. Custo de uma consulta autoritativa por requisição e dependência de disponibilidade da identidade.
- Não há cancelamento retroativo garantido de operações já autorizadas; verificar novamente condições críticas no ponto de efetivação. Testar corridas, rotação, revogação, indisponibilidade, escopos e distinção de tokens.
- Rotação de chaves/segredos, operação e monitoramento são responsabilidades explícitas.

## Referências normativas

- [04-SEGURANCA.md §§2–5,9,13](../04-SEGURANCA.md)
- [05-CONTRATOS.md §§6,9](../05-CONTRATOS.md)
- [06-TESTES.md §7](../06-TESTES.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
