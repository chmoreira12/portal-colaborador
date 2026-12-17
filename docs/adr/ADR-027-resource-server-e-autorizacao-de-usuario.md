# ADR-027 — Resource Server, sessões e autorização de usuário

**Status:** Aceito e implementado na M04.03; aprovação integrada no PR#1 e88d076/run49880884056; merge pendente.
**Data:** 2026-12-15

## Contexto

M04.02 aprovada em57538b2/workflow49672820889,604 testes e gates. A infraestrutura RSA emite perfis distintos de usuário e aplicação. A assinatura de usuário não comprova que sua sessão continua válida, conforme segurança§3–5 e ADR-025/026.

## Decisão implementada no12A

Utilizar JwtDecoder/NimbusJwtDecoder/OAuth2TokenValidator e JwtAuthenticationConverter oficiais7.1.3, Nimbus10.9.1 e BOM Boot4.1.3. Identidade verifica com publicSource de ChavesAssinatura; cadastro obtém somente JWKS no destino externo fixo /oauth2/jwks da identidade autorizada. Não há chave privada no cadastro, descoberta por issuer/claims ou biblioteca JWT paralela. RestOperations/RestTemplate é o adaptador exigido pelo builder Nimbus7.1.3 para JWKS, com transporte JDK e redirects NEVER; a integração de aplicação segue @HttpExchange/RestClient. Sem starter/autoconfiguração HTTP de Resource Server.

Perfil preserva sub/sid/jti UUID canônicos, roles em lista com exatamente GERENTE ou COLABORADOR, issuer explícito, audiência exclusiva de usuário, iat/exp obrigatórios e nbf opcional; RS256/kid/at+jwt, coerência temporal, duração máxima alinhada ao emissor (default5min) e clock skew30s. Claims de serviço (token_use/client_id/client_rev/scope/scp) são incompatíveis. Converter roles produz ROLE_GERENTE/ROLE_COLABORADOR, sem promover scopes. Na implementação inicial12A, o perfil era local em cada serviço; decisão superada em12C.1 conforme seção final. Testes equivalentes verificam o contrato do emissor existente.

Beans decoderUsuario/decoderServico e authoritiesUsuario são nomeados; a cadeia interna injeta decoderServico por Qualifier e fixa seu conversor padrão de scopes explicitamente. Isso evita seleção automática do conversor de usuário pelo configurer. Nenhuma cadeia geral ou rota de negócio é criada no12A; CSRF, Basic, marcador servidor-servidor e controles de origem do ADR-026 são preservados.

## JWKS, rotação e incidentes

URI configurada externamente, mesma origem autorizada da integração de identidade e caminho fixo, TLS/hostname/CA padrão em produção. HTTP somente loopback, dev/test e permissão explícita já existente. Conexão/leitura possuem os limites externos da integração; redirects são rejeitados. Não há chamada JWKS na inicialização. Cache de chaves públicas do Nimbus é permitido; não armazena validade de sessão ou permissões. Novo kid provoca atualização e chaves anteriores permanecem aceitas enquanto autorizadas na janela de rotação.

Em comprometimento: parar assinatura com a chave afetada, retirar sua publicação, configurar portal.jwt-usuario.kids-bloqueados em todos os validadores e reiniciar/substituir todas as réplicas, confirmando aplicação da configuração. A negação de kid ocorre independentemente do TTL do cache; não aguardar apenas a expiração das chaves. Invalidar sessões pertinentes pelo núcleo existente, conforme procedimento operacional autorizado. Não há endpoint de administração de chaves nem recarga distribuída automática. Operação produtiva depende de secrets/IAM/deployment ainda pendentes.

Token inválido gera BadJwtException sanitizada. Falha de obtenção do material público necessário é indisponibilidade distinta, sem autorizar. Chave em cache previamente autorizada pode verificar assinatura durante falha JWKS; isso jamais substitui consulta autoritativa da sessão.

## Consequências e próximos blocos

O12B implementa a composição autoritativa em cada autenticação; sua conexão obrigatória a cada requisição protegida e o mapeamento401/503 serão realizados no12C. Identidade consulta primário local e cadastro usa ValidadorSessaoInterna. Não se cria cache positivo. RBAC, titularidade e method security seguirão requisitos existentes em incrementos posteriores, sem decisões antecipadas neste ADR. Nenhum principal derivará de headers arbitrários.

