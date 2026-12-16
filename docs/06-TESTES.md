# Portal do Colaborador — Estratégia de testes e qualidade

**Versão-alvo:** 1.0  
**Status:** Estratégia definida; implementação e execução dos testes pendentes.  
**Referências normativas:** `02-REQUISITOS.md` (RF-001 a RF-021), `03-ARQUITETURA.md`, `04-SEGURANCA.md`, `05-CONTRATOS.md` e `AGENTS.md`.

## 1. Princípios

- Desenvolver testes junto ao incremento correspondente. Não adiar testes para o final do projeto.
- Adotar testes unitários numerosos e rápidos, testes de integração focados em fronteiras reais e um conjunto menor de testes de ponta a ponta para jornadas críticas. Escolher o nível de teste pelo risco e comportamento a validar.
- Priorizar comportamento observável, regras de negócio, autorização, transações, concorrência, contratos e recuperação de falhas. Não testar implementação interna de frameworks nem escrever testes apenas para elevar cobertura.
- Cada RF deve possuir cenários automatizados de aceite rastreáveis. Defeitos corrigidos devem receber teste de regressão no nível adequado.
- Manter testes independentes, determinísticos, repetíveis e executáveis localmente e no CI. Não depender da ordem de execução, de dados reais, de serviços pagos nem de credenciais produtivas.
- Não substituir infraestrutura real por mocks quando a propriedade em teste depende dessa infraestrutura. Não utilizar H2 como substituto do PostgreSQL.
- TDD (Red-Green-Refactor) é recomendado para regras de negócio e correções, sem impor a metodologia a toda configuração ou atividade exploratória. Testes são obrigatórios mesmo quando não escritos primeiro.

## 2. Ferramentas e compatibilidade

| Ferramenta | Aplicação |
|---|---|
| JUnit Jupiter | Testes Java, parametrização, assertions e ciclo de vida |
| Mockito | Doubles de dependências em testes unitários e slices |
| AssertJ | Assertions fluentes de resultados e estados |
| Spring Boot Test / Spring Test | Contexto, slices MVC/JPA e integração |
| Spring Security Test | Identidades de teste, autorização, CSRF e filtros |
| MockMvc | Contratos HTTP dos serviços MVC |
| WebTestClient | Gateway reativo e testes HTTP aplicáveis |
| Testcontainers | PostgreSQL, Kafka, Redis e Mailpit reais em ambiente descartável |
| WireMock | Simulação de dependências HTTP, falhas e respostas de contrato |
| JaCoCo | Cobertura Java por linhas e branches |
| Maven Surefire / Failsafe | Execução unitária/slices e integração, respectivamente |
| Vitest / Angular TestBed | Testes unitários e de componentes Angular |
| Playwright | Jornadas E2E em navegador real e chamadas HTTP integradas |
| Grafana k6 (OSS) | Carga, latência e capacidade em ambiente controlado |
| SonarQube Cloud | Análise estática e Quality Gate |
| Trivy | Vulnerabilidades, segredos e configuração de infraestrutura/imagens |

Adotar versões estáveis compatíveis com Java 21, Spring Boot 4.x e Spring Cloud. Utilizar BOM/gerenciamento do Spring Boot quando disponível, inclusive JUnit Jupiter, Mockito e Testcontainers; não fixar JUnit 5 por hábito quando a versão gerenciada pertence ao JUnit 6. Usar módulos de teste, imports e integrações correspondentes à versão escolhida. Validar `@MockitoBean` para substituição de beans em slices e contexto, evitando APIs legadas. Angular usa Vitest com o builder oficial estável da versão adotada. Fixar versões/lockfiles nos builds e imagens de teste; não depender de tags `latest`. Confirmar compatibilidade com JaCoCo e WireMock antes de adicionar. Novas ferramentas desta seção são complementares à stack aprovada e não alteram o escopo funcional.

## 3. Organização e execução

Cada aplicação backend mantém os próprios testes no projeto Maven, espelhando Package by Feature do código de produção.

```text
<servico>/
├── pom.xml
├── mvnw
├── src/main/java/...
└── src/test/
    ├── java/<pacote-base>/
    │   ├── setor/...
    │   ├── security/...
    │   └── support/...
    └── resources/
        ├── application-test.yml
        └── fixtures/...
frontend/
├── src/app/.../*.spec.ts
└── e2e/.../*.spec.ts
tests/
├── e2e/                 # jornadas HTTP que atravessam serviços sem navegador
└── performance/         # scripts k6 e instruções
```

Diretórios surgem quando utilizados; exemplo de pacote não exige criação vazia em todo serviço. Jornadas de API em `tests/e2e/` terão projeto npm independente, Playwright APIRequestContext, lockfile e comandos documentados. Jornadas de navegador pertencem ao frontend. Não compartilhar entidades JPA ou classes de negócio entre serviços para facilitar testes. Fixtures e utilitários locais de teste podem ser reutilizados dentro da aplicação.

- `*Test`: testes unitários e slices sem infraestrutura externa, executados pelo Surefire na fase `test`.
- `*IT`: integração com infraestrutura real, integração HTTP, contratos executáveis com dependências reais e testes de concorrência, executados pelo Failsafe em `integration-test`/`verify`. Configurar inclusões/exclusões sem execução duplicada. `verify` deve falhar se integração falhar; não usar apenas `integration-test` no CI.
- Slices que necessitam de PostgreSQL ou outro contêiner real são `*IT`.
- Testes unitários não carregam contexto Spring; utilizar `@ExtendWith(MockitoExtension.class)` quando mocks forem necessários, `@ParameterizedTest` para variações de entrada e `@Nested` quando melhorar organização.
- Usar Arrange-Act-Assert, nomes que indiquem cenário e resultado, `@DisplayName` em português quando útil. Não usar nomes genéricos (`test1`) nem verificações de interações irrelevantes. Capturar valores de retorno, estado persistido e efeitos essenciais.
- Utilizar builders/factories de dados fictícios, relógio injetável (`Clock`), UUIDs controlados quando necessário e datas previsíveis. Não mockar entidades simples nem atributos internos.

Comandos padrão, executados na raiz de cada serviço após configuração:

```bash
./mvnw test
./mvnw verify
./mvnw -Dtest=SetorServiceTest test
./mvnw -Dit.test=SetorRepositoryIT verify
```

Os nomes acima são exemplos planejados, não classes existentes. No frontend: `npm ci`, `npm run test:ci`, `npm run build`, `npm run test:e2e`; definir scripts correspondentes no `package.json`. No projeto de jornadas API: `npm ci` e `npm run test:e2e`. Documentar pré-requisitos e comandos reais no README quando implementados. Não considerar execução com `-DskipTests`, exclusão silenciosa de suítes ou seleção vazia de testes como validação.

## 4. Testes backend por camada

### 4.1. Unidade

Testar services, validadores, mappers com transformação relevante, regras de autorização de domínio, cálculos de prazos e classificação de falhas. Mockar repositórios e portas HTTP/Kafka somente para isolamento da lógica. Cobrir sucesso, limites, entradas inválidas, exceções e ausência de efeitos indevidos. Verificar que operações rejeitadas não chamam persistência ou integração quando isso constitui garantia funcional. Não usar esses testes como evidência de comportamento real de transação, SQL, filtros de segurança ou broker.

### 4.2. API e slices

Usar `@WebMvcTest` e MockMvc nos controllers MVC; `@WebFluxTest`/WebTestClient ou contexto adequado no Gateway. Importar configurações relevantes de segurança, validação, serialização e tratamento de erros; não desabilitar filtros para simplificar testes de rotas protegidas. Substituir dependências de negócio por mocks quando apropriado. Verificar status, headers, DTOs, JSON estrito, `Location`, ETag/If-Match, paginação, RFC 9457, `Cache-Control`, `WWW-Authenticate` e ausência de campos sensíveis conforme `05-CONTRATOS.md`. Testes com `jwt()`/identidade simulada comprovam autorização local, não validade de assinatura nem revogação distribuída.

