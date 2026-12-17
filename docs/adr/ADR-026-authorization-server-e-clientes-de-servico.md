# ADR-026 — Authorization Server e clientes de serviço

**Status:** Aceita e validada no CI da M04.02 em57538b2/workflow49672820889/job153001200972, conforme mentor;604 testes e gates aprovados.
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

## Decisão do Bloco11B.1

AuthorizationServerSettings é somente metadado: issuer reutiliza portal.autenticacao.emissor validado/HTTPS, nunca inferido do request. Paths /oauth2/token e /oauth2/jwks preparados, sem registro HTTP. Os demais paths padrão do objeto oficial não são rotas; nenhum configurer/chain/consentimento/OIDC é habilitado. Sem dependências ou migrations novas.

AutenticacaoClientes possui ProviderManager/ClientSecretAuthenticationProvider nativos privados, separados do manager de usuários. Injeta ClientesServico concreto para preservar filtro persistente de habilitação. Aceita somente client_secret_basic e client_credentials, sem parâmetros extras; segredo sem normalização, máximo72bytesUTF8 antes de BCrypt, cópia apagada. PasswordEncoder de verificação delega matches ao existente, com upgradeEncoding=false e encode indisponível: impedir rehash oportunista que atualizaria credencial sem o protocolo de concorrência de rotação. Scopes são validados pelo OAuth2ClientCredentialsAuthenticationValidator; ausentes usam o conjunto registrado, nunca scopes adicionais.

O provider nativo exige OAuth2AuthorizationService estruturalmente para seu verificador PKCE. Uma instância oficial InMemory vazia fica privada e **inalcançável** nesse caminho: parâmetros adicionais sempre vazios e authorization_code rejeitado antes do provider. Não é bean, armazenamento de autorizações/tokens ou fonte de verdade; nunca é usada para autenticar o cliente, cuja autoridade é PostgreSQL. Não foi criada implementação simulada do Authorization Server ou emissão. O protocolo HTTP definitivo deve escolher os componentes de autorização adequados antes de emissão e não usar essa instância como persistência.

Falhas OAuth2 retornam somente códigos conhecidos/descrição fixa, sem causa SQL ou dados de credenciais; erros desconhecidos/persistência viram server_error e não autorizam. IdentidadeCliente contém apenas UUID/clientId/scopes e não é prova durável para emissão: cliente pode ser bloqueado/rotacionado durante BCrypt.11B.2 deve revalidar estado/credencial na fronteira adequada, completar audiência/claims/assinatura e configurar exclusivamente os endpoints permitidos. Não há gerador de tokens, grant provider emissor, serviço de autorizações publicado, sessão de usuário ou HTTP ativado. Não confundir validação de grant/scopes com execução do grant.

Validação local:71 unitários+36 integrações focadas, PostgreSQL real, sem falhas/erros/ignorados. Credenciais, bloqueioV14, expiração, scopes, banco indisponível e retorno após recuperação; ausência efetiva de filtros/endpoints/tokens e regressão de usuários. M04.02 e este ADR continuam em implementação, CI novo pendente;11B.2 não iniciado.

## Referências