Rejeitados: aceitar JWT de serviço como usuário, scopes como roles, chaves privadas no cadastro, trust-all, redirects, descoberta por claims, cache positivo de sessão e liberação de endpoints apenas por assinatura. Validação completa dos dois serviços e harness ocorrerá no encerramento da M04.03;12A executa testes focados reais de criptografia, JWKS e preservação HTTP.

Referência: [Spring Security7.1 Resource Server JWT](https://docs.spring.io/spring-security/reference/7.1/servlet/oauth2/resource-server/jwt.html); APIs conferidas nos jars7.1.3 efetivos.

## Composição implementada no12B — identidade

JwtAuthenticationProvider7.1.3 verifica o JWT antes de chamar JwtAuthenticationConverter. O conversor consulta a sessão antes de construir JwtAuthenticationToken; só então mapeia roles verificadas. AutenticacaoJwtUsuario encapsula ProviderManager sem parent/fallback e não publica outro AuthenticationManager/AuthenticationProvider global, preservando o manager humano. O bean authoritiesUsuario exige a mesma consulta. Nenhuma cadeia de usuário é habilitada neste incremento.

ConsultaSessaoUsuario compartilha FluxoSessoes e comparação do papel entre o endpoint interno e o adaptador local. O núcleo existente relê sessão, conta, credencial, restrições e quarentena no PostgreSQL primário. Cada chamada consulta novamente, sem cache positivo, criação, renovação ou escrita em SecurityContext. Uma transação local já aberta é rejeitada antes da criptografia, impedindo chamadas JWKS/HTTP sob transação. Isso não cancela retroativamente requisições já autorizadas.

SessaoUsuarioInvalidaException deriva de InvalidBearerTokenException; VerificacaoUsuarioIndisponivelException deriva de AuthenticationServiceException e preserva somente motivo enumerado, sem causas sensíveis. JWT inválido, sessão inválida, material criptográfico indisponível e persistência indisponível permanecem distintos. No12C, o failure handler/entry point deverá mapear explicitamente indisponibilidade para503 (inclusive a opção oficial de não relançar AuthenticationServiceException no AuthenticationEntryPointFailureHandler), inválidos para401 e autorização insuficiente para403. Nenhum mapeamento HTTP de usuário é declarado entregue no12B.

## Composição remota e falhas —12B

No cadastro, o mesmo provider/conversor chama VerificacaoSessaoUsuario, que constrói ValidacaoSessao.Entrada exclusivamente com sub/sid/jti/roles já validados. Reutiliza ValidadorSessaoInterna e ClienteIdentidade, OAuth2 Client Credentials e token de serviço; não envia JWT de usuário ao endpoint interno. Mantém orçamento, timeouts, circuito, bulkhead e retries existentes, sem transação local aberta. Reutilização da credencial de aplicação não equivale a cache de validade de sessão: toda autenticação consulta novamente.

IdentidadeIndisponivelException preserva motivo enumerado sem causa ou mensagem remota. A composição converte falhas de comunicação, autenticação da aplicação, contrato, timeout, circuito aberto, saturação e obtenção de token em indisponibilidade de autenticação; resposta negativa de sessão permanece inválida. A implementação oficial7.1.3 encapsula HTTP401 de token em invalid_token_response; a classificação examina tipos/status e códigos estáveis na cadeia, nunca body/descrições. Exceções públicas finais são sanitizadas e sem causas. Não altera classificação de retry ou cria mecanismos paralelos.

Os testes combinam RSA real, JWKS e OAuth2/HTTP via WireMock, resiliência real e PostgreSQL/Testcontainers local. Nenhum endpoint ou SecurityContext persistente foi adicionado. Converter raw de roles continua helper interno de perfil, sem bean alternativo: o bean authoritiesUsuario também requer consulta. Usar a fachada por referência de método no futuro manager da cadeia; não substituir por um JwtAuthenticationProvider configurado apenas com decoder.

## Cadeias HTTP implementadas no12C

Manter as cadeias OAuth2(1) e interna(2) da identidade. Em ambos os serviços, bloquear GET/.well-known/**(3) antes de alcançar o filtro de metadados nativo do Resource Server7.1.3, preservar somente os três GETs health/probes existentes(4), e fechar todas as demais requisições com a cadeia de usuário(5). Os matchers de método/path e AnyRequestMatcher final são explícitos. A cadeia geral usa AuthenticationManagerResolver que retorna somente AutenticacaoJwtUsuario::authenticate; não configura outro JwtAuthenticationProvider ou decoder pela DSL. Nenhuma rota de negócio é permitida: permissoesUsuario é o AuthorizationManager nativo denyAll, a evoluir no12D/12E. Uma identidade autenticada sem permissão recebe403.

STATELESS, NullSecurityContextRepository e NullRequestCache impedem reutilização de autenticação HTTP. Login interativo, Basic de usuário e logout automático são explicitamente desabilitados nas novas cadeias. O contexto é criado/limpo pelo filtro Bearer e infraestrutura oficial, nunca por filtro de autenticação próprio. Processos não web não instanciam estas configurações condicionais. Os healthchecks preservados não constituem exposição de diagnósticos administrativos.

DefaultBearerTokenResolver aceita somente Authorization, sem formulário/URL/cookie; o ponto de extensão rejeita múltiplos headers Authorization. Uma guarda de presença/sintaxe usa o mesmo conversor nativo antes do CsrfFilter, como na cadeia interna anterior: não autentica nem consulta sessão. Evita401 virar403 de CSRF ou criar sessão HTTP diante de credencial ausente. O filtro oficial faz criptografia e consulta autoritativa. CSRF permanece padrão; o configurer de Resource Server aplica somente sua exceção nativa para Bearer. Não há ignoringRequestMatchers/disable manual de CSRF, nem controles servidor-servidor de Origin transferidos às futuras APIs de navegador.

AuthenticationEntryPointFailureHandler é configurado para não relançar AuthenticationServiceException: o entry point retorna503 sanitizado, enquanto JWT/sessão inválidos recebem401 genérico com WWW-Authenticate Bearer. AccessDeniedHandler retorna403. Problem Details/no-store/trace válidos reutilizam a representação existente; OAuth2 mantém seus próprios erros. Nenhuma indisponibilidade vira autorização positiva ou credencial inválida de usuário.

Alternativas rejeitadas: authenticated() para negócios sem regras, matcher restrito que deixasse rotas sem cadeia, filtros artesanais de JWT/sessão, manager global com fallback, CSRF desativado e metadados/logout implicitamente liberados pelo framework. A validação integrada completa permanece para o encerramento da M04.03;12C executa testes HTTP focados com infraestrutura real.


## Revisão 12C.1 — biblioteca técnica compartilhada

Decisão revisada em 16/12/2026 (12C.1): a biblioteca Maven `portal-security-common` reúne perfil JWT, composição do provider, cadeias HTTP de usuário e representação técnica de erros. Não é aplicação, não contém segredos, bancos, regras de negócio, consulta de sessão, emissão de token nem acesso HTTP a identidade. A configuração local injeta explicitamente a política de erros e os adaptadores autoritativos existentes; `permissoesUsuario` permanece deny-all. A biblioteca é JAR comum instalado antes dos builds dos serviços; imagens continuam separadas, com contexto Docker na raiz e allowlist de arquivos. Cobertura JaCoCo da biblioteca usa dados de execução das duas suítes; módulo incluído no Sonar sem exclusões. A decisão de duplicar os mecanismos técnicos em 12A–12C fica superada; não se compartilham entidades/domínio/estado. Risco: acoplamento de versão do JAR, mitigado por versão explícita e testes/CI de ambos os consumidores. Sem mudança de contrato ou gates. Validação remota pendente.

Motivação: workflow49810145824 tentativa2/job153475584986 aprovou656 testes, imagens e Trivy; Sonar Quality Gate reprovado. A evidência do usuário mostra17,0% de duplicação em código novo (228 linhas,11 blocos); análise textual confirmou mecanismos repetidos. Rejeitada exclusão CPD, alteração do gate ou diferenças artificiais no código.


## 12D — fronteira administrativa e política candidata

12D implementa `@EnableMethodSecurity` e `@PreAuthorize` na fronteira `AdministracaoCadastral`, única entrada usada pelos três controllers administrativos preparados. A fachada exige GERENTE autenticado; os comandos de cadastro conferem ator do contexto idempotente com a identidade do SecurityContext. Serviços transacionais internos, bootstrap e Outbox continuam sem dependência de usuário HTTP. A política candidata `PoliticaAdministrativa` usa matchers de método/path e autorização nativa por role, limitando-se aos onze handlers existentes (cinco de setor, três de colaborador e três de gerente). Não liberar mutações de pessoa, consulta própria ou saga. Em conformidade com M05.01/M05.02, controllers permanecem fora do scan produtivo e a política produtiva continua deny-all. A política candidata e os handlers são exercitados por importação explícita/TestBean exclusivamente em testes, com autenticação real e PostgreSQL; a ativação será controlada na M05. Não há flag produtiva de bypass. AccessDeniedException na fronteira MVC mapeia403 sanitizado. Sem alteração de contrato, dependências, migrations ou gates.

Aprovação anterior: 413699b5e02226d9f2131a94f86b7c3686ee3197/run49821197051/job153503737611:656 testes (265+155 cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; biblioteca comum compilada, JaCoCo consolidou nove classes, Docker dos dois serviços, Trivy e Sonar Quality Gate PASSED. Evidência conferida diretamente pelo mentor nos logs. Percentual exato de duplicação após refatoração não consultado.


## 12E — titularidade e consulta própria

12E prepara GET /api/v1/pessoas/me exclusivamente para os papéis GERENTE e COLABORADOR. ConsultaPropria.consultar() não recebe identificador e exige JWT Authentication no SecurityContext via Method Security; usa sub canônico validado pelo provider e authority de papel, com busca existente por UUID e papel. Ausência ou divergência de papel local404; cadastro local inativo403 mesmo se resposta remota positiva. A consulta não muda estado nem guarda cache; Bearer inválido/sessão negativa401, indisponibilidade503 pela cadeia existente. MeusDadosResponse contém somente os campos funcionais de PessoaResponse, sem entidade/credenciais. Controller rejeita parâmetros, ignora headers de ator/papel, retorna no-store e ETag forte. Allowlist candidata inclui somente GET exato, mantém denyAll para operações futuras. Controller e política candidata continuam ativados apenas nos testes, sem publicação produtiva até M05.02. OpenAPI normativo e geração independente agora verificam doze operações, sem parâmetros na consulta própria. Sem mudanças de dependências, banco, CI ou gates.

Aprovação anterior: 0535c9b5aecf5dd59f2292dfa894035b085fd96c/run49871522096/job153682718783:661 testes (266 unitários+159 integrações cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; quatro casos AdministracaoCadastralIT aprovados; biblioteca comum, JaCoCo consolidado, ambos Docker, Trivy e Sonar Quality Gate PASSED. Logs conferidos pelo mentor.


## 12F — consolidação distribuída

fa8ffe8104113614d11e0fd33778855ca97941f6/run49875682756/job153697535801:664 testes (266 unitários+162 integrações cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; biblioteca comum, JaCoCo consolidado, Docker dos dois serviços, Trivy e Sonar Quality Gate PASSED. Logs conferidos diretamente pelo mentor.

12F amplia a jornada distribuída de bootstrap existente, preservando as duas execuções do harness e todas as assertions anteriores. AtivacaoFixture entrega access JWT emitido pelo núcleo real após ativação, autenticação e registro do cliente OAuth2, por arquivo efêmero 0600 em diretório 0700 do harness, sem imprimir token. ComunicacaoInternaFixture inicializa o cadastro em modo servlet, loopback e porta aleatória, sem registrar handlers de negócio; usa o provider real com JWKS da identidade, Client Credentials e sessão PostgreSQL autoritativa. Confere principal e titularidade pelo proxy real ConsultaPropria sob contexto de segurança de teste explicitamente limpo. Requisições HTTP reais nos dois serviços comprovam401 para Bearer ausente/inválido,403 para JWT válido enquanto negócios estão fechados e401 para o mesmo JWT após revogação commitada. Cadastro retorna503 quando cliente de serviço está bloqueado; verificações diretas existentes de indisponibilidade, reinício e recuperação permanecem. O harness confere marcador de sucesso, permissões do arquivo e ausência do JWT nos logs, e remove diretório temporário no finally. Sem novos endpoints, dependências, migrations, mudanças de gates ou aumento de processos concorrentes. A jornada HTTP completa de APIs publicadas permanece para M04.05/M04.06/M05. A compilação e execução deste incremento ainda dependem do CI; não houve compilação local.

Status do ADR permanece em implementação até nova evidência integral; não confundir preparação de segurança com entrega das APIs de negócio.


## Aprovação integrada 12F

e88d07677b9661527a2cf476b9b9b7aadcdaeda4, run49880884056/job153715848594 SUCCESS: 664 testes (266+162 cadastro,84+150 identidade,2 harness), zero falhas/erros/ignorados; biblioteca comum, JaCoCo, Docker Build, Trivy e Sonar PASSED; Sonar PR#1:89,6% cobertura e 0% duplicação em código novo. Nenhuma rota de negócio liberada; integração à main ainda pendente.