### 4.3. Persistência real

Utilizar `@DataJpaTest` ou contexto completo conforme o caso, PostgreSQL Testcontainers, `@ServiceConnection` quando suportado ou `@DynamicPropertySource` para conexão dinâmica; impedir substituição por banco embarcado. Aplicar Flyway real e `ddl-auto=validate`. Testar queries, constraints, normalização, unicidade global de pessoas, integridade de setor, paginação/ordenação, `@Version`, locks, isolamento e rollback. Forçar flush/commit para revelar violações reais. Testar migração em banco vazio e a partir da versão anterior, preservando registros existentes. Migrações aplicadas não são alteradas.

Para testes de commit, after-commit, Outbox, Saga, revogação, concorrência e múltiplas requisições, não envolver todo o cenário em `@Transactional` com rollback automático: utilizar transações reais independentes e limpeza explícita. Verificar resultados em nova transação, evitando cache do persistence context. Testes concorrentes devem usar conexões/transações distintas, barreiras/latches e timeout finito; não depender de `Thread.sleep` para criar uma corrida.

### 4.4. Integração de aplicação

Usar `@SpringBootTest` com dependências reais necessárias; `RANDOM_PORT` para testes que exigem transporte HTTP real e MockMvc para integração MVC em contexto completo. Verificar transações, filtros, configuração, serialização, integração entre camadas e comportamento real dos adapters. Testar o cliente `@HttpExchange`/RestClient com WireMock, incluindo timeout, erro de autenticação interna, falhas de contrato e retentativas permitidas. Testar também cliente e servidor reais nas jornadas entre serviços; mocks não provam interoperabilidade.

## 5. Infraestrutura de testes e isolamento

- Docker disponível localmente e em runners Linux do CI. Testcontainers inicia dependências sob demanda, em portas dinâmicas; usar imagens compatíveis com o ambiente real e wait strategies verificáveis. Testes não usam o banco ou broker de desenvolvimento nem exigem serviços da AWS.
- PostgreSQL separado por serviço, com usuários exclusivos. Kafka com tópicos, grupos e chaves isolados por suíte/execução quando necessário. Redis com namespace/instância isolada. Mailpit com mensagens fictícias e consultas controladas. Chaves RSA e client secrets descartáveis exclusivos do ambiente de teste.
- Compartilhar contêineres por classe/suíte para reduzir custo quando o ciclo de vida e isolamento forem comprovados. Não habilitar reutilização persistente no CI. Respeitar cache de contexto Spring; evitar `@DirtiesContext` sem motivo. Limpar dados, tópicos/offsets, chaves Redis e e-mails conforme o desenho do teste; não limpar estado de testes concorrentes. Desabilitar execução paralela para suítes com estado compartilhado não isolado.
- Para eventos assíncronos, usar Awaitility ou polling com condição explícita, prazo máximo e diagnóstico de timeout. Não usar sleeps fixos. Controlar tarefas agendadas nos testes que precisam de ordenação, exercitando o scheduler real em testes específicos.
- Para falhas de rede, usar WireMock quando a fronteira é HTTP; desligar dependência real ou usar proxy de falhas controlado quando necessário para testar Kafka/Redis/PostgreSQL. Confirmar recuperação e estado final, não apenas exceção.
- `test` é profile exclusivo de teste, nunca habilitado em produção; configurações produtivas de autenticação/segurança não são relaxadas para obter resultados positivos. Dados sempre sintéticos, sem envio real de e-mails.

## 6. Matriz mínima de aceite funcional

Cada linha exige cenários de sucesso e rejeição nos níveis indicados, complementados pelas regras detalhadas de RF, segurança e contratos. Manter associação RF/cenário no nome, documentação ou metadados do teste, sem obrigar duplicação de testes entre níveis.

| Requisito | Cenários obrigatórios | Níveis predominantes |
|---|---|---|
| RF-001 | Cadastro válido, campos obrigatórios, normalização e sigla duplicada inclusive concorrente, data automática, colaborador proibido, repetição idempotente | Unidade, API, persistência |
| RF-002 | Lista/detalhe ativos e inativos, filtros, paginação vazia, ordenação, inexistente, papel incorreto | API, integração |
| RF-003 | Atualização válida, unicidade, criação imutável, If-Match ausente/desatualizado e corrida de versão | Unidade, API, integração |
| RF-004 | Ativação/inativação lógica, vínculos preservados, impedir novo vínculo inativo mesmo sob concorrência | Unidade, integração |
| RF-005 | Campos válidos, CPF, e-mail e matrícula globalmente únicos (inclusive entre papéis), setor obrigatório ativo, cadastro + Outbox atômicos, nenhum segredo | API, integração |
| RF-006 | Consulta administrativa e própria, manipulação de ID, listagem proibida ao colaborador, inativos e 404 | API, integração, E2E |
| RF-007 | Edição permitida, identidade imutável, setor de destino ativo, reautenticação para dados sensíveis, saga de e-mail e revogação | Unidade, API, integração, E2E |
| RF-008 | Inativação bloqueia tokens/sessões, reativação preserva bloqueios independentes, falha parcial não retorna conclusão | Integração, E2E |
| RF-009 | Cadastro de gerente com/sem setor, unicidade global, bootstrap único e seguro, papel fixo | Unidade, API, integração, E2E |
| RF-010 | Autoalteração proibida, último gerente apto protegido, duas operações concorrentes, gerente bloqueado não conta | Unidade, integração concorrente |
| RF-011 | Listagem/detalhe autorizado, ativos/inativos, ausência de dados de segurança | API, integração |
| RF-012 | Edição própria e de terceiros permitida, campos proibidos, reautenticação, unicidade e setor | Unidade, API, integração |
| RF-013 | Inativação/reativação de outro gerente, auditoria, continuidade sob concorrência e confirmação efetiva | Integração, E2E |
| RF-014 | Conta única pendente, duplicação de evento, falha recuperável, convite elegível | Integração Kafka, E2E |
| RF-015 | Ativação válida, token expirado/usado/desconhecido, troca de convite, consumo concorrente, conta bloqueada, sem login automático | Unidade, API, integração, E2E |
| RF-016 | Login, erros genéricos, bloqueio, refresh, expiração, rotação/reutilização e revogação | Unidade, API, integração, E2E |
| RF-017 | RBAC, propriedade, revogação, tokens de serviço não autorizam como usuário, bypass do Gateway | API, integração, E2E |
| RF-018 | Resposta genérica, token único, troca de senha, revogação global, recuperação não ativa/desbloqueia | Unidade, API, integração, E2E |
| RF-019 | Logout atual preserva demais sessões, global revoga todas, falha não confirma logout, ID adulterado | API, integração, E2E |
| RF-020 | Snapshot versionado, duplicata, evento antigo, saga, retry/DLT, falha e reconciliação sem acesso indevido | Integração HTTP/Kafka, E2E |
| RF-021 | Senha atual correta, nova diferente e válida, alteração própria, todas as sessões revogadas e auditoria | Unidade, API, integração, E2E |

## 7. Segurança, consistência e concorrência

Seguir integralmente `04-SEGURANCA.md`. Os testes abaixo são obrigatórios antes de concluir o incremento correspondente; não substituem a matriz de aceite.

### 7.1. Identidade e credenciais