- [Modelo/componentes oficiais7.1](https://docs.spring.io/spring-security/reference/7.1/servlet/oauth2/authorization-server/core-model-components.html).
- POM e schema do artefato7.1.3 efetivamente resolvido; APIs conferidas por javap, sem exemplos de versões anteriores.
- [Segurança](../04-SEGURANCA.md), [contratos](../05-CONTRATOS.md), [ADR-025](ADR-025-autenticacao-jwt-sessoes-e-refresh.md).

## Plano autorizado de conclusão M04.02 — 15/12/2026

Revisão do cliente por sequência global/trigger aditivo, não restaurável por reabilitação ou recriação, será vinculada ao JWT de serviço. Autenticação BCrypt fora de locks; emissão nativa Client Credentials revalida snapshot sob lock da linha, assina localmente e retorna somente após commit. A assinatura não substitui a revisão online no primário. OAuth2AuthorizationService sem armazenamento de Bearer é apropriado ao perfil JWT/CC sem introspecção/revogação por token; essas operações não serão expostas. Bloqueio/rotação/mudança de scopes invalidam a revisão inteira, sem cache positivo.

JwtGenerator/Customizer usarão encoder existente, RS256/kid ativo, audiencia interna distinta, token_use=service, client_id/revisão e scopes; nenhum sid/roles. JWKSource de publicação somente público. SecurityFilterChains terão matchers de método/caminho exatos para token, JWKS e validação interna; nenhum fluxo interativo nem segurança geral de APIs de negócio. Exceções de CSRF apenas nos POSTs exclusivamente Basic/Bearer, sem autenticação por cookies ou HttpSession.

Cliente cadastral usará gerenciador OAuth2 oficial e cache local apenas de token de aplicação, não autorização de usuário. Destinos fixos externos, TLS produtivo, transporte sem redirects/retry implícito, single-flight limitado, consulta tipada @HttpExchange/RestClient. Resiliência direta sem Spring Cloud: orçamento total, circuit breaker, bulkhead e no máximo uma retentativa extra somente na consulta de leitura transitória; nunca em401/403, contrato inválido, refresh ou comandos. Parâmetros e decisões finais acompanharão testes antes de liberação.

### Consulta interna autoritativa (11C)

A única rota interna habilitada é `POST /internal/v1/sessoes/validacao`, em cadeia Resource Server própria, sem sessão HTTP. Exige simultaneamente JWT `at+jwt` de serviço, audiência interna, revisão atual no PostgreSQL, subject do cliente autorizado e scope `sessoes:validar`. O decoder não aceita JWT de usuário. Indisponibilidade da revisão ou da consulta de sessão retorna 503 sanitizado; credencial inválida, 401; permissão insuficiente, 403. O mecanismo nativo de failure handler é configurado para encaminhar AuthenticationServiceException ao entry point, preservando a distinção 503 sem expor causas SQL.

O DTO exige pessoaId, sid, papel e jti; campos adicionais são rejeitados apenas neste contrato, preservando a tolerância evolutiva do consumidor Kafka. O jti tem validação estrutural: não se cria um registro de cada Access Token. A futura camada M04.03 deverá verificar criptograficamente o JWT de usuário antes de fornecer suas claims; a consulta compara papel e associação pessoa/sessão no primário e não utiliza cache positivo. Resposta mínima booleana e Cache-Control no-store.

### Cliente cadastral (11D)

OAuth2 Client 7.1.3 gerenciado pelo BOM, sem starter de segurança HTTP. `AuthorizedClientServiceOAuth2AuthorizedClientManager`, provider Client Credentials e `RestClientClientCredentialsTokenResponseClient` executam o protocolo oficial. Armazenamento em memória contém somente o token de aplicação; registro e principal de cache são exclusivos do cliente configurado. Lock com espera limitada evita obtenções simultâneas; margem de 30s antecipa renovação. Rejeição 401/403 remove o token local, sem repetir automaticamente a operação.

`@PostExchange` e RestClient utilizam transporte JDK com timeout e redirects NEVER; não se adiciona outro framework HTTP. URLs são externas, fixas, mesma origem e caminhos exatos. TLS obrigatório; HTTP somente loopback com consentimento explícito em dev/test, jamais staging/prod. Configuração ausente falha na inicialização normal; o profile bootstrap não instancia o cliente HTTP. Resposta exige HTTP200, JSON estrito e booleano explícito. Falha de protocolo, aquisição de credencial ou transporte não equivale a sessão inválida. A camada de resiliência e orçamento total será adicionada no incremento seguinte, sem reutilizar respostas positivas.

Referências verificadas: [Spring Security 7.1.3, Authorized Client Features](https://docs.spring.io/spring-security/reference/7.1/servlet/oauth2/client/authorized-clients.html). WireMock standalone 3.13.2, Apache-2.0, somente teste, evita conflitos de versões de Jetty/Jackson com Boot4; coordenada e licença conferidas no POM oficial do Maven Central e documentação WireMock.

### Resiliência e orçamento da consulta (11E)

Resilience4j 2.4.0 (Apache-2.0, módulos diretos circuitbreaker/bulkhead/retry/micrometer; sem starter Boot3, AOP adicional ou Spring Cloud). Versão e licença verificadas no release oficial e POM Maven Central; compilação real JDK21. Defaults externos: janela de10 tentativas, mínimo5, 50% de falhas, aberto30s, half-open2; bulkhead8 com espera50ms; até2 tentativas totais, intervalo100ms. Apenas falha de transporte da consulta ou HTTP5xx são retentáveis. Erro de token, 401/403, redirects e incompatibilidade de resposta não são repetidos. Resposta booleana falsa é sucesso técnico e não abre circuito.

A operação continua síncrona para o chamador, com orçamento total3s (máximo configurável10s), incluindo espera, aquisição OAuth2, rede e retry. Um executor fixo, com no máximo8 workers e fila limitada à capacidade do bulkhead, permite interromper a espera e cancelar a tarefa no prazo total; os próprios transportes mantêm timeouts finitos. Não há executor ilimitado nem transação de banco na chamada (`Propagation.NEVER`). Interrupções são preservadas; encerramento cancela tarefas próprias e espera no máximo3s. ContextSnapshot oficial propaga/restaura contexto real de observabilidade no worker; builders RestClient do Boot preservam instrumentação/trace. Não se fabrica contexto ou encaminha headers de usuário.

As métricas nativas usam nomes constantes de integração, estados e resultados, sem IDs. Circuito aberto, saturação, timeout e falha de credencial resultam em indisponibilidade, nunca resposta positiva anterior. Consulta POST é somente leitura, sem mutação de negócio, justificando o retry limitado; essa política não se estende a refresh de usuário, comandos ou futuras sagas.

### Consolidação e validação local final

Validação local final: **600 testes**, zero falhas, erros ou ignorados: cadastro 245 unitários + 145 integrações; identidade 73 unitários + 135 integrações; harness2. Não somados testes focados/repetidos. JaCoCo cadastro 95.79% linhas/78.33% branches; identidade 96.07%/72.46%. RAM disponível mínima 1678MiB; swap livre mínima 7202MiB; nenhuma interrupção por recursos. Confirmação remota do novo estado ainda pendente.

Limites: não há segurança HTTP geral de negócio, Gateway, endpoints públicos de usuário ou infraestrutura produtiva validada. A publicação exige os gates remotos e os controles externos descritos no runbook. Fixtures não integram imagens produtivas. Não se promete exactly-once entre serviços ou autorização baseada apenas em assinatura.

### Correção residual de CSRF — 15/12/2026

O run49544899620/job152543465292 aprovou600 testes, Docker Build e Trivy emefce412, mas reprovou o Quality Gate. A API pública do Sonar confirmou duas issues java:S4502 nas chamadas explícitas ignoringRequestMatchers. Não foram suprimidas, excluídas ou marcadas como falso positivo.

Remover somente as chamadas redundantes: OAuth2AuthorizationServerConfigurer.init e OAuth2ResourceServerConfigurer.registerDefaultCsrfOverride já registram as exceções nativas em7.1.3, confirmadas no fonte oficial e bytecode local. CsrfFilter permanece habilitado; matchers externos das cadeias continuam exatos e ordenados. A exceção nativa do Resource Server exige conversão Bearer, não apenas o caminho. Não se altera o matcher de proteção para um predicado permissivo.

Basic não é imune a CSRF por ser stateless. O transporte comum rejeita evidências de navegador nos POSTs (Origin, inclusive null, Referer e Sec-Fetch-*). O token endpoint exige um marcador não simples único X-Portal-Service-Request:1; sem CORS, um browser não consegue adicioná-lo cross-origin. O marcador é público e nunca representa identidade/autorização. A escolha é explícita por cadeia, não inferida do servlet path ou de Host/Forwarded. GET JWKS é leitura pública. Rejeitar evidência de navegador não substitui o marcador, pois navegadores legados podem omitir headers de origem; ambos complementam Basic e TLS.

Resource Server usa BearerTokenAuthenticationConverter e DefaultBearerTokenResolver oficiais; query/form ficam explicitamente false. Cookies são ignorados como credencial e não há contexto/sessão HTTP persistentes. Guarda de presença/sintaxe, anterior ao CsrfFilter, chama o entry point existente para401 e evita que a rejeição padrão de CSRF masque autenticação ausente com403 ou crie sessão. Autenticação criptográfica continua no provider nativo, uma única vez. Nenhuma nova exceção CSRF foi criada na aplicação.

Alternativas rejeitadas: somente apagar as linhas sem analisar Basic, confiar apenas em STATELESS/rede futura, csrf.disable, falso matcher, CORS permissivo, wrappers para esconder a análise ou cookies como credencial de serviço. Impacto: consumidores autorizados de /oauth2/token devem enviar o marcador; o cliente oficial e os testes foram adaptados. OPTIONS200 sem headers de permissão não libera CORS. Não há mudança em JWT, revisões, sessões de usuário, processos não HTTP ou política futura de cookies públicos. Ver segurança e contratos para as respostas de admissão.

### Aprovação integrada — 15/12/2026

Mentor confirmou workflow49672820889/job153001200972 SUCCESS em57538b2:604 testes sem falhas/erros/ignorados, Docker Build dos serviços, Trivy e Sonar PASSED. Histórico deS4502 e correção preservado. M04.02 CONCLUÍDA; limites produtivos e futura segurança de usuário permanecem conforme operação/roadmap.
