# ADR-026 — Authorization Server e clientes de serviço

**Status:** Em implementação na M04.02; Bloco11A entrega somente fundação persistente, validada localmente (69 unitários+52 integrações); CI pendente. Emissão, autenticação de aplicações e comunicação HTTP ainda pendentes.
**Data:** 2026-12-14

## Contexto

M04.01 aprovada em e8feff8/run49433447509. Usuários possuem autenticação e sessões próprias; aplicações precisam de identidades OAuth2 independentes, sem contas/sessões de usuário. Segurança §9 e contratos §9 definem Client Credentials, credenciais exclusivas, scopes mínimos e tokens internos de cinco minutos.

## Decisão do Bloco11A

Adotar `spring-security-oauth2-authorization-server`7.1.3, oficial e gerenciado pelo BOM Boot4.1.3, Apache-2.0. Sem starter de segurança/Authorization Server, sem importação de configuração HTTP e sem atualização geral. Web/Resource Server chegam transitivamente como bibliotecas; sua presença não configura filtros. Teste no contexto normal deve comprovar ausência de SecurityFilterChain, login, token, JWKS e descoberta. A API Commons Logging1.3.6 já existente precisa de dependência direta gerenciada: o POM oficial exclui essa API na dependência spring-core mais próxima. Não é troca de logging ou versão.

V14 usa o schema oficial `oauth2-registered-client-schema.sql`, com TIMESTAMPTZ conforme instrução do próprio fornecedor e constraints PostgreSQL do perfil autorizado. Client ID único e UUID interno; nenhuma relação com contas/sessões. Reutilizar JdbcRegisteredClientRepository para gravação e seu JsonMapperRegisteredClientRowMapper oficial (Jackson3) para leitura. A pequena composição ClientesServico implementa RegisteredClientRepository: lê metadados e habilitação na mesma consulta, evita janela entre consultar estado e carregar cliente e não mantém cache. Somente esse componente é bean, impedindo seleção acidental de um repository cru que ignore bloqueio.

Extensão mínima: coluna habilitado, false por default; save não habilita e update de configuração/secret preserva bloqueio. Operação interna explícita muda esse estado, sem endpoint ou credenciais produtivas automáticas. Não é invalidação de tokens já emitidos; isso será consolidado nos próximos blocos.

Perfil: somente client_secret_basic sobre TLS futuro e grant client_credentials, sem redirects, password/refresh grant, consentimento ou cadastro público. Scopes não vazios, sem wildcard, limitados aos nomes contratuais sessoes:validar/reautenticacoes:consumir/identidade:sincronizar; cada provisionamento concede apenas o subconjunto necessário, sem alegar endpoints futuros implementados. Access TTL entre1s e5min, inicial5min, formato self-contained. Settings nativos preservados; campos padrão de refresh presentes no objeto oficial não habilitam o grant ou emissão de refresh. Rejeitar extensões de settings desconhecidas neste perfil.

Secrets são recebidos pelo registro exclusivamente já codificados com DelegatingPasswordEncoder/BCrypt (custo inicial12, faixa10–14 existente). Nenhum plaintext/noop no banco; constraints também impedem armazenamento inseguro e grants/métodos não autorizados. Reutilizar o encoder existente, sem aplicar política de senha humana a secrets de aplicação. RegisteredClient contém hash para uso interno do framework e não é DTO HTTP, evento ou objeto a registrar em logs.

## Provisionamento e limites

Operador autorizado externamente deve gerar secret aleatório forte, entregar o original somente à aplicação específica por gestão de segredos, codificar com encoder aprovado em contexto restrito e persistir registro inicialmente bloqueado. Conferir identidade/scopes/prazo e habilitar explicitamente sob controle operacional. Não transportar material em argumentos/logs nem reutilizar secret entre serviços. Nenhum utilitário produtivo de provisionamento ou cliente padrão é entregue neste bloco.

Colunas oficiais client_secret/client_secret_expires_at e atualização JDBC preparam futura rotação; não há multi-secret, revogação de tokens, emissão ou auditoria operacional completa implementada. Antes de publicação: consolidar procedimento/auditoria, autenticação Basic/TLS, isolamento de audiências, verificação de habilitação em operações críticas, gestão de segredos e invalidação efetiva por bloqueio/comprometimento. Não reutilizar a emissão de usuário como emissor de serviço. RSA/RS256/JWKS/JWT da M04.01 permanecem preservados; não expor endpoint JWKS duplicado.

## Alternativas e consequências

Rejeitados registro em memória, tabela própria duplicando modelo oficial, secret plaintext/noop, starter com endpoints automáticos, cliente produtivo padrão e configuração HTTP provisória. A extensão booleana exige composição do repository; novas versões do schema/mapper oficial devem ser conferidas. Dependência transitiva Web não significa segurança HTTP entregue. Testes PostgreSQL, upgradeV13→V14 e rotas ausentes são obrigatórios; validação integrada dos dois serviços/harness fica para encerramento da M04.02.

## Referências

- [Modelo/componentes oficiais7.1](https://docs.spring.io/spring-security/reference/7.1/servlet/oauth2/authorization-server/core-model-components.html).
- POM e schema do artefato7.1.3 efetivamente resolvido; APIs conferidas por javap, sem exemplos de versões anteriores.
- [Segurança](../04-SEGURANCA.md), [contratos](../05-CONTRATOS.md), [ADR-025](ADR-025-autenticacao-jwt-sessoes-e-refresh.md).