- JWT real assinado por chave de teste: RS256 permitido, assinatura adulterada, `kid` desconhecido, emissor/audiência errados, claims ausentes, algoritmo proibido, expiração e tolerância temporal. Testar rotação JWKS, coexistência planejada de chaves e remoção de confiança após comprometimento. Tokens de usuário e serviço nunca são intercambiáveis.
- Login e refresh consultam estado autoritativo; conta pendente, cadastro inativo e bloqueio independente não autenticam. Testar ausência de enumeração por status/corpo e avaliar diferenças de tempo em ensaio controlado, sem exigir igualdade exata de latência.
- BCrypt com salt, hash correto, senhas comuns/comprometidas, mínimo e limite de 72 bytes UTF-8, senha Unicode e ausência de truncamento. Não expor hash, senha ou tokens em logs/respostas. Usar configuração produtiva de custo no teste de desempenho e pelo menos um teste de compatibilidade do encoder; não reduzir política em produção.
- Refresh: consumo e rotação atômicos, corrida de duas renovações com revogação efetiva da sessão por reutilização, rollback não desfaz revogação, token desconhecido não revoga sessão de terceiro. Validade absoluta e deslizante, revogação concorrente com login/refresh e renovação após senha alterada. Testar logout atual e global com pelo menos duas sessões reais.
- Ativação, recuperação, reenvio e reautenticação: token opaco/hash em armazenamento, finalidade, expiração, uso único, reemissão, prova vinculada a ator/sessão/alvo/campos, corrida de consumo, invalidação de convites e recuperação após alteração sensível. Testar ausência de login automático, revogação global ao trocar senha e respeito a bloqueios existentes.
- CSRF e origem: login/refresh/logout protegidos, cookie HttpOnly/Secure/SameSite/Path corretos em configuração equivalente à produção, CORS com allowlist, rejeição de origem não autorizada, headers de segurança, cache de credenciais desabilitado, inexistência de rotas internas no Gateway. Validar com navegador real via HTTPS de teste quando atributos exigirem TLS.
- Rate limiting real no Redis por IP e identificador, TTL e atomicidade, respostas genéricas, falha temporária do limitador crítico retorna 503, não induz bloqueio permanente do último gerente.

### 7.2. Saga e concorrência

- Inativação, reativação e alteração de e-mail: falha antes/depois de cada commit, timeout com commit remoto confirmado ou não, perda de resposta, restart, recuperação por mesmo `operationId`, idempotência e versão/fences. Verificar ordem dos efeitos, reservas e estado consultável da operação; 202 não significa conclusão. Nunca retornar 200 antes de segurança confirmada.
- Exercitar consulta de sessão no PostgreSQL primário e indisponibilidade da identidade: 401 quando revogada, 503 quando verificação impossível, sem fallback autorizador e sem cache positivo. Requisições já autorizadas em execução não são canceladas retroativamente; testar revalidação das operações críticas conforme segurança.
- Reativação não remove bloqueios independentes nem restaura sessão. E-mail novo não autentica antes do commit cadastral e conclusão da identidade. Evento antigo não libera restrição. Inativação anterior ao provisionamento preserva fence e impede acesso indevido posterior.
- Testar duas inativações de gerentes simultâneas, alteração sensível de e-mail que reduz elegibilidade do último gerente, bloqueios relevantes, autoalteração e bootstrap simultâneo/repetido. Verificar lock comum, contagem correta de aptos e transações distintas. Procedimento excepcional de recuperação autorizado e auditado deve ser ensaiado sem criar endpoint público.
- Idempotency-Key: mesma chave/payload/ator reproduz resultado autorizado, chave com payload divergente rejeita, concorrência cria um único recurso/operação, pendência não expira, respostas não contêm credenciais e não contornam autorização. ETag/If-Match e unicidade testados contra banco real.

## 8. Mensageria, cache e resiliência

### 8.1. Kafka e Transactional Outbox

Testar com PostgreSQL e Kafka reais via Testcontainers, versão do schema JSON em `docs/contracts/kafka/` e tópico conforme `05-CONTRATOS.md`.

- Alteração de negócio e Outbox persistem ou sofrem rollback juntas. Publisher marca publicado somente após ACK; falha após ACK e antes do commit gera possível duplicata, tratada pelo consumidor.
- Concorrência de publishers, lease expirado/recovery, ordem de publicação por pessoa, chave de partição, tentativas sem descartar pendentes. Não confundir idempotência do producer Kafka com entrega exatamente uma vez de ponta a ponta.
- Inbox e efeitos persistidos atomicamente; offset confirmado após commit. Reentrega, reinício e falha após commit antes do offset não duplicam conta, convite ou outros efeitos.
- Versões antigas, saltos de versão, divergência de payload e papel, evento antes/depois de comando síncrono, não liberar bloqueios por evento isolado.
- Retry limitado, falhas permanentes, DLT durável, quarentena e eventos seguintes do agregado. Agregados não afetados continuam quando seguro; chave inválida exige isolamento da partição. Falha ao persistir/publicar DLT impede confirmação prematura do offset. Reprocessamento com eventId original, versão, fences e auditoria.
- Verificar consumer lag, pendências do Outbox, métricas de retry/DLT e propagação do trace sem dados sensíveis. Mailpit valida conteúdo do convite e ausência de duplicidade lógica, sem exigir entrega física de e-mail exatamente uma vez.

### 8.2. Redis

- Cache Aside: miss lê PostgreSQL e popula; hit não repete consulta de leitura cacheável; expiração e invalidação após commit. Rollback não publica alteração fictícia. Testar falha de invalidação, corrida de preenchimento e recuperação dentro da estratégia de consistência eventual/TTL acordada.
- Validar namespace, serialização, autorização anterior ao cache e ausência de dados pessoais/segurança. Regras de setor ativo, unicidade e acesso consultam fonte autoritativa mesmo com cache desatualizado.
- Falha de Redis: consultas cacheáveis têm fallback ao banco; rate limiting sensível falha de forma fechada. Confirmar recuperação sem usar Redis como fonte de verdade.

### 8.3. HTTP, Gateway e resiliência

- WireMock: timeout de conexão/resposta, erro 5xx, resposta malformada, 401/403 do cliente interno, circuito aberto/half-open/fechado, bulkhead e recuperação. Limites e relógio controláveis nos testes. Verificar número de chamadas e retentativas; nenhuma repetição de comando não idempotente com resultado incerto.
- Gateway: roteamento público, recusa de `/internal/v1` e emissão de token de serviço, remoção de cabeçalhos não confiáveis, CORS, rate limiting, correlação e propagação de erros. Testar acesso direto a serviço em rede de teste para comprovar segurança em profundidade.
- OAuth2 Client Credentials real em integração: autenticação, audience, scope, expiração, cliente bloqueado, tokens de usuário/serviço distintos e autorização de ator em comandos críticos. Testar token cacheado de serviço sem confundi-lo com sessão de usuário.

## 9. Contratos e integração ponta a ponta

### 9.1. Contratos executáveis

Versionar OpenAPI e JSON Schema antes do código consumidor/produtor afetado conforme `05-CONTRATOS.md`. Validar respostas, requisições, erros e headers contra contrato; comparar alterações de schema com a versão anterior para identificar incompatibilidades. Testes de provider verificam comportamento real dos endpoints; testes de consumer verificam serialização e expectativas com WireMock derivado dos contratos versionados. Não tratar stubs manuais isolados como prova de compatibilidade. Validar ambos os lados no CI e executar jornada real de integração. Para Kafka, validar exemplos e mensagens reais contra schema, tolerância a campos adicionais opcionais e rejeição de versões incompatíveis. Não introduzir Pact ou Spring Cloud Contract inicialmente; avaliar apenas se o volume de consumidores exigir uma plataforma dedicada, registrando ADR.

### 9.2. Jornadas HTTP e navegador

Utilizar aplicações reais, Gateway, PostgreSQL, Kafka, Redis e Mailpit em ambiente Compose efêmero; em fases posteriores repetir smoke/E2E em Kubernetes e homologação AWS. Não utilizar mocks nas jornadas que comprovam consistência distribuída. Criar dados sintéticos via bootstrap autorizado e APIs, jamais bypassar segurança produtiva. Aguardar condições observáveis, com timeout, para provisionamento/convites e saga; não assumir consistência imediata.

Jornadas mínimas: bootstrap e convite do primeiro gerente; ativação e login; cadastro/edição/inativação de setor; cadastro de colaborador e gerente; provisionamento Kafka e convite; login do colaborador e consulta própria; rejeição de acesso alheio; atualização sensível com reautenticação; inativação e perda de acesso; reativação sem restaurar sessão; recuperação e mudança de senha; refresh, logout atual/global. Testar jornada de falha parcial e reconciliação com ambiente controlado. Executar pela API antes de existir frontend; após Angular, complementar com jornadas de interface críticas.

## 10. Frontend Angular

- Vitest e TestBed: lógica de componentes standalone, Reactive Forms, validações, serviços HTTP, interceptors, guards e estados de carregamento/erro. Utilizar HttpTestingController para verificar URLs, payload, headers e reação a respostas 401/403/409/412/428/429/503 e Problem Details. Não testar implementação de Angular Material.
- Testar refresh single-flight, coordenação entre abas em navegador real, falha de renovação sem loop, não enviar Bearer a origem externa, armazenamento apenas em memória, CSRF, limpeza de estado, logout sem confirmação indevida. Guards são proteção de UX, não evidência de autorização no backend.
- Listagem paginada, filtros, formulários cadastrais, ETag/If-Match, idempotência, status de saga e polling com cancelamento. Testar comportamento acessível básico: labels, navegação por teclado, foco e mensagem de erro.
- Playwright: testes em Chromium no CI, smoke em Firefox/WebKit antes de produção quando suportado; fixtures independentes, locators por papel/label, auto-wait, sem sleeps fixos. Capturar traces/screenshots em falha com dados fictícios e sem exposição de credenciais. Não mascarar teste instável com retries ilimitados; no CI permitir no máximo uma tentativa adicional diagnóstica e tratar resultado flaky como falha do gate.
- Usar scripts npm não interativos no CI, lockfile e versão de Node LTS compatível com Angular.

## 11. Desempenho, infraestrutura e operação

### 11.1. Carga e desempenho

Utilizar k6 OSS em ambiente isolado, local para baseline e homologação para validação representativa. Scripts versionados em `tests/performance/`, dados sintéticos, resultados com perfil de carga, versão/digest, recursos alocados, duração e ambiente. Não usar dados/credenciais reais nem executar carga em produção ou infraestrutura paga sem autorização.

Parâmetros iniciais de ensaio (hipóteses de engenharia, não SLO/SLA nem capacidade comprovada): 20 usuários virtuais, aquecimento de 1 minuto, carga estável de 5 minutos; leituras cadastrais autorizadas p95 <= 500 ms, mutações síncronas p95 <= 1 s, login p95 <= 1 s com BCrypt produtivo, erros inesperados < 1% (excluir rejeições deliberadas e medir separadamente). Testar login/refresh em cenário separado, dentro dos limites antiabuso, e cache quente/frio, PostgreSQL, Kafka, Outbox e recuperação de dependência. Medir provisionamento cadastro→conta elegível em ambiente saudável, meta inicial p95 <= 10 s sem considerar entrega externa de e-mail. Para saga 202, medir conclusão separadamente da latência de aceite. Configurar thresholds k6 que falham o ensaio; publicar resultados e ajustar parâmetros com evidência. Não reduzir segurança nem ocultar erros para cumprir metas.

Aumentar carga gradualmente após baseline; medir CPU/memória, Hikari, latência, erros, lag, Outbox e circuit breakers no stack de observabilidade. Antes da produção, registrar dimensionamento e metas verificadas em `09-OPERACAO.md`. Não exigir alta carga em cada PR.

### 11.2. Infraestrutura e deploy

- Docker: build de imagens, execução não root, health checks, variáveis externas, inicialização e encerramento gracioso; verificar ausência de segredos incorporados e compatibilidade das imagens.
- Helm: `helm lint`, `helm template` com values por ambiente, validar manifests contra versão-alvo do Kubernetes (kubeconform ou equivalente se necessário), Trivy config. Testar Service/DNS, ingress/roteamento, readiness/liveness/startup, recursos, políticas de rede, réplicas, ConfigMap e acesso autorizado a segredos.
- Terraform: `terraform fmt -check`, `terraform init -backend=false` e `terraform validate` por módulo/root aplicável; Trivy config. `terraform plan` por ambiente autorizado com credenciais mínimas e revisão do plano; nunca aplicar infraestrutura paga automaticamente como teste. Não publicar state/plan sensível como artefato aberto. Validar configuração de EKS/RDS/MSK/ElastiCache/SES, IAM, VPC e criptografia conforme arquitetura, sem provisionar recursos nesta etapa documental.
- Homologação: smoke após deploy, rotas HTTPS, readiness, conectividade real entre serviços, login de usuário sintético autorizado, publicação/consumo controlados, Redis, métricas/logs/traces, políticas de rede e rotação de segredos/chaves quando aplicável. Ensaiar restart, rollout, rollback e restore de backup em ambiente isolado. Verificar compatibilidade de migrações; rollback de imagem não implica rollback destrutivo do banco.
- Produção: smoke de baixo impacto, health e observabilidade após promoção do mesmo digest. Não executar testes destrutivos, carga ou bootstrap repetido em produção. Runbooks e critérios operacionais em `09-OPERACAO.md`.

## 12. Cobertura, Quality Gate e CI/CD

### 12.1. Cobertura

Gerar JaCoCo XML/HTML incluindo resultados unitários e integração (agentes/arquivos de execução separados ou merge correto, sem sobrescrever relatórios; configurar Surefire/Failsafe e preservar argLine do agente). Gerar LCOV do Vitest para frontend. Publicar cobertura por aplicação no SonarQube Cloud. Adotar Sonar Way como base, incluindo meta mínima de 80% de cobertura em código novo (métrica Sonar combina linhas e condições), duplicação em código novo <= 3%, avaliações de qualidade exigidas pelo gate e revisão de hotspots. O Sonar pode aplicar tolerância para mudanças pequenas; não confundir gate verde com cobertura garantida em cada arquivo.

Meta complementar local do projeto: 80% de linhas e 70% de branches no código de negócio Java e frontend elegível, monitoradas por aplicação; no primeiro incremento com código de negócio, configurar verificações de cobertura para esses pacotes e evoluir conforme baseline real. Em suites iniciais sem código de negócio, registrar inaplicabilidade, não inventar cobertura. Critérios de segurança e aceite obrigatórios prevalecem sobre percentuais. Excluir somente código gerado e arquivos declarativos sem lógica, com justificativa explícita; não excluir services/controllers complexos, segurança ou falhas para alcançar metas. Não exigir 100% artificial nem testes de getters/setters triviais.

### 12.2. Pipeline GitHub Actions

| Momento | Verificações |
|---|---|
| PR e push à main | Detectar aplicações afetadas; build, unitários, slices, integração real, contratos, frontend lint/build/testes quando aplicável; JaCoCo/LCOV; Sonar e Trivy; validação Helm/Terraform se alterados |
| Alteração entre serviços ou de contratos | Executar também suites dos consumidores/produtores e jornadas E2E afetadas no ambiente efêmero |
| Main após CI aprovado | Construir imagens afetadas, scan da imagem, publicar ECR via OIDC e registrar digest; deploy automático em homologação quando ambiente estiver provisionado e autorizado |
| Homologação | Smoke/E2E obrigatórios, ensaios de carga e falhas planejados antes da promoção relevante; verificar observabilidade e evidências |
| Produção | Aprovação manual, mesmo digest homologado, smoke e monitoramento; bloquear promoção se gate obrigatório falhar |

Executar `./mvnw -B verify` por backend afetado; configurar pipeline para falhar se testes ou verificações obrigatórias falharem. Relatórios Surefire/Failsafe, JaCoCo, frontend, Playwright e k6 devem ser arquivados quando aplicável, inclusive em falha, com retenção inicial de 14 dias e sanitização. Sonar por aplicação/monorepo conforme recursos disponíveis do plano; tornar Quality Gate uma verificação obrigatória, sem considerar análise enviada como aprovação. Caso plano/ferramenta não suporte a configuração prevista, registrar bloqueio e definir alternativa explícita antes de declarar gate concluído. Não adicionar segredos a PRs de forks nem usar `pull_request_target` para executar código não confiável com credenciais. Separar workflows não privilegiados de publicação/deploy.

Trivy: analisar dependências/filesystem, Docker, Helm/Terraform e imagens finais; falhar em vulnerabilidades HIGH/CRITICAL e achados de segredo/misconfiguration de risco alto/crítico conforme política, sem ignorar CVEs indiscriminadamente. Exceção somente justificada, com responsável, mitigação e prazo de expiração, documentada e autorizada; não relaxar política por conveniência. Não divulgar segredos nos relatórios. Fixar versões das actions e ferramentas e utilizar permissões mínimas. Proteger `main` com verificações obrigatórias conforme configuração disponível; não contornar falhas. Não mascarar falhas com `continue-on-error` em gates obrigatórios. Se Docker/serviço de qualidade indisponível, tarefa fica não validada até correção.

## 13. Definition of Done e rastreabilidade

Um incremento pode ser concluído somente quando:

1. Requisitos e contratos aplicáveis implementados, incluindo rejeições e consequências de segurança.
2. Código compila e testes relevantes executados com sucesso; cenários críticos e regressões cobertos.
3. Migrações, dependências, configurações e documentação afetadas atualizadas. Contratos executáveis versionados quando aplicável.
4. Cobertura e análise de qualidade aplicáveis avaliadas; nenhum problema bloqueante ocultado. Falhas de integração e concorrência testadas quando pertinentes.
5. `docs/08-PROGRESSO.md` registra RFs, componentes, comandos e resultados reais, pendências, próxima tarefa e referência de commit quando disponível. Não inventar execução, hashes nem resultados.
6. Mentor explica conceitos, código e testes do incremento ao usuário; usuário executa commit/push, salvo autorização explícita em contrário. Alterações e deploy seguem `AGENTS.md`.

Testes ainda não aplicáveis ao incremento permanecem planejados, não aprovados. Registrar limitações de ambiente separadamente de falhas de código. Quando houver divergência de comportamento/documentação, encaminhar conforme `AGENTS.md`, sem alterar requisitos silenciosamente.

## 14. Referências técnicas

- Spring Boot — Testing: https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html
- Spring Boot — Testcontainers: https://docs.spring.io/spring-boot/reference/testing/testcontainers.html
- Angular — Testing: https://angular.dev/guide/testing
- Angular — End-to-End: https://angular.dev/tools/cli/end-to-end
- SonarQube Cloud — Quality Gates: https://docs.sonarsource.com/sonarqube-cloud/standards/managing-quality-gates/introduction-to-quality-gates
- Grafana k6 — Thresholds: https://grafana.com/docs/k6/latest/using-k6/thresholds/

A estratégia acrescenta AssertJ, Surefire/Failsafe, Awaitility, Vitest, Playwright e k6 às ferramentas complementares de teste/qualidade; alinhar os documentos de arquitetura e AGENTS na revisão documental subsequente. Parâmetros de cobertura/carga/retentativas de teste são escolhas técnicas do projeto, não exigências universais de mercado. Versões exatas e scripts serão definidos antes da implementação correspondente. Nenhum teste, pipeline, infraestrutura ou resultado de desempenho é considerado existente apenas por este documento.

### Preparação HTTP isolada — M02.05

CadastralControllersTest importa explicitamente os três controllers fora do scan produtivo. MockMvc exercita controllers reais, serviços substituídos por Mockito e principals fornecidos pelo Spring Security Test. A política administrativa e CSRF pertencem somente ao contexto de teste; não comprovam JWT, sessões ou autorização produtiva. O contexto normal possui regressão de ausência das rotas e de Swagger/OpenAPI.

Springdoc gera OpenAPI 3.1 dos controllers e Records sem carregar a especificação normativa como fonte de geração. A comparação detecta divergências relevantes de operações, campos, parâmetros e headers; NetworkNT verifica corpos com formatos assertivos. A divergência conhecida entre @Email e format: email Kafka possui teste diagnóstico e deve ser resolvida antes do produtor M03.01. Baseline de 254 testes preservada; execução dos novos testes apenas no CI.

### M03.01 — Broker real e recuperação

KafkaOutboxIT usa PostgreSQL 18.7 e apache/kafka:4.2.2 via Testcontainers, separado
do contexto anterior porque acrescenta broker e tracing reais. Reutiliza o script
kafka-init original na rede do teste, com consumidor exclusivamente de inspeção.
Scheduler desligado; polling explícito. Cobrem-se ACK, snapshot/chave/schema/W3C,
pausa real do broker, cadastro offline e retomada, SKIP LOCKED, leases/fencing,
backoff, duplicidade após falha PostgreSQL pós-ACK, retenção e evolução V4→V5.
Fixtures controlam timestamps por SQL sem Thread.sleep; disputas usam barreiras,
latches, conexões/transações independentes e encerramento com timeouts finitos.
Duplicatas e offsets só são afirmados para a versão inicial 1 efetivamente emitida.
Nenhum teste comprova ordem de versões futuras ou exactly-once. Teste anterior
V2→V4 passa a indicar target4 explicitamente, preservando seu objetivo original.
A validação integrada dos 319 cenários anteriores e novos testes é exclusiva do CI.

### Bloco06 — Inbox, offsets e teste real entre serviços

IdentidadeServiceApplicationIT reutiliza o PostgreSQL do contexto inicial para
migrations/configuração/contas/Inbox, formatos, rollback, unicidade, concorrência e
restrições pré-provisionamento. KafkaConsumerIT usa broker real, falha PostgreSQL
real e checagem de offsets com AdminClient. Listener de fault injection somente em
teste demonstra a janela commit local→offset sem alterar produção. Contadores,
logs sanitizados e propagação de contexto real são conferidos; sem Thread.sleep.

integration-tests é harness exclusivamente de testes, sem dependência de artefatos
Java das aplicações. Pré-requisitos gerados no CI: ambos clean verify (JARs/classes
compilados) e classpath do launcher via dependency-plugin3.10.0. Harness executa
JVMs independentes e bancos distintos Testcontainers, cadastro orquestrado/outbox/
polling/consumer reais e replay com comprovação de offset e unicidade. A fixture
não possui HTTP, não é empacotada na imagem e não cria autenticação fictícia. Apenas
ela é copiada para classpath de teste do processo, sem demais slices/fixtures.
Relatórios Failsafe do harness são obrigatórios no CI e publicados com always;
Sonar o classifica como módulo test-only, sem exclusões artificiais de cobertura.

Awaitility4.3.0 gerenciado pelo Boot, licençaApache2.0, compatível Java21; fontes:
https://www.awaitility.org/ e https://maven.apache.org/plugins/maven-dependency-plugin/build-classpath-mojo.html .
Registro histórico da implementação inicial do Bloco06: naquele incremento não houve
build/teste/scan local. Revisão posterior nos itens99–101 executou as suítes; a política
permanente foi atualizada no item103. Validação estática não substitui execução.

### Validação local obrigatória e resiliência — M03.03

Conforme AGENTS §9/item103: revisão preventiva, test-compile, test e clean verify por
serviço; classpath/harness quando aplicável, correção/revalidação antes de push.
Execução sequencial JDK21, temporários em disco, heap/metaspace/CPUs limitados e
monitor RAM/swap; sem Docker Build/Trivy/Sonar locais. Bloqueador impede declarar
pronto. CI continua obrigatório e independente da aprovação local.

KafkaResilienciaIT usa PostgreSQL/Kafka reais: retries com txids distintos, esgotamento,
transição permanente, DLT/ACK, falhas de persistência e broker/PG, pendências e offsets,
reinício/redistribuição e chaves inválidas. Cada cenário tem grupo efêmero iniciado
antes de produzir seus dados; não depende da ordem dos métodos. Reinícios no cenário
preservam grupo/offsets, sem reset do registro em teste. Esperar falha real do envio
antes de restaurar broker, pois stop tem timeout próprio.

KafkaMaterialInseguroIT comprova suspensão com material não seguro, recusa de liberação
mesmo com schema válido e sobrevivência em container novo; outras partições continuam.
QuarentenaIT prova constraints/imutabilidade, versões/migrations2→5, recuperação
ordenada, concorrência com consumo, rejeição/auditoria, profile sem web e encerramento
forçado da própria JVM antes do commit, com rollback e repetição do mesmo UUID/eventId.
Testes anteriores de parada foram adaptados sem remover atomicidade, privacidade,
reentrega ou offsets. Harness mantém aplicações/bancos independentes e fluxo real
cadastro→Outbox→Kafka→Conta/Inbox. Novos testes não usam H2/Embedded Kafka nem sleeps
para provocar concorrência. Relatórios finais/contagens estão no progresso.

### M03.04 — Credenciais, SMTP e ativação

SenhasTest verifica BCrypt12 real/salt/matches/Unicode/limites/lista e mede tempo semSLA; TokensTest formato canônico/CSPRNG/hash; CriptografiaConvitesTest round-trip/adulteração/AAD/rotação; configuração fail-closed e métricas pós-commit com Mockito/registry fechado.

ConvitesIT usa PostgreSQL/Mailpit reais: envio/API/token, ativação, rollback de credencial e auditoria, restrição/quarentena concorrentes, reemissão, consumo único, backoff/limite4, lease/fencing, destinatário alterado, expiração, rejeições auditadas e remoção de material. Sem imprimir corpos/tokens nem usar Thread.sleep. QuarentenaIT verifica recuperação parcial/concluída e evoluçãoV2→V4→V5→V9 preservando dados. KafkaResilienciaIT verifica falha real de fila sem avanço de offset.

Harness continua com aplicações/bancos independentes, agora inclui Mailpit e reinício com fila pendente. Launcher exclusivamente de teste chama ativação interna viaPropertiesLauncher, isolado num diretório com uma classe; JAR produtivo não contém launcher/testconfig. Nenhum endpoint de bypass. Perfiltest desliga apenas agenda concorrente, núcleo/fila/envio reais são invocados explicitamente; não é um perfil para expor APIs. Código cadastral e seus349 cenários preservados.

### M03.05 — bootstrap real e continuidade

BootstrapIT usa PostgreSQL real para singleton, lock, replay, divergência, gerente legado, setor opcional e falhas reais de Outbox/auditoria/controle. BootstrapProcessIT executa JAR real em JVM separada, com arquivos0400/chave descartável e Kafka indisponível, verificando encerramento, rejeição de web/profiles combinados, replay e privacidade. ContinuidadeIT cobre aptidão, restrição pré-provisionamento/técnica, rollback de auditoria e disputas reais com pg_stat_activity/latches, sem sleep. EvoluçãoV5→V6 eV9→V10 ocorre em bancos efêmeros isolados. Harness preserva jornada anterior e adiciona ApplicationRunner→worker normal→Kafka→identidade→Mailpit→ativação/gerente apto. Compose recebe validação estática, sem alegar execução containerizada. Suítes finais sequenciais com limites de JVM e temporários em disco; Docker/Trivy/Sonar reservados ao CI.

### Bloco10C–F — estado de validação em andamento

ChavesAssinaturaTest/EmissorAccessTokenTest usam RSA e bibliotecas reais; TokensRefreshTest confere entropia, formato e hash. SessõesSegurancaIT foi escrito com PostgreSQL, relógio controlável, falhas de assinatura injetadas na fronteira (assinatura normal continua real), transações independentes e espera de locks observada em pg_stat_activity. Abrange criação, renovação, reuse commitado, revogação, restrição/quarentena, rollback e concorrência. A fixture distribuída foi ampliada para reabrir a aplicação da identidade, autenticar, renovar e revogar, sem endpoint de bypass. As primeiras tentativas foram interrompidas pelo monitor devido à swap livre abaixo450MiB; o usuário ampliou a swap e a execução foi retomada. O núcleo passou nos testes PostgreSQL focados; os resultados das suítes finais e do harness são registrados no progresso. Não confundir validação local com CI.


### Bloco11A — persistência de clientes OAuth2

ClientesServicoTest cobre rejeição de configurações incompatíveis antes de JDBC. ClientesServicoIT usa PostgreSQL real:V14, evolução13→14 com conta preservada, serialização/mapper oficiais, hashBCrypt real, unicidade, CHECKs, defaults bloqueados, atualização sem desbloqueio e componentes recriados em conexão independente. Captura de logs evita exposição de secret/hash. MockMvc no contexto normal exige404 para token/JWKS/login/descoberta e ausência de SecurityFilterChain/FilterChainProxy, com saúde nativa preservada. O teste legado de autenticação deixa de exigir ausência da biblioteca Web (agora transitiva) e exige ausência efetiva dos filtros, mantendo a verificação de falha de infraestrutura sanitizada.

Rodada focada:69 unitários+52 integrações da identidade. Não equivale à revalidação completa dos549 casos anteriores nem ao teste HTTP de emissão de serviços, ainda não implementado. Suíte completa dos dois serviços/harness permanece obrigatória no encerramento da M04.02.

### M04.02 — Validação integrada local

HTTP real com Spring completo, PostgreSQL e RSA descartável comprova emissão nativa, JWKS público, separação de perfis, claims, scope, bloqueio/rotação, invalidação após reabilitação e corrida entre autenticação e bloqueio. Endpoint interno comprova401/403/503, entrada estrita, papel/pessoa divergentes, restrição/inatividade e revogação já commitada, sem cache positivo.

WireMock standalone3.13.2 cobre Client Credentials real do cliente oficial, headers/scopes, cache/margem, concorrência, erros OAuth2/HTTP, JSON malformado, redirects e ausência de retry indevido. Servidor TCP local sem completar TLS comprova timeout de conexão; resposta atrasada cobre timeout de leitura. Latches e Awaitility verificam circuito fechado/aberto/half-open, bulkhead, cancelamento e orçamento total. Não há Thread.sleep arbitrário, H2, mocks como única evidência de broker/banco ou flags para ignorar testes.

Harness mantém as duas jornadas independentes anteriores, acrescentando cliente OAuth2 provisionado por fixture restrita, consulta positiva via serviço cadastral, reutilização comprovada por métrica, revogação, bloqueio do token em cache, reabilitação e parada/reinício real do emissor, com recuperação fail-closed. Aplicações e bancos permanecem independentes; nenhum endpoint de bypass foi criado.

Validação local final: **600 testes**, zero falhas, erros ou ignorados: cadastro 245 unitários + 145 integrações; identidade 73 unitários + 135 integrações; harness2. Não somados testes focados/repetidos. JaCoCo cadastro 95.79% linhas/78.33% branches; identidade 96.07%/72.46%. RAM disponível mínima 1678MiB; swap livre mínima 7202MiB; nenhuma interrupção por recursos. Confirmação remota do novo estado ainda pendente.

Executados test-compile/test/clean verify nos dois serviços, preparação de classpath e clean verify do harness. Após revisão do limiar NaN, reexecutados cadastro e harness; fontes da identidade permaneceram iguais às da suíte integral aprovada. Relatórios Surefire/Failsafe e JaCoCo HTML/XML conferidos; contagem cadastral usa145 casos reais e summary Failsafe (XML agregado de classes aninhadas declara144). Verificações estáticas incluem Actionlint, XML/YAML/JSON, shell, Compose sem interpolação, equivalência dos schemas, links/numeração do roteiro e git diff --check. CI permanece obrigatório para Docker Build, Trivy e SonarQube.

### Correção residual CSRF — M04.02

Testes HTTP reais comprovam Client Credentials sem token CSRF, JWKS público, Bearer legítimo, exceções nativas com CsrfFilter presente nas duas cadeias, recusa de Origin externo/null, Referer e Fetch Metadata, ausência de CORS/sessões e rejeição de cookies/query/form como credenciais. OPTIONS200 sem permissões CORS não libera navegador. WireMock exige o novo marcador na aquisição OAuth2, e o harness real comprova interoperabilidade com cliente cadastral.

Validação final própria: **604 testes**, zero falhas, erros ou ignorados. Cadastro:245 unitários+145 integrações; identidade:74 unitários+138 integrações; harness:2. Não somadas execuções focadas ou repetidas. JaCoCo cadastro:95.79% linhas/78.33% branches; identidade:96.11%/72.84%. RAM disponível mínima:1325MiB; swap livre mínima:6301MiB. Nenhuma interrupção por memória.

Regra java:S4502 confirmada no Sonar remoto; sua nova aprovação depende do próximo CI. Sem suppressions ou relaxamento dos testes anteriores.

### Bloco12A — validação focada de JWT de usuário

Validação focada própria:50 testes distintos aprovados, zero falhas/erros/ignorados. Cadastro22 unitários (5 perfil JWT,4 JWKS,13 clienteHTTP) e2 integrações de contexto/ausência de rotas; identidade13 unitários (5 perfil,4 chaves,4 emissor) e13 integrações HTTP do Authorization Server. RAM disponível mínima2075MiB; swap livre mínima6900MiB. Compilação produtiva/testes dos dois serviços e compilação do harness aprovadas. Não executadas suítes completas nem harness distribuído, conforme limite do12A; obrigatórios ao encerrar M04.03.

Material RSA apenas descartável; Clock fixo nos testes de claims; WireMock real para JWKS, rotação, indisponibilidade e timeout. Contexto PostgreSQL real comprova preservação HTTP e ausência de rotas novas. Não somar esses50 testes aos604 do CI como se uma suíte completa nova tivesse sido executada.

### Bloco12B — composição JWT e sessão autoritativa

Validação própria focada:83 casos distintos aprovados, zero falhas/erros/ignorados. Cadastro:40 unitários (5 composição nativa,6 composição remota,5 perfil JWT,4 JWKS,13 cliente HTTP,7 resiliência) e2 integrações de contexto sem novas cadeias/controllers/login. Identidade:14 unitários (5 composição,5 perfil,4 emissor),5 novas integrações de composição local com PostgreSQL,13 AuthorizationServerIT e9 AutenticacaoCredenciaisIT. São21 novos casos; os demais são regressões, sem somar execuções repetidas ao baseline integrado604.

A composição usa RSA real e Clock controlável. JWT inválido, expirado ou de serviço não chega à consulta autoritativa; claims verificadas, credencial OAuth2 distinta, reutilização de token e nova consulta após resposta negativa são conferidos em HTTP real com WireMock. Timeout, contrato malformado,401/403 da aplicação, falha de token, circuito aberto e saturação rejeitam autenticação com indisponibilidade tipada. Na identidade, consulta sem criar/renovar sessão, restrições/quarentena/revisão e commit de revogação por conexão independente comprovam ausência de cache positivo. Falha real de tabela mantém distinção entre infraestrutura e token inválido.

Comandos executados sequencialmente com JDK21: test-compile dos dois serviços; test com seleção das classes acima; failsafe:integration-test e failsafe:verify com seleção das integrações acima; test-compile de integration-tests/pom.xml. Surefire/Failsafe conferidos. Actionlint, parses XML/YAML/JSON, shell/wrappers/workflow, Compose estático, schemas Kafka equivalentes, links/numeração do roteiro e git diff --check aprovados. Mínimos observados:1754MiB de RAM disponível e5616MiB de swap livre. Uma asserção inicial revelou classificação OAuth2401 como falha genérica; corrigida e reexecutada a seleção completa afetada,40/40 aprovados.

Não executadas suítes completas, harness distribuído, Docker Build, Trivy ou Sonar nesta rodada. Não há nova cobertura global de suítes completas; JaCoCo de execuções focadas não é comparável à cobertura integrada anterior. Validação integrada final permanece obrigatória ao encerrar M04.03. O mapeamento HTTP do fluxo de usuário pertence ao12C; não há rota produtiva de teste ou bypass.

### Bloco12C — SecurityFilterChains e erros HTTP

Validação local focada:168 casos distintos aprovados, zero falhas/erros/ignorados nos relatórios finais. Cadastro106 unitários/slices (40 JWT/composição/cliente/resiliência,46 controllers preparados,18 advice,2 infraestrutura MVC) e11 integrações (8 novas HTTP,3 contexto/negação). Identidade14 unitários (5 composição,5 perfil,4 emissão) e37 integrações (7 novas HTTP,13 Authorization Server,5 composição,9 credenciais,3 fundação/clientes). Os15 novos casos HTTP usam contexto Spring completo, MockMvc sem impressão de credenciais, RSA real, PostgreSQL/Testcontainers e HTTP real de integração via WireMock; AuthorizationServerIT continua exercitando transporte HTTP real. Fixtures@TestBean/TestComponent em src/test permitem somente /api/v1/_teste/contexto; a cadeia produtiva mantém deny-all e os controllers cadastrais permanecem fora do scan.

Comprovados401/403/503 e Problem Details/no-store/challenge, ausência de sessão/cookies de autenticação, Bearer exclusivo no header, múltiplos Authorization rejeitados, isolamento concorrente, claims sem sobrescrita por headers, consulta consecutiva e revogação confirmada, JWT inválido sem consulta, indisponibilidade real local e remota, obtenção de token e circuito aberto sem chamada remota. CsrfFilter e contratos OAuth2/internos preservados; metadados e logout implícitos bloqueados. Expectativas antigas de404 foram reforçadas para negação explícita401; preflight não autorizado agora401, ainda sem CORS. Não foram removidos cenários.

Correções durante validação: imports/overloads nas fixtures e promoção de config/web existentes do escopo test para runtime; atualização das expectativas de cadeia; isolamento do estado do circuito real entre métodos HTTP. O teste específico mantém e exercita os parâmetros produtivos de abertura. Comandos: test-compile nos dois serviços; test com seletores das classes acima; failsafe:integration-test/failsafe:verify com seletores das integrações acima; test-compile de integration-tests/pom.xml. Relatórios Surefire/Failsafe conferidos. Uma seleção inicial tinha nome inexistente de método; o cenário correto foi executado depois, sem contabilizar execução inexistente.

Actionlint, XML/YAML/JSON, shell/wrappers/workflow, Compose estático, schemas Kafka equivalentes, links/numeração e git diff --check aprovados. Mínimos monitorados:1312MiB de RAM disponível e5356MiB de swap livre. Nenhuma suíte completa, harness distribuído, Docker Build, Trivy ou Sonar executado nesta rodada. Não há cobertura global nova comparável ao baseline; aprovação integrada da M04.03 permanece pendente. Suítes completas e harness serão obrigatórios no encerramento do marco.


### Correção residual do12C — correlação HTTP

Run49804136347/job153443656435 em20b67d1:265 unitários aprovados e154 integrações de cadastro,3 falhas (CorrelatedLoggingIT), zero erros/ignorados. A credencial fictícia foi corretamente rejeitada pela cadeia Bearer antes do MVC. A fixture passa a assinar JWT descartável e usar JWKS/OAuth2/validação de sessão por WireMock; TestBean autoriza exclusivamente métodos e rotas de fixture após autenticação. Mantidas as assertions de correlação, propagação W3C, sanitização e resposta comprometida; acrescentada negação401/403 e verificação de privacidade das credenciais efetivas. Nenhuma mudança produtiva nem gate alterado. Compilação e execução do novo estado aguardam CI; demais etapas do run anterior não foram executadas.


### 12C.1 — cobertura da biblioteca de segurança

Execução ca7a567/run49810145824:656 testes (265+155 cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; quatro casos CorrelatedLoggingIT aprovados. Tentativa1 falhou no download Maven Wrapper em Docker; tentativa2 ambos Docker e Trivy aprovados, Sonar reprovado por gate, evidência do usuário:17,0% de duplicação de código novo. Refatoração mantém os testes existentes nos dois consumidores. CI instala JAR comum antes das suítes, mescla os arquivos jacoco.exec e produz relatório XML/HTML para as classes comuns, com existência do relatório obrigatória; módulo incluído no agregador Sonar. Sem alterações de limiares, testes ignorados ou exclusões. Não executado localmente; nova validação pendente.


### 12D — matriz RBAC e Method Security

Baseline aprovado: 413699b5e02226d9f2131a94f86b7c3686ee3197/run49821197051/job153503737611:656 testes (265+155 cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; biblioteca comum compilada, JaCoCo consolidou nove classes, Docker dos dois serviços, Trivy e Sonar Quality Gate PASSED. Evidência conferida diretamente pelo mentor nos logs. Percentual exato de duplicação após refatoração não consultado.

AdministracaoCadastralIT acrescenta quatro casos com contexto Spring completo, Postgres/Testcontainers, MockMvc sem impressão, RSA real e integração HTTP WireMock: gerente exercita todos os handlers preparados, ETag, idempotência com ator autenticado, Outbox e papel incompatível404; colaborador e anônimo percorrem a matriz inteira e não gravam; nova consulta de sessão negativa impede comando; acesso direto ao proxy sem autenticação, com role indevido, scope de serviço ou ator divergente é negado. Controllers e política candidata são ativados exclusivamente no contexto de teste. CadastralControllersTest preserva regressões de contrato/OpenAPI, agora atravessando a fachada protegida, e acrescenta erro AccessDeniedException403. Nenhuma alteração de gates. Execução das suítes/harness e gates no novo commit pendente, sem contagem antecipada.


### Correção de compilação do12D

Run49869624119/job153676020067 do commit1f244be: biblioteca comum e schemas aprovados; compilação do colaborador interrompida em PoliticaAdministrativa.java:26 por acesso privado a Builder.AuthorizedUrl.access. Testes do novo commit e gates seguintes não executados. Conferido o fonte oficial da versão efetiva Spring Security7.1.3 (https://github.com/spring-projects/spring-security/blob/7.1.3/web/src/main/java/org/springframework/security/web/access/intercept/RequestMatcherDelegatingAuthorizationManager.java): denyAll() é público e delega à mesma decisão negativa. Corrigida chamada para builder.anyRequest().denyAll() e removido import não utilizado. Sem alteração de política, testes, dependências ou gates. Revisão estática realizada; compilação prévia local indisponível (Maven/dependências ausentes e sem acesso ao Maven Central neste ambiente). Validação integral pendente no novo CI.


### 12E — titularidade e consulta própria

Baseline12D aprovado no commit0535c9b/run49871522096/job153682718783:661 testes, zero falhas/erros/ignorados e todos os gates aprovados. No12E, AdministracaoCadastralIT adiciona três métodos: titularidade de dois colaboradores e um gerente, headers/query forjados, tentativa de acesso alheio, inexistência/papel divergente, ausência/invalidez de token e revogação; cadastro inativo apesar de resposta remota positiva; chamadas diretas sem identidade JWT. Testes reutilizam PostgreSQL/Testcontainers, JWT RSA real, JWKS, sessão via WireMock, MockMvc sem impressão de credenciais. Consulta própria validada contra schema MeusDadosResponse. ContratoRestTest, slice e gerador Springdoc atualizados para doze operações e parâmetros vazios; contexto normal continua sem handlers. A expectativa anterior de403 para /me autenticado sem registro torna-se404 apenas na política candidata. Nenhum gate, teste de segurança ou dependência removido. Revisão estática: assinatura pública hasAnyRole conferida no fonte Spring Security7.1.3; sem compilação local. CI pendente.


### 12F — consolidação distribuída da autorização

fa8ffe8104113614d11e0fd33778855ca97941f6/run49875682756/job153697535801:664 testes (266 unitários+162 integrações cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; biblioteca comum, JaCoCo consolidado, Docker dos dois serviços, Trivy e Sonar Quality Gate PASSED. Logs conferidos diretamente pelo mentor.

12F amplia a jornada distribuída de bootstrap existente, preservando as duas execuções do harness e todas as assertions anteriores. AtivacaoFixture entrega access JWT emitido pelo núcleo real após ativação, autenticação e registro do cliente OAuth2, por arquivo efêmero 0600 em diretório 0700 do harness, sem imprimir token. ComunicacaoInternaFixture inicializa o cadastro em modo servlet, loopback e porta aleatória, sem registrar handlers de negócio; usa o provider real com JWKS da identidade, Client Credentials e sessão PostgreSQL autoritativa. Confere principal e titularidade pelo proxy real ConsultaPropria sob contexto de segurança de teste explicitamente limpo. Requisições HTTP reais nos dois serviços comprovam401 para Bearer ausente/inválido,403 para JWT válido enquanto negócios estão fechados e401 para o mesmo JWT após revogação commitada. Cadastro retorna503 quando cliente de serviço está bloqueado; verificações diretas existentes de indisponibilidade, reinício e recuperação permanecem. O harness confere marcador de sucesso, permissões do arquivo e ausência do JWT nos logs, e remove diretório temporário no finally. Sem novos endpoints, dependências, migrations, mudanças de gates ou aumento de processos concorrentes. A jornada HTTP completa de APIs publicadas permanece para M04.05/M04.06/M05. A compilação e execução deste incremento ainda dependem do CI; não houve compilação local.

A contagem de métodos do harness permanece dois; os novos cenários são assertions adicionais no segundo método existente, não casos independentes a somar. A política candidata com handlers importados continua testada nas suítes do cadastro; a jornada distribuída usa a política produtiva fechada. Não há alegação de GET /pessoas/me público200 neste incremento.
