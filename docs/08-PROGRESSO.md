# Portal do Colaborador — Progresso e continuidade

**Versão-alvo:** 1.0  
**Última atualização:** 2026-12-17\
**Repositório:** https://github.com/chmoreira12/portal-colaborador  
**Branch de referência:** `develop/m04-04` (base main 6b36d19)  
**Última aprovação integrada reportada pelo mentor:** 03d7ca3/run49945260226/job153947986643 SUCCESS (reexecução após HTTP429 Maven Central):667 testes, zero falhas/erros/ignorados, Docker/Trivy/JaCoCo/Sonar aprovados; 100% cobertura e 0% duplicação novas; Sonar reportou 13 riscos novos de dependências, sem reprovação do gate, a acompanhar.

**Histórico da execução parcial anterior, superado posteriormente por16032bc e pelo encerramento da M03.02:** `6bec67b`, run `49147972158`: 349 testes do colaborador-service aprovados; 10 testes unitários e 10 testes de integração do identidade-service aprovados, com 1 erro de integração (AdminClient com default.api.timeout.ms inferior a request.timeout.ms). Total de 369 testes aprovados. Sem aprovação integrada do Bloco06; M03.02 EM ANDAMENTO.

**Histórico remoto superado pela aprovação de d7dcda0:** `ea5042e`, run `49181561630`, tentativa1:410 testes aprovados, zero falhas/erros/ignorados; Docker Build dos dois serviços e Trivy aprovados; **SonarQube Quality Gate FAILED**. Não equivale à aprovação integrada da M03.03. Correção documentada no item111; reanálise posteriormente aprovada emd7dcda0/run49183866657.

**Execução remota anterior, superada por57538b2, reportada pelo mentor:** `efce412b7068e86c32c26c5cf5b0390e12a70ac6`, run `49544899620`, job `152543465292`:600 testes aprovados, zero falhas/erros/ignorados; Docker Build dos dois serviços e Trivy aprovados; **SonarQube Quality Gate FAILED**. Consulta somente leitura à API pública do Sonar confirmou duas issues `java:S4502`, nas configurações OAuth2. Isso não constitui aprovação integral da M04.02. Correção residual autorizada, sem iniciar M04.03.

**Aprovação integrada atual, reportada pelo mentor:**57538b2/workflow49672820889/job153001200972 SUCCESS;604 testes, Docker Build dos dois serviços, Trivy e Sonar PASSED; S4502 confirmadas. **M04.02 CONCLUÍDA; M04.03 EM ANDAMENTO**. Bloco12A concluído localmente;12B concluído localmente: composição JWT/sessão local e remota validada, sem novas rotas. Limite semanal exato não acessível ao agente.

## 1. Estado atual e próxima ação

| Item | Estado |
|---|---|
| Marco encerrado | M04.03 — segurança de usuário — CONCLUÍDO e integrado |
| Última tarefa concluída | 13A aprovado em 03d7ca3/run49945260226 |
| Tarefa desta sessão | 13B — catálogo de rotas candidatas, CI pendente |
| Próxima ação | Validar 13B no CI e implementar 13C; não registrar rotas produtivas até controles completos |
| Código e infraestrutura | V14/V15 preservadas; emissão/JWKS/validação interna protegidas, cliente HTTP e resiliência implementados |
| Última evidência remota | 03d7ca3/run49945260226/job153947986643 SUCCESS (reexecução após HTTP429 Maven Central):667 testes, zero falhas/erros/ignorados, Docker/Trivy/JaCoCo/Sonar aprovados; 100% cobertura e 0% duplicação novas; Sonar reportou 13 riscos novos de dependências, sem reprovação do gate, a acompanhar. |
| Última validação local própria | Bloco12C:168 testes focados (106+11 cadastro,14+37 identidade), zero falhas/erros/ignorados; harness compilado, execução distribuída/suítes completas não executadas nesta rodada |
| Sonar — baseline M01 | A/A/A, 563 ncloc, 89,8% cobertura, 0% duplicação, zero problemas/hotspots; 4 riscos de dependências/B; não medido novamente nesta sessão |
| Encerramento M02.01 | Critérios de modelagem/persistência conferidos; evidências remotas aprovadas pelo mentor; sem aceite funcional de serviços/APIs |


### Critérios de encerramento conferidos — roadmap §4

| Critério aplicável | Evidência preservada |
|---|---|
| Ambiente e versões compatíveis, Wrapper/BOM e configuração externa | M01.01/193e67b, M01.02/60e9977; versões fixadas e confirmações efetivas posteriores |
| Backend inicial compila/inicia com dependências reais | colaborador-service com PostgreSQL real/Testcontainers; histórico M01.02/M01.04 e 32 testes finais aprovados |
| Infraestrutura local e isolamento dos bancos | PostgreSQL, Kafka/tópicos, Redis e Mailpit entregues em M01.03; isolamento/persistência confirmados pelo usuário em 956caa6 |
| Configuração técnica do serviço | M01.04 concluída em a7d4414: profiles, DataSource/Hikari, Flyway/Hibernate, UTC/UUID documental, erros/logs e Actuator restrito |
| Dockerfile e smoke | Histórico de e9bf1d1: build, startup PostgreSQL/health, loopback, UID/GID 10001, encerramento gracioso, runtime sem ferramentas de compilação; AMD64 efetivamente testado |
| CI real, cobertura e segurança avaliadas | Run final f92b864 aprovado, JaCoCo, Trivy, OIDC, Quality Gate e escopo Sonar confirmados; quatro riscos triados explicitamente |
| Nenhum endpoint de negócio desprotegido | Fundação M01 sem endpoints de negócio; na M02.05 controllers preparados fora do component scan e importados somente em testes. Regressão de não exposição escrita, aguardando CI |

Migrações reais de domínio, mapeamento/persistência UUID e testes concorrentes
não foram executados na M01: pertencem à M02 por decisão já registrada. Na M01
foram validados contexto PostgreSQL e configuração Flyway/Hibernate, sem migrações
artificiais. identidade-service é condicional à necessidade da fundação no
roadmap; sua implementação continua no incremento correspondente. Gateway e
frontend não foram antecipados. Não há critério aplicável de encerramento do
roadmap sem evidência identificada nesta revisão; isso não declara tecnologias
planejadas, deploy ou controles remotos não verificados como implementados.

### Encerramento M02.01 — critérios conferidos do roadmap §5

| Critério M02.01 | Evidência aprovada pelo mentor |
|---|---|
| Modelo Setor/Pessoa, papéis na mesma tabela, sem herança artificial | ADR-014 registrado antes do código; Setor em 0b478b1, Pessoa em 1313dd6 |
| UUID, criação UTC, versões cadastral e de integração independentes | Entidades e testes de persistência aprovados; versão de integração inicia em 1, sem fluxo antecipado de incremento |
| Unicidade global, constraints, índice FK e referências internas | V1/V2 e persistência PostgreSQL real; quatro disputas concorrentes de unicidade aprovadas em 26740ba |
| Controle otimista e transações independentes | Corrida de atualização de Pessoa aprovada; um commit e uma rejeição, releitura em nova transação |
| Migrations SQL e evolução com dados | V1/V2 aplicadas; evolução V1→V2 em schema isolado preservando setor comprovada |
| Regressão e gates | Run 48619483091 na primeira tentativa, 55 testes sem falhas/erros/ignorados, Trivy e Quality Gate aprovados |

Não há critério de modelagem/persistência da M02.01 sem evidência reportada
suficiente nesta revisão. A conclusão não encerra M02 nem entrega services,
repositories de negócio, DTOs, endpoints ou aceite funcional dos cadastros.
Validação semântica de CPF/e-mail, telefone local, setor ativo, Outbox/Saga e
incremento da versão de integração pertencem aos incrementos previstos.

### Metodologia vigente — conclusão e publicação com autonomia dentro do escopo

Diretrizes anteriores que exigiam uma implementação por instrução ou autorização
entre atividades já incluídas no mesmo escopo foram substituídas em AGENTS nesta
sessão. Registros históricos permanecem como evidência da metodologia da época.
O mentor pode autorizar blocos de atividades relacionadas ou marcos completos;
o Codex planeja execução, dependências, validação e commits lógicos e prossegue
sem confirmações intermediárias desnecessárias. Resolve decisões ordinárias e
correções do escopo; diante de impedimentos reais, continua atividades independentes
seguras e solicita intervenção somente quando indispensável.

Cada implementação recebe item individual no roteiro, em ordem cronológica e no
formato Revisar/Por quê/Onde, informando o quê, por quê, como, conceitos e arquivos/
classes/métodos reais e commit quando confirmado. Não transformar o roteiro em
apostila; o aprofundamento principal ocorre após a publicação com código e Git.
Planejar commits coerentes com código/testes/docs, preferencialmente compiláveis
isoladamente. Commits locais somente com autorização expressa; quando concedida,
executá-los nos limites planejados sem nova confirmação. Sem ela, apresentar
limites e comandos ao usuário. Não confundir commit feito com commit aprovado
no CI; push/deploy/operações destrutivas exigem autorização aplicável.
Builds, testes pesados e scans continuam no GitHub Actions. Não reduzir testes,
cobertura, segurança ou gates para acelerar; localmente, revisão e verificações
leves. Esta alteração permite organizar o trabalho, sem autorizar novas funções
ou commits/push nesta sessão.

### Bloco 03 — escopo e continuidade

Sete incrementos autorizados: autonomia permanente; encerramento M02.03;
schema Kafka; persistência Outbox; idempotência; orquestração; atomicidade e
concorrência. Commits lógicos incluem código/testes/docs correspondentes, sem
push. Hashes anteriores confirmados nos registros seguintes do roteiro 65–71.
Base integrada aprovada: 30685ef/run 48912978570 (226 testes e gates, mentor).
Nova implementação aguarda compilação, testes e gates no GitHub Actions.
Autonomia de add/commit é permanente, respeitando sandbox; não inclui push ou
ampliação de escopo. M02.04 permanece em andamento; M02.05 não autorizada.

Permanecem as pendências não bloqueantes previamente triadas de JAXB,
HdrHistogram, Logback e Commons Codec, limites de análise YAML/cache/rede,
revisão futura de BOM/digests/glibc e ausência de execução própria Windows/ARM64.
Restrição de gravação de cache em PRs está implementada/revisada, sem evidência
remota específica; proteção remota de branch não foi configurada/verificada
nesta sessão e não é declarada entregue. Não há supressões novas nem redução
dos gates HIGH/CRITICAL. Detalhes e origem das evidências na seção 7.

## 2. Inventário documental

| Documento | Estado nesta revisão |
|---|---|
| `AGENTS.md` | Nova metodologia: blocos autorizados, autonomia ordinária, estudo posterior à publicação, commits lógicos, CI e roteiro individual preservados |
| `01-VISAO-GERAL.md` | Versionado; escopo e finalidade |
| `02-REQUISITOS.md` | Versionado; RF-001 a RF-021 |
| `03-ARQUITETURA.md` | Modelo/MapStruct preservados; §6.5 registra decisão autorizada de mutações, versão e protocolo de bloqueio |
| `04-SEGURANCA.md` | Versionado; mecanismos de segurança e consistência |
| `05-CONTRATOS.md` | Contratos de consulta preservados; pré-condição interna de versão/PUT e associação HTTP futura documentadas |
| `06-TESTES.md` | Versionado; estratégia e critérios de qualidade |
| `07-ROADMAP.md` | Versionado; marcos M00 a M12 |
| `08-PROGRESSO.md` | Aprovação 02dc41f/139 testes, metodologia 9a71de91 e três atividades implementadas/aguardando CI |
| `09-OPERACAO.md` | Versionado em `7c53158` |
| `10-ROTEIRO.md` | Item 53 confirmado em 9a71de91; itens 54–56 registram individualmente atualização, situação e concorrência |
| `docs/adr/` | ADR-016/017 com aprovação integrada; ADR-018 registra Outbox, reserva atômica, canonicalização, retenção e composição |
| `docs/contracts/` | JSON Schema Kafka v1 de cadastro versionado com perfil produtor estrito; OpenAPI permanece pendente |

A existência dos documentos não comprova a execução das respectivas funcionalidades. Em M00.05, foram verificadas a árvore remota completa, as decisões normativas e os ADRs em `4febb55`, bem como a correspondência com a saída dos comandos Git locais fornecida pelo usuário. A decisão atual de concorrência autorizada pelo mentor consta no ADR-016; não redefine outros contratos ou decisões arquiteturais.

## 3. Estado verificável de implementação

Em M00.02 (2026-11-28), os caminhos esperados de build retornaram HTTP 404. Em M00.05 (2026-11-29), a árvore remota recursiva de `4febb55` foi consultada integralmente (sem truncamento) e comparada com `git ls-files` fornecido pelo usuário. Ambos apresentam os mesmos 25 arquivos versionados: `.gitignore`, AGENTS, nove documentos numerados, treze ADRs e seu índice. Não existe código de aplicação versionado nesse snapshot.

| Componente / arquivo esperado | Estado |
|---|---|
| `pom-sonar.xml` | Versionado em f92b864; agregador exclusivo de análise, módulo independente e escopo remoto aprovado |
| `colaborador-service/pom.xml` | MapStruct 1.6.3 adicionado, processor somente no Compiler Plugin herdado; JDBC/OTel e demais dependências preservados |
| `identidade-service/pom.xml` | Ausente; projeto backend a iniciar |
| `api-gateway/pom.xml` | Ausente; Gateway a iniciar |
| `frontend/package.json` | Ausente; SPA a iniciar |
| `compose.yml` | Infraestrutura local completa até Mailpit em `bbd18d5`; inalterado nesta entrega |
| `infrastructure/docker/kafka/init/01-create-topics.sh` | Concluído e versionado em `b965388`; criação idempotente validada |
| `.env.example` | Placeholders Redis versionados em `fe36cc9`; inalterado nesta entrega |
| `infrastructure/docker/postgres/init/01-create-databases.sh` | Versionado em `956caa6`; validações históricas registradas na seção 7 |
| `README.md` | Atualizado com o bloco de mutações e concorrência; evidências aprovadas distinguidas do CI pendente |
| `docs/08-PROGRESSO.md` | Histórico preservado; aprovação 02dc41f, metodologia 9a71de91 e três atividades do bloco registradas |
| `.github/workflows/colaborador-ci.yml` | Cache Maven/BuildKit, integridade e Sonar agregado em f92b864 aprovados; inalterado no fechamento |
| `colaborador-service/Dockerfile` | Glibc nos dois stages e unzip só no build, digests preservados; execução remota aprovada, inalterado no fechamento |
| `colaborador-service/.dockerignore` | Versionado em e9bf1d1; inalterado nesta entrega |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java` | Logs seguros e traceId real versionados em eb98075; inalterado nesta entrega |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandlerTest.java` | Simplificação em 7216f02; 18 testes preservados integralmente nesta entrega |
| `colaborador-service/src/main/resources/application*.yml` | Versionados em a7d4414; inalterados nesta entrega |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/CorrelatedLoggingIT.java` | Versionado em eb98075; três testes preservados integralmente |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java` | 171 testes anteriores preservados; suites de PessoaRepository/PessoaDomain/PessoaServiceConcurrency adicionadas, execução pendente |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/repository/SetorRepository.java` | Métodos existentes preservados; findByIdForUpdate com JPQL/lock de escrita somente para mutações |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/entity/` | Setor delega as mesmas três normalizações extraídas; mapeamento JPA/invariantes preservados |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/dto/` | Records anteriores preservados; novo SetorFiltro normalizado com @Size(150) |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/mapper/SetorMapper.java` | Geração/compilação e testes aprovados em bb330bd, inalterado |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorService.java` | Domínio de setores aprovado integrado em f26581f, com bloqueio/versionamento e tradução específica |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/common/dto/PageResponse.java` | Record com apenas items/page/size/totalElements/totalPages, lista copiada |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/specification/SetorSpecification.java` | Criteria AND, LIKE literal com escape ! e filtros opcionais |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorPaginacao.java` | Política interna 0/20, allowlist, limites e desempate; não interpreta HTTP |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/exception/SiglaDuplicadaException.java` | Mensagem pública fixa e segura; associação HTTP 409/SIGLA_DUPLICADA apenas planejada |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/normalizacao/NormalizacaoSetor.java` | Três funções puras extraídas sem mudança de comportamento |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/` | Unitários de setores aprovados; unitários de normalização/DTOs/Mapper/Service de pessoas adicionados, sem contexto/banco |
| `colaborador-service/src/main/resources/db/migration/V1__criar_setores.sql` | Aplicação aprovada em 0b478b1; conteúdo integralmente preservado |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/entity/` | Pessoa/PapelPessoa/SituacaoPessoa aprovados em 1313dd6; inalterados |
| `colaborador-service/src/main/resources/db/migration/V2__criar_pessoas.sql` | Aplicação aprovada em 1313dd6; conteúdo integralmente preservado |
| `colaborador-service/src/test/resources/application-test.yml` | Versionado em `cb0fef4`, somente no classpath de testes; inalterado nesta entrega |
| `docs/09-OPERACAO.md` | Versionado (`7c53158`) |

A M02.01 contém a base de persistência de Setor e Pessoa, sem aceite funcional
dos RFs: não há endpoints. Cadastro, Repository/DTOs/Mapper estão aprovados;
consultas internas RF-002 foram aprovadas em 02dc41f. Setor/Pessoa
e V1/V2, concorrência e evolução V1→V2 têm evidência aprovada em 26740ba.
M02.01 concluída; M02.02 contém cadastro e consultas/filtros/paginação aprovados,
com atualização/situação e testes concorrentes aprovados em f26581f. M02.03 aprovada em 30685ef. M02.04 implementada neste Bloco 03, aguardando CI.
Cobertura de 89,8% permanece baseline da M01, sem nova medição nesta sessão.
Nenhuma credencial real foi incluída e arquivos .env não foram inspecionados.
Resultados históricos de ambiente e testes permanecem na seção 7.

## 4. Controle dos marcos

Estados: **PENDENTE**, **EM ANDAMENTO**, **BLOQUEADO**, **CONCLUÍDO**. Conclusão exige evidência e critérios do roadmap e de `06-TESTES.md`. Uma tarefa parcialmente implementada permanece em andamento; não confundir planejamento com entrega.

| Marco | Entrega | Estado |
|---|---|---|
| M00 | Base documental e prontidão | CONCLUÍDO — fechamento confirmado em `e04f574` |
| M01 | Fundação técnica e CI inicial | CONCLUÍDO — fechamento 7a1ef2f/run 48601196280 aprovado pelo mentor |
| M02 | Núcleo cadastral, setores, pessoas e Outbox | EM ANDAMENTO — M02.01 concluída; M02.02 iniciada por SetorRepository |
| M03 | Kafka, identidade, convite e primeiro gerente | PENDENTE |
| M04 | Autenticação, sessão, autorização e Gateway | PENDENTE |
| M05 | Fluxos administrativos e consulta própria integrados | PENDENTE |
| M06 | Redis: cache e proteção distribuída | PENDENTE |
| M07 | Ciclo de credenciais e alterações sensíveis distribuídas | PENDENTE |
| M08 | Frontend Angular integrado | PENDENTE |
| M09 | Operabilidade, desempenho e qualidade de release | PENDENTE |
| M10 | Kubernetes local e Helm | PENDENTE |
| M11 | Infraestrutura AWS e entrega contínua em homologação | PENDENTE |
| M12 | Produção AWS, verificação e portfólio 1.0 | PENDENTE |

### Tarefas de M00

| Tarefa | Estado | Evidência / próximo resultado |
|---|---|---|
| M00.01 | CONCLUÍDO | AGENTS e 01–07 na main; commits na seção 7 |
| M00.02 | CONCLUÍDO | `36fc905` confirmado na main |
| M00.03 | CONCLUÍDO | `7c53158` confirmado na main |
| M00.04 | CONCLUÍDO | `4febb55` confirmado na main; 13 ADRs e índice presentes |
| M00.05 | CONCLUÍDO | Revisão aprovada e fechamento confirmado em `e04f574` |

### Tarefas de M01

| Tarefa | Estado | Evidência / próximo resultado |
|---|---|---|
| M01.01 | CONCLUÍDO | `193e67b` confirmado localmente; ambiente e versões-base registrados |
| M01.02 | CONCLUÍDO | `60e9977` — fundação, documentação e metodologia incremental versionadas |
| M01.03 | CONCLUÍDO | Infraestrutura local entregue; encerramento com Mailpit em `bbd18d5` |
| M01.04 | CONCLUÍDO | a7d4414, revisão confirmada; migrações reais na M02 |
| M01.05 | CONCLUÍDO | f92b864/run 48462707917 aprovado; escopo Sonar, S6506, cobertura/gates confirmados, riscos não bloqueantes registrados |

### Tarefas de M02

| Tarefa | Estado | Evidência / próximo resultado |
|---|---|---|
| M02.01 | CONCLUÍDO | Técnica aprovada em 26740ba; fechamento 1e1d31c/run 48622914447 aprovado conforme mentor |
| M02.02 | CONCLUÍDO | Aprovação integrada f26581f/run 48847502838: 171 testes e todos os gates; sem aceite de endpoints/autorização |
| M02.03 | CONCLUÍDO | 30685ef/run 48912978570: 226 testes/gates aprovados, protocolo de vínculo real validado |
| M02.04 | CONCLUÍDO | 9bfcab5/run 48920754891 tentativa 2: 254 testes/gates aprovados conforme mentor |
| M02.05 | EM ANDAMENTO | Bloco 04: contratos e controllers isolados, sem exposição produtiva; CI pendente |

Demonstrações D1 a D5 do roadmap: todas pendentes. Nenhum percentual de código concluído é atribuído sem evidência.

## 5. Decisões vigentes e pontos de atenção

Esta seção é um índice para retomada, não uma nova especificação. Em caso de dúvida, consultar documentos normativos completos. Consultar também o [índice dos ADRs](adr/README.md) para justificativas e alternativas.

| Assunto | Fonte oficial |
|---|---|
| Escopo de setores, pessoas e identidade; apenas GERENTE e COLABORADOR | `01-VISAO-GERAL.md`, `02-REQUISITOS.md` |
| Setor e Pessoa, mesma tabela para os dois papéis e unicidade global, sem herança artificial | `03-ARQUITETURA.md` §6.4, ADR-014; persistência/concorrência/evolução aprovadas em 26740ba |
| Java 21, Spring Boot 4.1.3, Maven Wrapper 3.9.12; microsserviços independentes, PostgreSQL por domínio, Flyway e package by feature | `03-ARQUITETURA.md` |
| Kafka, Outbox/Inbox, polling, snapshots, versões, idempotência, retry/DLT | `03-ARQUITETURA.md`, `05-CONTRATOS.md` |
| JWT RS256, refresh opaco rotativo, BCrypt, sessões PostgreSQL, OAuth2 Client Credentials, fail closed, saga e proteção do último gerente | `04-SEGURANCA.md`, `05-CONTRATOS.md` |
| Redis para cache cadastral e rate limiting, não fonte de verdade de segurança | `03-ARQUITETURA.md`, `04-SEGURANCA.md` |
| REST v1, UUID, Problem Details, ETag/If-Match e idempotência | `05-CONTRATOS.md` |
| Angular, TypeScript, Angular Material, RxJS, Nginx | `03-ARQUITETURA.md`, `04-SEGURANCA.md` |
| Testes JUnit Jupiter, Mockito, Testcontainers, WireMock, Vitest, Playwright, k6; qualidade JaCoCo, SonarQube Cloud e Trivy | `06-TESTES.md` |
| Docker, GitHub Actions, Kubernetes/Helm, observabilidade, Terraform e AWS (EKS, ECR, RDS, MSK, ElastiCache, SES e serviços auxiliares) | `03-ARQUITETURA.md`, `04-SEGURANCA.md`, `07-ROADMAP.md`; detalhamento em `09-OPERACAO.md` versionado |
| Mentoria, autonomia técnica e controle de execução pelo usuário | `AGENTS.md`, `07-ROADMAP.md` |

Pendências previstas, não defeitos de implementação comprovados:

- Versões-base, Wrapper, Maven Central, Testcontainers e build integrado com PostgreSQL 18.7 validados em M01.02 (registro na seção 7). Validar infraestrutura persistente local em M01.03/M01.04 e dependências adicionais nos incrementos correspondentes; não alterar stack silenciosamente.
- Configurar IntelliJ com Project SDK e Maven runner JDK 21 (ainda pendente de verificação). JAVA_HOME e PATH configurados no ~/.bashrc do usuário e validados no terminal em 2026-11-30. Java 25 permanece instalado. A alternativa /usr/bin/java foi selecionada para Java 21; /usr/bin/javac ainda apontava para Java 25 na última inspeção desse link, mas os executáveis efetivamente usados pelo Bash e pelo Maven Wrapper são do JDK 21.
- Dimensionar laboratório para 8 CPUs lógicas e 7,124 GiB de memória reportada pelo Docker, iniciar apenas serviços necessários e medir consumo. Não remover contêineres ou imagens de outros projetos.
- Versionar OpenAPI e JSON Schema antes do código consumidor/produtor correspondente, conforme contratos e roadmap.
- Validar parâmetros de segurança, retenção, carga e desempenho com evidências em ambiente adequado; valores documentados não são capacidade medida.
- Confirmar disponibilidade e configuração de serviços CI/qualidade, limites de planos e ferramentas locais no momento apropriado.
- Avaliar custos, quotas, região e orçamento AWS e obter autorização explícita antes de provisionamento; não confundir release local com produção.

### 5.1. M01.01 — Versões-base e gerenciamento de dependências

| Componente | Versão selecionada / estratégia |
|---|---|
| Java | 21 LTS; JDK local observado 21.0.13.1; compilação para Java 21 |
| Spring Boot | 4.1.3; `spring-boot-starter-parent` / BOM `spring-boot-dependencies` |
| Spring Cloud | 2025.1.5 (Oakwood); `spring-cloud-dependencies` quando necessário |
| Maven | Wrapper fixado em 3.9.12, versão estável já disponível localmente; não depender do Maven global |
| Spring Framework | Gerenciado pelo Boot; requisitos oficiais indicam 7.0.11 ou superior |
| Hibernate, JPA, driver PostgreSQL, Flyway, JUnit, Mockito, Testcontainers | Usar gerenciamento do Boot quando disponível; verificar versões resolvidas, starters e módulos antes de uso; não sobrescrever BOM sem justificativa |

Decisão de 2026-11-29 (horário local): Boot 4.1.3 e Cloud 2025.1.5 publicados em 2026-11-20. Compatibilidade oficial do Cloud com Boot 4.0.x e 4.1.x; Boot 4.1.3 aceita Java 17 a 27 e Maven 3.6.3 ou superior. Boot 4.2.0 foi lançado em 2026-11-19 com Cloud 2026.0.0 na mesma janela; preferir a linha 4.1 com atualizações corretivas e maior maturação, não alegar predominância de mercado de uma versão pontual. A escolha permanece no escopo do ADR-002. Revisar correções de segurança e suporte antes de incorporar componentes e promover releases. Sem preview, RC ou snapshot para dependências externas. Maven 3.9.12 é baseline reproduzível, não afirmação de última versão existente.

Fontes oficiais consultadas em M01.01:

- https://spring.io/blog/2026/11/20/spring-boot-4-1-3-available-now/
- https://spring.io/blog/2026/11/20/spring-cloud-2025-1-5-has-been-released/
- https://docs.spring.io/spring-boot/4.1/system-requirements.html
- https://docs.spring.io/spring-boot/4.1/reference/using/build-systems.html
- https://spring.io/blog/2026/11/19/spring-boot-4-2-0-available-now/
- https://spring.io/blog/2026/11/20/spring-cloud-2026-0-0-has-been-released/
- https://maven.apache.org/docs/3.9.12/release-notes.html

## 6. Validações e evidências

| Verificação | Resultado histórico até M01.01 |
|---|---|
| Consulta ao histórico de commits remoto | 11 commits identificados em M00.02; `36fc905`, `7c53158` e `4febb55` confirmados posteriormente, 15 commits documentais conhecidos, incluindo `e04f574` |
| Releitura de roadmap e AGENTS | Concluída em M00.02; M00.03 e M00.04 identificadas no roadmap |
| Consulta a caminhos esperados de build e documentação pendente | Concluída em M00.02; inventário histórico na seção 3 |
| Revisão documental de M00.04 | AGENTS e 01–09 consultados no commit `7c53158`; 13 ADRs e índice preparados, referências normativas conferidas; sem execução de código/infraestrutura |
| Revisão documental de M00.03 | Consultados documentos 03–08; elaborado 09 e atualização de progresso; referências oficiais AWS, Terraform e GitHub verificadas; nenhuma execução de infraestrutura |
| Revisão de prontidão M00.05 | Árvore remota recursiva em `4febb55` sem truncamento, 25 arquivos versionados; comparação das decisões de arquitetura, segurança, contratos, testes, roadmap, operação e 13 ADRs; nenhum conflito crítico identificado para iniciar M01 |
| Estado local fornecido pelo usuário (2026-11-29) | `git status --short --branch`: `## main...origin/main`, sem alterações reportadas; `git rev-parse HEAD`: `4febb55ae776d8d51414949ba11996646b706ef6`; `git ls-files`: mesmos 25 caminhos da árvore remota |
| Limites da revisão | Comandos locais executados pelo usuário; não houve acesso direto à máquina, inspeção de arquivos ignorados nem validação de ferramentas instaladas naquela revisão. O snapshot precedia o fechamento; novas verificações abaixo |
| Git em M01.01 | `git status --short --branch`: `## main...origin/main`; HEAD local `e04f5742c5db25d458118cd8b7a00b2a492d298f`; commit confirmado remotamente |
| Ambiente local (saída do usuário) | Ubuntu 26.04 LTS, amd64; Git 2.53.0; Maven 3.9.12; Docker Engine client/server 29.6.2, Compose 5.3.1; `docker info` respondeu com sucesso, 8 CPUs e 7,124 GiB RAM, 6 contêineres parados, 7 imagens |
| Seleção JDK | Java 25.0.5.1 inicialmente padrão; JDK 21 já instalado em `/usr/lib/jvm/java-21-openjdk-amd64`. Usuário ajustou `JAVA_HOME` e `PATH` na sessão atual, sem alteração global |
| Validação Java | `java -version` e `javac -version`: 21.0.13.1; `mvn -version`: Maven 3.9.12 executando Java 21.0.13.1 no JDK 21 |
| Compatibilidade Spring/Maven | Documentação oficial conferida; versões-base e fontes na seção 5.1. Não houve download/teste de resolução das dependências do projeto |
| Compilação, testes unitários/integração/E2E | Não executados; ainda não há aplicação; Docker info não comprova pull/run de contêineres de teste |
| CI, cobertura, análise de vulnerabilidades, Kubernetes e AWS | Não executados nem confirmados |

Não registrar testes como aprovados ou coberturas estimadas. A tabela preserva as evidências anteriores ao código. M00.05 concluída; M01.01 confirmada em `193e67b`. A validação posterior de build, Wrapper, dependências efetivas, inicialização e teste integrado da M01.02 está registrada na seção 7.

## 7. Histórico de avanços

Histórico inicial reconstruído a partir dos commits remotos efetivamente consultados, em ordem cronológica. Datas em UTC; hashes abreviados referenciam commits reais do repositório.

| Data UTC | Commit | Entrega registrada |
|---|---|---|
| 2026-11-20 | `851e319` | `docs: add initial codex instructions and gitignore` |
| 2026-11-20 | `ab35fe9` | `docs: add project overview` |
| 2026-11-23 | `6188458` | `docs: add portal functional requirements` |
| 2026-11-23 | `2e69782` | `docs: align requirements filename with documentation structure` |
| 2026-11-24 | `9fe5ff2` | `docs: define system architecture` |
| 2026-11-28 | `c8dcb21` | `docs: define security architecture` |
| 2026-11-28 | `d6ee417` | `docs: align architecture with frontend Redis and AWS` |
| 2026-11-28 | `8c5bcc0` | `docs: update agent instructions and development workflow` |
| 2026-11-28 | `686cd6c` | `docs: define REST and Kafka integration contracts` |
| 2026-11-28 | `1c9a7285` | `docs: define testing and quality strategy` |
| 2026-11-28 | `986996e` | `docs: define implementation roadmap` |
| 2026-11-28 | `36fc905` | `docs: establish project progress tracking` |
| 2026-11-28 | `7c53158` | `docs: define infrastructure and operational strategy` |
| 2026-11-29 | `4febb55` | `docs: consolidate architecture decision records` |
| 2026-11-30 | `e04f574` | `docs: finalize architecture planning and project readiness` (commit UTC; fechamento em 29/11 no horário local) |
| 2026-11-30 (UTC; 29/11 local) | `193e67b` | `docs: define development environment and dependency versions` — conclusão da M01.01 confirmada |
| 2026-12-01 (UTC; 30/11 local) | `60e9977` | `build: initialize colaborador service` — conclusão da M01.02 confirmada localmente |
| 2026-12-02 | `956caa6` | `infra: configure local PostgreSQL environment` — etapa PostgreSQL concluída e versionada |
| 2026-12-04 | `98a8766` | `docs: refine development and mentoring methodology` |
| 2026-12-04 | `92947e7` | `infra: configure Kafka with KRaft` |
| 2026-12-04 | `b965388` | `infra: automate Kafka topic provisioning` — tópicos concluídos e versionados |
| 2026-12-04 | `fe36cc9` | `infra: configure Redis for caching and rate limiting` — Redis concluído e versionado |
| 2026-12-06 | `bbd18d5` | `infra: configure local Mailpit environment` — Mailpit versionado e M01.03 encerrada |
| 2026-12-06 | `cb0fef4` | `config: organize Spring profiles by environment` — profiles concluídos e versionados |
| 2026-12-06 | `0445c30` | `config: configure PostgreSQL datasource for development` — DataSource concluído e versionado |
| 2026-12-06 | `0e10e5f` | `config: configure HikariCP connection pool` — pool concluído e versionado |
| 2026-12-06 | `052d04a` | `config: consolidate Flyway and Hibernate settings` — consolidação concluída e versionada |
| 2026-12-07 | `ded73bb` | `config: standardize timestamps in UTC` — padronização UTC concluída e versionada |
| 2026-12-07 | `ab13740` | `docs: establish chronological technical review guide` — roteiro incorporado e versionado |
| 2026-12-07 | `4809e25` | `docs: standardize UUID generation strategy` — estratégia versionada e revisada conforme confirmação do usuário |

O commit da própria atualização deve ser registrado após sua confirmação, na próxima atualização apropriada, sem inventar hash ou gerar commits apenas para referenciar a si mesmo.

### 2026-11-29 — M01.02 — Inicialização do colaborador-service

- Estado: EM ANDAMENTO — implementação e validações concluídas; aguardando revisão do mentor antes do fechamento e versionamento. Nenhum commit/push executado.
- Estado inicial verificado: branch `main`, HEAD `193e67b0e0036efa4d1e09691a2efb0cf842e8a5`, árvore de trabalho limpa. Esse commit (`docs: define development environment and dependency versions`, 2026-11-29 21:24:03 -03:00) confirma M01.01. A referência remota anterior foi preservada; não houve consulta remota do Git nesta sessão.
- Fontes consultadas: AGENTS, requisitos transversais, arquitetura, segurança, contratos, testes, roadmap, operação e ADR-001/002/010. Inspeção confirmou ausência de código/testes antes deste incremento. RF-001 a RF-021 continuam sem implementação.
- Base: projeto gerado pelo Spring Initializr oficial (`https://start.spring.io/starter.zip`), metadata consultada em `https://start.spring.io/metadata/client`; parent confirmado no Maven Central. Mantidos os starters e coordenadas atuais gerados para Boot 4.1.3, sem dependências legadas ou overrides de BOM.
- Arquivos criados: `.editorconfig`, `README.md`, `colaborador-service/pom.xml`, `colaborador-service/mvnw` (permissão 0755), `colaborador-service/mvnw.cmd`, `colaborador-service/.mvn/wrapper/maven-wrapper.properties`, classe `ColaboradorServiceApplication`, `src/main/resources/application.yml` e `ColaboradorServiceApplicationIT` no pacote-base `br.com.portalcolaborador.colaborador`. Documento alterado: este progresso. `.gitignore` existente já ignora `target/` e configurações locais; permaneceu inalterado.
- Build: aplicação Maven independente, `br.com.portalcolaborador:colaborador-service:0.0.1-SNAPSHOT`, packaging `jar`, Java 21, `spring-boot-starter-parent:4.1.3`. Wrapper oficial 3.3.4 no modo `only-script`, distribuição Maven fixada em 3.9.12; não requer JAR do wrapper. Sem Cloud BOM antes de haver dependências Cloud.
- Configuração: `spring.application.name=colaborador-service`, Hibernate `ddl-auto=validate`, `open-in-view=false`, Flyway habilitado. Conexão externa pelas variáveis padrão `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`, sem valores de credenciais versionados. Servidor em loopback `127.0.0.1` por padrão; HTTP Actuator somente health, sem detalhes/componentes; JMX sem endpoints expostos.
- Teste: `@SpringBootTest`, `@Testcontainers`, `@Container` e `@ServiceConnection` com `postgres:18.7`; exige EntityManagerFactory e Flyway reais e valida conexão JDBC, `select 1` e versão 18.7. Sem H2, entidades, migrações artificiais ou desativação de JPA/Flyway. Surefire inclui somente `*Test`, exclui `*IT`; Failsafe inclui somente `*IT`, ligado a `integration-test` e `verify`, com falha se não encontrar testes. Não existe teste unitário artificial nesta fundação.
- Versões efetivamente resolvidas por `./mvnw -B dependency:tree` (BUILD SUCCESS):

| Componente / coordenada | Versão |
|---|---|
| Spring Boot e starters de produção/teste | 4.1.3 |
| Spring Framework | 7.0.11 |
| Spring Data JPA | 4.1.3 |
| Hibernate ORM (`org.hibernate.orm:hibernate-core`) | 7.4.15.Final |
| Hibernate Validator | 9.1.6.Final |
| PostgreSQL JDBC (`org.postgresql:postgresql`) | 42.7.14 |
| Flyway core e `org.flywaydb:flyway-database-postgresql` | 12.4.0 |
| HikariCP | 7.0.2 |
| JUnit Jupiter / Platform | 6.0.3 |
| Mockito | 5.23.0 |
| AssertJ | 3.27.7 |
| `org.testcontainers:testcontainers-junit-jupiter` e `testcontainers-postgresql` | 2.0.5 |
| Maven Surefire / Failsafe (gerenciados pelo parent) | 3.5.6 |

- Starters de teste oficiais adicionados (escopo test): `spring-boot-starter-actuator-test`, `spring-boot-starter-data-jpa-test`, `spring-boot-starter-flyway-test`, `spring-boot-starter-validation-test`, `spring-boot-starter-webmvc-test`; `spring-boot-starter-test` vem transitivamente. Adicionado `spring-boot-testcontainers`; módulos Testcontainers usam os novos artifactIds com prefixo `testcontainers-`.
- Ambiente: comandos Maven com `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` e `PATH="$JAVA_HOME/bin:$PATH"`. `./mvnw -version` confirmou Maven 3.9.12 e Java Ubuntu 21.0.13.1 nesse caminho. Docker cliente/servidor 29.6.2, API 1.55 acessível fora do sandbox.
- Limitações observadas: sandbox sem DNS externo, sem acesso ao socket Docker e sem escrita no cache Maven; execuções necessárias foram repetidas com permissão fora do sandbox. Download inicial do Wrapper lento, mas concluído; download diagnóstico separado via curl expirou em 90 segundos, sem ser usado pelo build. A imagem PostgreSQL foi baixada e o teste integrado passou; o download inicial foi a maior parte do tempo de build. Nenhum teste foi ignorado para obter sucesso.
- `./mvnw -B clean verify`: **BUILD SUCCESS**, duração 11min18s, término em 2026-11-29 21:49:13 -03:00. Compilação Java 21, JAR executável e integração aprovados. Surefire 3.5.6 executou a fase `test` sem testes unitários; Failsafe 3.5.6 executou `ColaboradorServiceApplicationIT` em `integration-test` e concluiu `verify`. `target/failsafe-reports/failsafe-summary.xml` e relatório da classe confirmam **1 teste, 0 falhas, 0 erros, 0 ignorados**, sem duplicação no Surefire. O contexto iniciou em 3,679s após disponibilização do contêiner; JDBC e Flyway identificaram PostgreSQL 18.7 e as assertions passaram.
- Avisos observados sem mascaramento: Flyway informou ausência de migrações, esperada antes do domínio; não foram criadas migrações artificiais. O suporte de teste Mockito/Byte Buddy emitiu aviso do JDK sobre carregamento dinâmico de agente; não impediu o teste. Instrumentação explícita poderá ser tratada no incremento de testes/CI correspondente.
- `./mvnw -B dependency:tree`: **BUILD SUCCESS**, duração 18,260s. Sem H2 ou Spring Security na árvore. `git diff --check`: aprovado. Permissão executável de `mvnw` conferida (0755); arquivos necessários do Wrapper estão presentes e não ignorados; `target/` permanece ignorado. Logs completos da sessão em `/tmp/portal-m01-verify.log` e `/tmp/portal-m01-dependencies.log` (temporários, não versionados); relatórios Failsafe em `colaborador-service/target/failsafe-reports/` (artefatos de build, não versionados).
- Cobertura de negócio inaplicável: nenhuma regra de negócio neste incremento; CI, Sonar, Trivy, deploy e execução persistente local não foram validados nesta tarefa.
- Próxima ação: revisão do mentor. Após aprovação, o usuário pode executar `git add .editorconfig README.md colaborador-service docs/08-PROGRESSO.md`, `git commit -m "build: initialize colaborador service"` e `git push origin main`. Comandos apenas sugeridos; nenhum foi executado. M01.03 somente após conclusão da M01.02 e autorização própria. Sem mudança de arquitetura, novo ADR ou implementação de outro serviço.

### 2026-11-30 — M01.02 — Revisão técnica e alinhamento da mentoria

- O mentor revisou a estrutura reportada por `git status --short --untracked-files=all` (nove arquivos novos e o progresso modificado), `pom.xml`, `maven-wrapper.properties`, classe principal, `application.yml`, teste de integração, README e `.editorconfig`, com base nos conteúdos fornecidos pelo usuário. Nenhuma alteração no código da fundação foi solicitada. Os scripts do Wrapper não foram revisados linha a linha; a origem oficial e a permissão executável foram reportadas pelo Codex.
- Estudados Maven Parent/BOM/starters, escopos, plugins, Surefire/Failsafe, Wrapper, configurações de persistência e Actuator, DataSource, EntityManagerFactory, Flyway e finalidade do teste de integração.
- O Wrapper inicialmente usava Java 25 em nova sessão. O usuário selecionou a alternativa Java 21 para `/usr/bin/java` e atualizou `~/.bashrc` com `export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` e `export PATH="$JAVA_HOME/bin:$PATH"`. Após `source ~/.bashrc`, as saídas fornecidas confirmaram JAVA_HOME no JDK 21, `java -version` e `javac -version` em 21.0.13.1 e `./mvnw -version` em Maven 3.9.12 com Java 21.0.13.1. Não foi necessário desinstalar o JDK 25.
- Metodologia alinhada com o usuário: uma implementação individual por vez, com explicação prévia, instrução delimitada, análise do código real e validação antes de avançar. O planejamento arquitetural permanece válido; o Codex não deve implementar uma tarefa inteira do roadmap em uma única instrução. Formalizar essa regra no AGENTS.md como próximo passo.
- A revisão não reexecutou os builds ou testes reportados anteriormente. Nenhum commit/push da M01.02 foi confirmado; CI, execução persistente local e deploy permanecem pendentes.

### 2026-12-02 — M01.02 concluída e M01.03 / PostgreSQL documentado

- M01.02: CONCLUÍDO no commit `60e9977a6875244ecf035046d2358bf43298b23e`, `build: initialize colaborador service`, de 2026-11-30 22:20:46 -03:00. `git show --stat` confirma a fundação, README, progresso e atualização do AGENTS.md. Este registro sucede os registros históricos que ainda apontavam revisão/versionamento pendentes; eles foram preservados. Nenhum novo build da M01.02 foi executado nesta atualização documental.
- M01.03: EM ANDAMENTO. Inspeção local confirmou `compose.yml` com projeto `portal-colaborador`, serviço `postgres` e imagem `postgres:18.7`. Volume nomeado `postgres_data` montado em `/var/lib/postgresql`; porta `127.0.0.1:${POSTGRES_PORT:-5432}:5432` restrita ao loopback por configuração.
- Credenciais: Compose exige `POSTGRES_ADMIN_PASSWORD`, `POSTGRES_COLABORADOR_PASSWORD` e `POSTGRES_IDENTIDADE_PASSWORD`, fornecidas externamente por `.env`; `.env.example` contém o modelo versionável e `POSTGRES_PORT`. `.env` não foi aberto; seus valores não foram lidos nem expostos. `git check-ignore .env` confirmou que ele é ignorado. O modelo foi inspecionado com os valores dos campos de senha omitidos da saída.
- Inicialização: `infrastructure/docker/postgres/init/01-create-databases.sh`, montado via diretório somente para leitura em `/docker-entrypoint-initdb.d`, usa Bash com `set -euo pipefail` e psql com `ON_ERROR_STOP=1`. Cria `colaborador_user`/`colaborador_db` e `identidade_user`/`identidade_db`, cada usuário proprietário do próprio banco, com LOGIN e sem SUPERUSER/CREATEDB/CREATEROLE. Revoga ALL de PUBLIC nos dois bancos. Essa é a configuração inspecionada, não comprovação de permissões aplicadas em um volume existente. O script de entrada só se aplica automaticamente a diretório de dados vazio.
- Healthcheck configurado: `pg_isready -h 127.0.0.1 -U postgres -d postgres`, intervalo 10s, timeout 5s, cinco tentativas e start_period 30s. Disponibilidade não equivale a validação de autenticação, isolamento ou persistência; não foi observado estado healthy nesta sessão.
- Estado Git inicial: branch `main`, HEAD `60e9977`. `git status --short` apresentou `AM .env.example`, `AD compose.yaml`, `AM infrastructure/docker/postgres/init/01-create-databases.sh` e `?? compose.yml`. O índice contém `compose.yaml`, ausente na árvore local; o arquivo real inspecionado é `compose.yml`. Essa diferença precisa ser revisada antes do próximo commit. Nenhuma alteração do usuário ou do índice foi modificada. Sem consulta remota para confirmar push.
- Escopo desta atualização: somente `README.md` e `docs/08-PROGRESSO.md`. Nenhuma alteração de código, infraestrutura ou arquitetura. Referências: roadmap M01.03, arquitetura e ADR-001 (persistência isolada), segurança, contratos, requisitos transversais, testes e operação local em `09-OPERACAO.md`.
- README atualizado com preparação do `.env` sem sobrescrever arquivo existente, `docker compose -f compose.yml config --quiet`, `up -d --wait postgres`, `ps postgres` e `pg_isready`; conexões psql TCP com senha interativa para verificar os dois acessos próprios e as duas recusas de acesso cruzado; marcador sintético e reinício do mesmo contêiner para verificar retenção. Os comandos são procedimentos a executar, não resultados obtidos. O teste de reinício não comprova recuperação após recriação ou backup.
- Validações comprovadas nesta sessão: inspeção de arquivos e Git; `bash -n infrastructure/docker/postgres/init/01-create-databases.sh` retornou código 0 (somente sintaxe, sem executar o script); `.env` ignorado pelo Git. Diff dos dois documentos revisado; `git diff --check -- README.md docs/08-PROGRESSO.md` aprovado após correção de whitespace. Blocos Bash do README verificados com `bash -n`, sem executar seus comandos.
- Evidências pendentes: saídas dos testes de isolamento e persistência orientados pelo mentor ainda não apresentadas. Não foram executados Compose, SQL, reinícios, remoções de contêineres/dados ou novos testes Maven nesta sessão. A integração Testcontainers da M01.02 não valida este Compose.
- Próxima etapa: apresentar e revisar saídas sanitizadas de disponibilidade, acessos próprios, rejeições cruzadas por falta de CONNECT e retenção do marcador; só então avaliar a validação da etapa PostgreSQL. Kafka, Redis e Mailpit permanecem pendentes dentro da M01.03. Próxima implementação depende de autorização individual. Sem commit/push nesta sessão.

### 2026-12-02 — M01.03 / PostgreSQL — Validações confirmadas pelo usuário

- Estado da etapa PostgreSQL: CONCLUÍDA TECNICAMENTE, aguardando versionamento. M01.03 permanece EM ANDAMENTO; Kafka, Redis e Mailpit ainda pendentes. Este registro atualiza as pendências do registro documental anterior, preservado como histórico.
- Fonte das validações: confirmação explícita do usuário nesta conversa. O usuário confirmou PostgreSQL inicializado corretamente; bancos `colaborador_db` e `identidade_db` e seus respectivos usuários criados; acesso permitido ao próprio banco para cada usuário; acesso cruzado negado nos dois sentidos.
- O usuário confirmou persistência dos dados após remoção e recriação do contêiner e remoção da tabela temporária de teste. Essa confirmação abrange recriação do contêiner, além do roteiro de simples reinício documentado anteriormente. Não foram inventados logs, saídas, nomes de tabelas ou comandos usados pelo usuário.
- O usuário confirmou a correção da inconsistência entre `compose.yaml` e `compose.yml` no Git. Inspeção local nesta atualização: branch `main`, HEAD `60e9977`; `git status --short` mostra `A  compose.yml` e nenhuma entrada `compose.yaml`. Continuam presentes alterações anteriores em `.env.example`, README, script de inicialização e neste progresso; nenhuma foi descartada ou modificada fora deste documento.
- Escopo: somente `docs/08-PROGRESSO.md`, com atualização do resumo, inventário, controle de tarefas e este registro cronológico. Nenhum teste foi repetido; não foram executados Compose, SQL, reinícios, remoções ou recriações nesta atualização. `.env` não foi lido. Nenhum commit ou push realizado.
- Versionamento: etapa PostgreSQL tecnicamente pronta para revisão e versionamento pelo usuário; não há novo hash a registrar. Revisar os arquivos já preparados no índice antes de commit/push.
- Próxima implementação individual: configurar Kafka no contexto da M01.03, após explicação técnica, delimitação da etapa e autorização do usuário. Redis e Mailpit permanecem pendentes; não iniciar implementação nesta atualização documental.

### 2026-12-04 — Metodologia de desenvolvimento e atualização da M01.03

- Escopo autorizado: somente AGENTS.md e este progresso; código, infraestrutura, tecnologias, arquitetura, requisitos, contratos, roadmap e decisões de segurança preservados.
- Metodologia: aplicação de portfólio que demonstre competências Java/Spring Boot Pleno, funcional com backend e frontend Angular, publicação real em produção com domínio próprio e HTTPS conforme o planejamento aprovado. Esse objetivo não constitui autorização para custos ou deploy.
- Uma implementação por vez, sem agrupar implementações independentes; Codex como principal ferramenta, evitando trabalho manual desnecessário. Explicações objetivas de funcionamento, problema e escolha; revisão dos pontos relevantes, sem análise extensa ou linha por linha salvo solicitação. Agilidade com aprendizado, qualidade e segurança; o usuário deve saber explicar e defender o que construiu, inclusive em entrevistas.
- Priorizar testes unitários e de integração e somente validações manuais essenciais; aproveitar evidências existentes, repetir verificações quando mudanças, falhas ou dúvidas concretas justificarem e preservar gates obrigatórios. Confirmação explícita do usuário é evidência reportada de sucesso, com origem e alcance registrados, sem alegar execução própria ou inventar logs. Documentação objetiva, commits coerentes e autorização antes da próxima implementação independente.
- PostgreSQL: CONCLUÍDO e versionado no commit `956caa65ce24c908b337dedb11714052e4b53daf` — `infra: configure local PostgreSQL environment`, de 2026-12-02 11:15:48 -03:00. Commit e arquivos confirmados por inspeção Git local; as validações funcionais são as confirmações do usuário registradas em 02/12. Nenhuma nova execução foi necessária.
- Kafka: usuário confirmou Compose válido, broker saudável e listener interno validado. Resultados registrados como evidência reportada; o Codex não executou Docker, testes de listener ou comandos de validação do Compose nesta atualização. Não foram fornecidos logs ou comandos exatos; não presumir validação do listener externo, produção/consumo, persistência de mensagens ou conclusão integral da etapa.
- Estado local inicial: branch `main`, HEAD `956caa6`; única alteração inicial ` M compose.yml`. Diff inspecionado mostra `apache/kafka:4.2.2`, KRaft com broker/controller, listeners interno `kafka:29092` e externo `localhost:9092`, volume `kafka_data` e healthcheck. São configurações existentes, não decisões introduzidas por esta atualização. Alteração de infraestrutura preservada; nenhum arquivo `.env` foi lido.
- M01.03 permanece EM ANDAMENTO. Próxima ação: delimitar a validação ainda necessária para o fechamento do Kafka, aproveitando as confirmações existentes; qualquer execução ou implementação independente exige autorização. Redis e Mailpit continuam pendentes.
- Validação desta entrega: revisão do diff documental e `git diff --check -- AGENTS.md docs/08-PROGRESSO.md`; não foram repetidos testes de aplicação ou infraestrutura. Sem commit/push; atualização documental pronta para revisão. Mensagem sugerida após aprovação: `docs: streamline development and mentoring workflow`.

### 2026-12-04 — M01.03 / Kafka — Criação declarativa dos tópicos

- Estado: implementação e validações desta entrega concluídas, aguardando revisão e versionamento. M01.03 continua EM ANDAMENTO; sem producers, consumers, Redis ou Mailpit.
- Estado inicial: branch `main`, HEAD `92947e70b417218897b78a538a0c9fc4081721f1`, árvore limpa. Confirmados localmente `98a87663228d3b2688d313580e52c5cd680f7820` (`docs: refine development and mentoring methodology`, 04/12 10:57:58 -03:00) e `92947e7` (`infra: configure Kafka with KRaft`, 04/12 10:58:36 -03:00). A configuração do broker deixou de ser alteração não commitada; o histórico anterior foi preservado.
- Fontes: AGENTS, progresso, roadmap M01.03, contrato Kafka §10.1, arquitetura, segurança, operação, testes e ADR-004. Conferida CLI oficial na documentação Kafka 4.2: https://kafka.apache.org/42/getting-started/quickstart/ . Sem alteração de contratos ou arquitetura.
- Arquivos: criado `infrastructure/docker/kafka/init/01-create-topics.sh` (0755); alterados `compose.yml`, README e este progresso. `kafka-init` usa `apache/kafka:4.2.2`, mesma imagem do broker, montagem somente para leitura, entrypoint Bash, dependência `service_healthy` e `restart: "no"`; encerra após executar o script.
- Script: `set -euo pipefail`, `kafka-topics.sh` no listener interno `kafka:29092`, `--create --if-not-exists`, três partições e replicação 1. Principal com `retention.ms=604800000` (7 dias); DLT com `retention.ms=2592000000` (30 dias). `--describe` confere contagem, replicação de cada partição e retenção explícita. Divergência, inclusive ausência de retenção explícita, encerra com erro e diagnóstico; não há comandos de alteração/exclusão de tópicos ou mensagens. O script não é uma transação entre tópicos: falha pode deixar um tópico já criado, seguro para reexecução após análise.
- Validações próprias essenciais: `bash -n infrastructure/docker/kafka/init/01-create-topics.sh` aprovado; `docker compose -f compose.yml up -d kafka-init` aguardou o broker saudável e iniciou o auxiliar. Logs mostraram criação e descrição de ambos os tópicos; `docker compose -f compose.yml ps -a kafka-init` confirmou `Exited (0)`.
- Descrições obtidas pelo script: principal e DLT com `PartitionCount: 3`, `ReplicationFactor: 1`; partições 0, 1 e 2, cada uma com uma réplica e ISR no broker 1; retenções 604800000 e 2592000000 respectivamente. Nova execução do mesmo `up -d kafka-init` aceitou os tópicos existentes, manteve os mesmos TopicIds e configurações, e terminou novamente em `Exited (0)`. Idempotência validada sem mensagens de teste.
- Limitações e diagnóstico: sandbox negou acesso ao socket Docker; execução repetida com permissão fora do sandbox. `compose wait kafka-init` informou ausência de contêineres quando o auxiliar já estava encerrado; término confirmado por `ps -a` e logs. `compose start -a` não é aceito pela versão instalada; reexecução feita e documentada via `up -d kafka-init`. A CLI emitiu aviso sobre possível colisão de métricas entre pontos e underscores, sem impedir criação; nomes contratuais preservados. Detecção de configuração incompatível revisada no código, sem provocar divergência real nos tópicos para testar o caminho negativo.
- Não repetidos testes anteriores de Compose, PostgreSQL, listener ou broker; o healthcheck foi aguardado apenas como dependência da nova inicialização. Sem novos testes Maven, tráfego producer/consumer ou exclusão de dados. `.env` não foi aberto ou impresso; o Compose usa sua configuração externa existente.
- README registra tópicos, retenções, inicialização, estado esperado, descrição e reexecução. `git diff --check` e revisão do diff da entrega aprovados. Sem commit ou push. Mensagem sugerida após revisão: `infra: initialize Kafka topics declaratively`.
- Próxima ação: revisão e versionamento desta entrega pelo usuário; delimitar a próxima implementação individual da M01.03 sob autorização. Redis e Mailpit permanecem pendentes.

### 2026-12-04 — M01.03 / Redis — Infraestrutura local isolada

- Estado: implementação e validações essenciais concluídas, aguardando revisão/versionamento. M01.03 EM ANDAMENTO; Mailpit pendente. Integração Java, Spring Cache e rate limiting na aplicação não implementados nesta etapa.
- Git inicial: branch `main`, HEAD `b965388bc6d866c26b7c5f2b83a92fee33c1e6c6`, árvore limpa. Confirmada conclusão/versionamento dos tópicos em `b965388`, `infra: automate Kafka topic provisioning`, de 04/12 11:30:59 -03:00. Validações Kafka anteriores preservadas, sem repetição.
- Referências: AGENTS, ADR-008, arquitetura §15, segurança §12, operação local e isolamento de recursos, estratégia de testes e roadmap M01.03. Configuração e autenticação/persistência conferidas nas fontes oficiais Redis: https://redis.io/docs/latest/operate/oss_and_stack/management/config/ , https://redis.io/docs/latest/operate/oss_and_stack/management/persistence/ e https://redis.io/docs/latest/develop/tools/cli/ . Nenhuma mudança de arquitetura ou contrato.
- Arquivos alterados: `compose.yml`, `.env.example`, README e este progresso; `.env` local ignorado pelo Git recebeu somente as entradas Redis ausentes, com senhas aleatórias distintas geradas localmente, sem exposição dos valores. Entradas anteriores preservadas; permissão do `.env` definida como 0600. Nenhuma credencial real foi adicionada aos arquivos versionáveis.
- Serviços: `redis-cache` e `redis-rate-limit`, imagem oficial `redis:8.6.8`, usuário `redis`, ambos com `maxmemory 64mb` (67108864 bytes). Cache com `allkeys-lru`, `save ""`, AOF desabilitado e `/data` em tmpfs; contadores com `noeviction`, `save ""`, AOF habilitado, `appendfsync everysec` e volume nomeado `redis_rate_limit_data` montado em `/data`. Porta do host `127.0.0.1:6379` para cache e `127.0.0.1:6380` para contadores, ambos na porta interna 6379.
- Autenticação: variáveis externas obrigatórias `REDIS_CACHE_PASSWORD` e `REDIS_RATE_LIMIT_PASSWORD`, distintas e com placeholders no `.env.example`; cada contêiner recebe apenas a própria senha como `REDIS_PASSWORD`, usada por `requirepass`. Healthcheck via `REDISCLI_AUTH`, `redis-cli ping` e verificação exata `PONG`; intervalo 10s, timeout 5s, cinco tentativas e start_period 10s. Sem senhas impressas na validação.
- Validações próprias: `docker compose -f compose.yml config --quiet` aprovado. `docker compose -f compose.yml up -d --wait redis-cache redis-rate-limit` baixou a imagem oficial, criou o volume dos contadores e terminou com ambos Healthy. A primeira tentativa no sandbox falhou por acesso negado ao socket Docker; execução repetida com permissão fora do sandbox.
- `docker compose -f compose.yml ps redis-cache redis-rate-limit` confirmou ambos healthy e portas somente em loopback. Consultas autenticadas de `CONFIG GET maxmemory maxmemory-policy appendonly appendfsync save` confirmaram os valores acima; RDB desabilitado nas duas instâncias. PING sem credencial retornou `NOAUTH Authentication required.` em ambas. As consultas autenticadas usaram a variável interna, sem valores de senha nos argumentos compartilhados ou na saída.
- Limites: configurada persistência AOF, sem ensaio adicional de reinício/recuperação ou carga, conforme escopo de validação essencial. AOF everysec admite perda aproximada de um segundo em falha abrupta; noeviction não implementa fail closed na aplicação, que permanece para o incremento correspondente. maxmemory não é limite total de memória do contêiner.
- PostgreSQL, broker Kafka e kafka-init preservados; os comandos de inicialização selecionaram somente Redis. Sem remoção de dados, producers/consumers, novos testes Maven ou integração aplicacional. README atualizado com configuração, credenciais externas e comandos essenciais; diff revisado e `git diff --check` aprovado.
- Próxima etapa: revisão e versionamento desta entrega pelo usuário; Mailpit como próxima implementação individual sob autorização. Sem commit ou push; mensagem sugerida após revisão: `infra: configure isolated local Redis instances`.

### 2026-12-04 — M01.03 / Mailpit — Captura SMTP local

- Estado: implementação e validações essenciais concluídas; aguardando revisão e versionamento. M01.03 permanece EM ANDAMENTO até revisão/fechamento. Sem integração Java, Amazon SES ou tarefas da M01.04.
- Git inicial: branch `main`, HEAD `fe36cc9ae7f6d124d2320444823405a05f3fcc6c`, árvore limpa. Confirmada conclusão e versionamento do Redis nesse commit (`infra: configure Redis for caching and rate limiting`, 04/12 19:25:14 -03:00); nenhuma validação anterior foi repetida.
- Fontes consultadas: AGENTS, progresso, arquitetura §14.6, operação §§2–3 e operação de e-mail, segurança e estratégia de testes aplicáveis, roadmap M01.03. Opções de runtime e imagem conferidas nas fontes oficiais https://mailpit.axllent.org/docs/configuration/runtime-options/ , https://mailpit.axllent.org/docs/install/docker/ e Dockerfile da versão https://raw.githubusercontent.com/axllent/mailpit/v1.34.1/Dockerfile . Sem alteração de arquitetura ou contratos.
- Alterados somente `compose.yml`, README e este progresso. Serviço `mailpit` com `axllent/mailpit:v1.34.1`, portas `127.0.0.1:1025:1025` (SMTP) e `127.0.0.1:8025:8025` (web/API), volume nomeado `mailpit_data:/data`, `MP_DATABASE=/data/mailpit.db` e `MP_MAX_MESSAGES=500`.
- SMTP local usa os defaults sem autenticação ou TLS: nenhum arquivo de autenticação, certificado ou exigência de TLS configurado. `MP_SMTP_RELAY_ALL=false`, sem configuração de relay/forwarding externo. O serviço captura mensagens locais; não há configuração de envio a servidores externos. Nenhum segredo foi criado, lido ou impresso nesta entrega.
- Healthcheck com `wget` disponível na imagem Alpine, GET `http://127.0.0.1:8025/readyz`, intervalo 10s, timeout 5s, cinco tentativas e start_period 10s. A execução saudável confirmou a disponibilidade da ferramenta e resposta HTTP de sucesso.
- Validações próprias: `docker compose -f compose.yml config --quiet` aprovado; `docker compose -f compose.yml up -d --wait mailpit` baixou a imagem, criou `portal-colaborador_mailpit_data` e terminou com Mailpit Healthy. `docker compose -f compose.yml ps mailpit` confirmou healthy e as portas SMTP/web publicadas somente em loopback.
- Teste SMTP essencial: Python 3 com biblioteca padrão (`smtplib`, `EmailMessage`, `urllib`, `json`, `uuid`) enviou uma única mensagem de `portal@example.test` para `colaborador@example.test`, sem login ou STARTTLS. API local `/api/v1/search` encontrou o assunto único; `/api/v1/message/{ID}` confirmou destinatário e marcador no corpo. Saída própria: `SMTP sem login/TLS aceito; mensagem e conteudo confirmados pela API local.` Assunto fictício confirmado: `M01.03 Mailpit c9e9ed99-9104-4d3d-b29f-eaf79df2ffef`. Mensagem mantida no capturador, sem remoção de dados.
- Limitação de ambiente: sandbox negou acesso ao socket Docker e criação de socket TCP local; inicialização e teste SMTP/API foram repetidos com permissão fora do sandbox. A tentativa SMTP no sandbox falhou antes de enviar, portanto apenas uma mensagem foi enviada efetivamente. Log temporário de inicialização: `/tmp/portal-mailpit-init.log`; script temporário do teste: `/tmp/portal-mailpit-smoke.py`. Procedimento reproduzível incluído no README.
- Escopo de validação: configuração, inicialização saudável e recebimento SMTP fictício; sem ensaio de recuperação do volume, envio externo ou novos testes Maven. PostgreSQL, Kafka, kafka-init e Redis preservados; somente Mailpit foi iniciado. README documenta endereços, persistência, limite de mensagens, healthcheck e teste essencial.
- Revisão do diff e `git diff --check` aprovados; blocos dos serviços preexistentes preservados. Sem commit ou push. Próxima ação: revisão/versionamento desta entrega e avaliação do fechamento da M01.03. Próxima implementação independente somente após autorização; nenhuma antecipação da M01.04. Mensagem sugerida após revisão: `infra: configure local Mailpit SMTP capture`.

### 2026-12-06 — Encerramento M01.03 e M01.04 / Spring Profiles

- M01.03: CONCLUÍDO conforme fechamento solicitado pelo usuário, com PostgreSQL, Kafka/tópicos, duas instâncias Redis e Mailpit entregues; evidências próprias e reportadas preservadas nos registros históricos. Mailpit confirmado no Git local em `bbd18d519e0ba92f7f3f1b134dce24331682dfdd`, `infra: configure local Mailpit environment`, de 06/12 11:33:37 -03:00. Nenhuma validação de infraestrutura anterior foi repetida.
- M01.04: EM ANDAMENTO. Esta implementação trata exclusivamente a organização dos Spring Profiles. Estado inicial: branch `main`, HEAD `bbd18d5`, árvore limpa. Fontes consultadas: AGENTS, arquitetura (configuração por profiles e persistência), operação (profiles e Job de migração anterior ao rollout), roadmap, testes e ADR-002. Não houve mudança de dependências, contratos ou arquitetura.
- Configurações: `src/main/resources/application.yml` preservado integralmente, incluindo JPA `ddl-auto=validate`, `open-in-view=false`, Actuator restrito, nome da aplicação, loopback e Flyway habilitado. Criados `application-dev.yml` (Flyway true), `application-staging.yml` e `application-prod.yml` (Flyway false no runtime). A configuração explícita dev registra a política de migração local; não foram inventadas outras propriedades para preencher profiles.
- Criado `src/test/resources/application-test.yml` com Flyway true, disponível apenas nos testes. `ColaboradorServiceApplicationIT` passou a usar `@ActiveProfiles("test")`; preservados `@SpringBootTest`, `@Testcontainers`, `@Container`, `@ServiceConnection`, PostgreSQL 18.7 e as verificações reais de JPA/Flyway/JDBC. Nenhum teste artificial adicionado.
- Não há `spring.profiles.active` ou profile dev padrão no projeto. Sem seleção explícita, a configuração comum mantém o comportamento anterior. O README documenta seleção por `SPRING_PROFILES_ACTIVE` ou `-Dspring-boot.run.profiles=dev` e os arquivos resultantes. Ainda não há outras configurações específicas de dev/test, nem DataSource por ambiente, HikariCP, novas migrações, UUID, tratamento de exceções ou Job de migração implementados nesta etapa. Em staging/prod, o runtime desabilita Flyway e continua validando o schema; migração por Job permanece para implementação correspondente.
- Arquivos alterados: teste integrado existente, README e progresso; criados os quatro arquivos de profile acima. `application.yml`, POM, Compose, `.env` e infraestrutura preservados. Nenhuma credencial, URL produtiva fictícia ou configuração permissiva adicionada.
- Validação própria: com `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` e PATH do JDK 21, executado `./mvnw -B clean verify` em `colaborador-service/`. Primeira execução no sandbox compilou, mas falhou no teste por ambiente Docker inacessível (1 erro de infraestrutura); repetida com permissão fora do sandbox, sem ignorar testes ou desabilitar componentes.
- Resultado final: BUILD SUCCESS, 14,069s, término em 06/12 11:53:41 -03:00. Failsafe 3.5.6 executou 1 teste, 0 falhas, 0 erros, 0 ignorados, com profile `test` ativo no log. Contexto, Flyway, EntityManagerFactory e conectividade PostgreSQL 18.7 aprovados. Surefire sem testes unitários nesta fundação; não houve duplicação da integração. Relatórios: `colaborador-service/target/failsafe-reports/`; log temporário `/tmp/portal-m0104-profiles-verify.log`.
- Avisos existentes de ausência de migrações e autoanexação Mockito/Byte Buddy permanecem, sem ocultação ou novas mudanças fora do escopo. Não houve execução manual de staging/prod, implantação ou Job; o teste validou o profile test, não um ambiente produtivo.
- Revisão do diff e `git diff --check` aprovados. Esta etapa está pronta para revisão e versionamento; nenhum commit ou push executado. Mensagem sugerida após aprovação: `build: organize collaborator service Spring profiles`. Próxima ação: delimitar a próxima implementação individual da M01.04 e aguardar autorização.

### 2026-12-06 — M01.04 / DataSource dev — Conexão PostgreSQL local

- Estado: implementação e validações desta etapa concluídas, aguardando revisão/versionamento; M01.04 continua EM ANDAMENTO. Git inicial: `main`, HEAD `cb0fef4519a4dc03e3fb68381914fbe94c7bdfa0`, árvore limpa. Confirmados Spring Profiles versionados em `cb0fef4`, `config: organize Spring profiles by environment`, de 06/12 11:57:36 -03:00.
- Escopo e fontes: AGENTS, arquitetura §6, operação (configuração externa, isolamento, credenciais runtime/migração e gestão AWS de segredos), roadmap e estratégia de testes. Alterados somente `colaborador-service/src/main/resources/application-dev.yml`, README e este progresso. Nenhuma nova dependência ou decisão arquitetural.
- DataSource dev: `spring.datasource.url=jdbc:postgresql://127.0.0.1:${POSTGRES_PORT:5432}/colaborador_db`, `username=colaborador_user`, `password=${SPRING_DATASOURCE_PASSWORD}` sem valor padrão. Flyway true preservado. Auto-configuração do Spring Boot, sem bean personalizado de DataSource ou driver declarado. Propriedades externas `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` continuam com precedência normal sobre o YAML.
- Staging/prod: conexão inteiramente externa, sem defaults locais, credenciais ou URLs fictícias; Flyway false no runtime e Hibernate validate preservados. README exige URL/usuário/senha externos e documenta a futura conexão privada/TLS com RDS e integração segura Secrets Manager/IAM/CSI/ASCP conforme operação. Nenhum recurso AWS ou Job criado.
- Build/teste próprios: JDK 21 via `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` e PATH correspondente; `./mvnw -B clean verify` em `colaborador-service/`, executado com permissão fora do sandbox para Docker. BUILD SUCCESS em 12,757s, término 06/12 12:17:38 -03:00; Failsafe 3.5.6 executou 1 teste, 0 falhas, 0 erros, 0 ignorados. Profile test, Testcontainers e `@ServiceConnection` preservados sem alterações; integração conectou ao PostgreSQL 18.7 descartável em porta dinâmica, independente do Compose. Relatório em `target/failsafe-reports/`; log temporário `/tmp/portal-m0104-datasource-verify.log`.
- Validação dev própria: JAR construído iniciado diretamente com o JDK 21, `SPRING_PROFILES_ACTIVE=dev` e ambiente isolado. URL e usuário não sobrescritos por variáveis: usados os valores de `application-dev.yml`. Somente a senha do usuário colaborador e a porta publicada pelo PostgreSQL local foram fornecidas ao DataSource pelo ambiente; nenhum acesso ao banco com usuário administrativo. Senha obtida por subprocesso capturado em memória a partir da variável do contêiner, sem imprimir ou passar seu valor em argumentos. `.env` não foi aberto ou alterado.
- Health: GET `http://127.0.0.1:44081/actuator/health` retornou HTTP 200 e `status=UP` (grupos liveness/readiness). Porta HTTP efêmera usada só no processo de validação para evitar conflito, sem modificar o padrão 8080 da aplicação. Comparação de `pg_stat_activity` antes/depois, consultada também como `colaborador_user`, identificou 10 novas sessões com usuário `colaborador_user` e banco `colaborador_db`, confirmando a conexão real. Nenhum parâmetro HikariCP foi personalizado; o número observado decorre da auto-configuração existente.
- Encerramento seguro: o script de validação manteve o objeto do processo Java criado (PID 698394) e o encerrou no bloco finally. Nenhum outro processo ou serviço foi interrompido; infraestrutura Compose preservada. Script temporário `/tmp/portal-validate-dev-datasource.py`, sem credenciais literais; log de startup `/tmp/portal-m0104-dev-startup.log` criado com permissão 0600. Nenhuma senha exposta em argumentos, resultados ou arquivos versionados.
- Limites: não realizados deploy staging/prod, integração AWS ou ensaios independentes de sobrescrita por propriedades externas; suporte mantido pela configuração padrão do Boot, sem customização que altere precedência. Sem parâmetros HikariCP, novas migrações, entidades, repositories, UUID ou tratamento de exceções. Avisos conhecidos de ausência de migrações e agente Mockito/Byte Buddy não foram mascarados.
- README atualizado com defaults dev, senha obrigatória por variável sem valor padrão, leitura interativa silenciosa no Bash, sobrescritas e exigências staging/prod. Revisão de diff e `git diff --check` aprovados. Pronto para revisão/versionamento; nenhum commit ou push. Mensagem sugerida após aprovação: `config: configure development PostgreSQL datasource`. Próxima implementação independente da M01.04 depende de delimitação e autorização do usuário.

### 2026-12-06 — M01.04 / HikariCP — Parâmetros comuns e integração real

- Estado: implementação e validações concluídas, aguardando revisão/versionamento; M01.04 EM ANDAMENTO. Git inicial: `main`, HEAD `0445c30f1ed1ac216d509d2196f53c8dd3ef6bd3`, árvore limpa. Confirmado DataSource versionado em `0445c30`, `config: configure PostgreSQL datasource for development`, de 06/12 12:25:44 -03:00.
- Fontes: AGENTS, arquitetura, operação (orçamento de conexões por réplica e reserva administrativa), roadmap, testes e ADR-002. Semântica das propriedades conferida na documentação oficial HikariCP (https://github.com/brettwooldridge/HikariCP#configuration-knobs-baby) e precedência externa do Spring Boot (https://docs.spring.io/spring-boot/reference/features/external-config.html).
- Alterados apenas `colaborador-service/src/main/resources/application.yml`, `ColaboradorServiceApplicationIT.java`, README e este progresso. Em `spring.datasource.hikari`: `pool-name=colaborador-pool`, `maximum-pool-size=5`, `minimum-idle=2`, `connection-timeout=3000`, `validation-timeout=1000`, `idle-timeout=600000` e `max-lifetime=1800000` (tempos em ms). Configuração comum aplicável a todos os profiles, sobrescrevível por propriedades externas conforme o Boot. Nenhum bean personalizado ou dependência adicional; POM e gerenciamento existentes preservados.
- Teste integrado: mantido o cenário de contexto/JPA/Flyway/JDBC. Acrescentados dois cenários na mesma classe: verificar o tipo HikariDataSource e os sete getters efetivos; validar uma conexão, fechá-la/devolvê-la, conferir fechamento do handle e obter outra conexão para executar `select 1`. Sem mocks, dependência de ordem, sleeps ou exigência de reutilizar a mesma conexão física. Não há espera artificial pelos tempos de idle/max-lifetime.
- Validação própria: `./mvnw -B clean verify` em `colaborador-service/`, com `JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64` e PATH do JDK 21, usando permissão fora do sandbox para acesso ao Docker. BUILD SUCCESS em 13,848s, término em 06/12 12:38:28 -03:00. Failsafe 3.5.6: 3 testes, 0 falhas, 0 erros, 0 ignorados; PostgreSQL real 18.7 via Testcontainers/`@ServiceConnection`, profile test. Log temporário `/tmp/portal-m0104-hikari-verify.log`; relatórios em `colaborador-service/target/failsafe-reports/`. Nome do pool observado nos logs: colaborador-pool.
- Preservados profiles, DataSource dev, Flyway, Hibernate, Actuator, Testcontainers e infraestrutura. Não houve nova inicialização manual da aplicação, validação Compose, leitura de credenciais, migrações, entidades, tratamento de exceções ou observabilidade adicional. Avisos conhecidos sobre ausência de migrações e agente Mockito/Byte Buddy permanecem sem ocultação.
- README documenta finalidade de cada parâmetro, unidade dos tempos, connection-timeout distinto de timeout SQL, retirada de conexões ociosas acima do minimum-idle e aposentadoria das conexões em uso após devolução. Dimensionamento inicial é por réplica: teto de N × 5, incluindo réplicas extras de rollout e orçamento para outros serviços, Jobs e administração. Valores ainda não são dimensionamento produtivo validado; ajustar conforme carga, banco/rede, recursos e orçamento de latência. Exemplos de sobrescrita externa: `SPRING_DATASOURCE_HIKARI_MAXIMUMPOOLSIZE`, `SPRING_DATASOURCE_HIKARI_MINIMUMIDLE` e `SPRING_DATASOURCE_HIKARI_CONNECTIONTIMEOUT`.
- Revisão do diff e `git diff --check` aprovados; pronto para revisão/versionamento. Sem commit ou push. Mensagem sugerida após aprovação: `config: configure HikariCP connection pool`. Próxima implementação independente da M01.04 depende de delimitação e autorização; nenhum ensaio de carga ou ajuste produtivo executado nesta etapa.

### 2026-12-06 — M01.04 / Flyway e Hibernate — Consolidação das configurações

- Estado: implementação e validações concluídas, aguardando revisão/versionamento; M01.04 EM ANDAMENTO. Git inicial: `main`, HEAD `0e10e5f647ca1698507260c75e70b0deb998e2a6`, árvore limpa. Confirmado HikariCP concluído/versionado em `0e10e5f`, `config: configure HikariCP connection pool`, de 06/12 16:26:29 -03:00.
- Fontes: AGENTS, arquitetura §6, operação (PostgreSQL e migração por Job), roadmap e estratégia de testes. APIs Flyway e naming/checksums conferidos na documentação oficial: https://github.com/flyway/flyway/blob/main/flyway-core/src/main/java/org/flywaydb/core/api/configuration/Configuration.java , https://documentation.red-gate.com/flyway/flyway-concepts/migrations e https://documentation.red-gate.com/flyway/reference/commands/validate . Coordenada JpaProperties verificada no JAR Spring Boot 4.1.3 já resolvido; nenhuma dependência nova.
- Arquivos alterados: `colaborador-service/src/main/resources/application.yml`, `ColaboradorServiceApplicationIT.java`, README e este progresso. Acrescentados somente `spring.flyway.locations=classpath:db/migration`, `validate-on-migrate=true`, `clean-disabled=true` e `baseline-on-migrate=false`. Preservados Flyway true em dev/test, false no runtime staging/prod, Hibernate `ddl-auto=validate`, `open-in-view=false`, DataSource, HikariCP, Actuator, profiles, auto-configuração e gerenciamento Boot.
- Teste integrado acrescentado à classe existente: confere `flyway.getConfiguration()` (localização e três flags), propriedade efetiva `hibernate.hbm2ddl.auto=validate` do EntityManagerFactory e `JpaProperties.getOpenInView()=false`. Mesmo contexto com profile test, PostgreSQL 18.7 Testcontainers e `@ServiceConnection`; os três métodos de teste anteriores foram preservados integralmente. Não há teste destrutivo executando clean/baseline.
- Validação própria: `./mvnw -B clean verify` em `colaborador-service/`, com JAVA_HOME e PATH do `/usr/lib/jvm/java-21-openjdk-amd64`, usando permissão fora do sandbox para Docker. BUILD SUCCESS em 13,868s, término 06/12 16:40:02 -03:00; Failsafe 3.5.6: 4 testes, 0 falhas, 0 erros, 0 ignorados. Log temporário `/tmp/portal-m0104-flyway-hibernate-verify.log`; relatórios em `colaborador-service/target/failsafe-reports/`.
- Limite da evidência: validação das configurações e inicialização reais, não execução de migrações de domínio. Aviso de ausência de migrações permanece esperado; não foram criados scripts SQL, tabelas de negócio, entidades ou repositories. A tabela técnica de histórico é gerenciada pelo próprio Flyway, como no contexto anterior; não foi criada por script artificial desta entrega. Avisos já conhecidos do agente Mockito/Byte Buddy permanecem sem ocultação.
- README documenta Flyway como responsável pela evolução SQL versionada e Hibernate como validador dos mapeamentos/schema; convenção `V<versao>__<descricao>.sql`, scripts aplicados imutáveis, histórico `flyway_schema_history`, validação de checksums, restrição de clean e adoção automática de schema. Baseline explícito continua exigindo procedimento excepcional autorizado, não contorno de falhas. Não foi implementado Job Kubernetes ou tarefa independente.
- Conforme instrução do usuário, execução e validação das migrações reais ocorrerão na M02 com a modelagem do domínio. Nenhuma validação de infraestrutura anterior foi repetida. Revisão do diff e `git diff --check` aprovados; pronto para revisão/versionamento. Sem commit ou push. Mensagem sugerida após revisão: `config: consolidate Flyway and Hibernate safeguards`. Próxima implementação independente depende de autorização.

### 2026-12-07 — M01.04 / UTC — Padronização temporal

- Estado: implementação e validações concluídas, aguardando revisão/versionamento; M01.04 EM ANDAMENTO. Git inicial: `main`, HEAD `052d04a051e38422f6946c2ed4ab2c401a28d4f2`, árvore limpa. Confirmada consolidação Flyway/Hibernate concluída/versionada em `052d04a`, `config: consolidate Flyway and Hibernate settings`, de 06/12 17:55:23 -03:00.
- Fontes: AGENTS, arquitetura, convenções temporais REST/eventos de `05-CONTRATOS.md`, operação, roadmap M01.04, testes e ADR-002. Mapeamento JDBC e precisão/conversão PostgreSQL conferidos nas fontes oficiais https://jdbc.postgresql.org/documentation/query/#using-java-8-date-and-time-classes e https://www.postgresql.org/docs/18/datatype-datetime.html . Sem novas dependências ou mudança de contrato.
- Alterados apenas `colaborador-service/src/main/resources/application.yml`, `ColaboradorServiceApplicationIT.java`, README e este progresso. Acrescentados `spring.datasource.hikari.connection-init-sql: "SET TIME ZONE 'UTC'"` e `spring.jpa.properties.hibernate.jdbc.time_zone: UTC`. O SQL inicializa cada conexão física nova; a propriedade Hibernate define o fuso das conversões JDBC. Não altera o fuso global da JVM ou a configuração do servidor PostgreSQL.
- Convenções documentadas: Instant para instantes; TIMESTAMP WITH TIME ZONE/timestamptz para instantes no PostgreSQL; LocalDate/DATE para datas civis; instantes UTC em RFC 3339 nas APIs e eventos; conversão para o fuso do usuário na apresentação. Datas civis não sofrem conversão de fuso. timestamptz conserva o instante, não o offset ou nome do fuso de origem.
- Três testes adicionados ao contexto existente: (1) SessionFactory efetivo com JDBC time zone UTC; (2) SQL de inicialização Hikari aplicado e `SHOW TIME ZONE` retornando UTC; (3) PreparedStatement `SELECT CAST(? AS TIMESTAMP WITH TIME ZONE)` com recuperação do mesmo Instant. O terceiro usa `2026-12-07T00:30:45.123456Z`, convertido para OffsetDateTime -03:00 na fronteira pgJDBC e lido de volta como Instant. Tipo retornado confirmado como timestamptz; seis casas fracionárias evitam exigir precisão superior aos microssegundos do PostgreSQL. Sem tabelas, entidades, DDL ou concatenação do valor temporal no SQL.
- Quatro testes anteriores preservados integralmente, junto a profile test, Testcontainers PostgreSQL 18.7, `@ServiceConnection`, DataSource, parâmetros HikariCP anteriores, Flyway, Hibernate validate/open-in-view false e Actuator. Nenhum TimeZone.setDefault, classe de auditoria, abstração temporal, UUID, tratamento de exceções ou configuração adicional de logs.
- Validação própria: `./mvnw -B clean verify` em `colaborador-service/`, com JAVA_HOME e PATH do `/usr/lib/jvm/java-21-openjdk-amd64`, usando permissão fora do sandbox para Docker. BUILD SUCCESS em 18,440s, término 07/12 14:00:06 -03:00. Failsafe 3.5.6: 7 testes, 0 falhas, 0 erros, 0 ignorados. Relatórios em `colaborador-service/target/failsafe-reports/`; log temporário `/tmp/portal-m0104-utc-verify.log`.
- Limites: teste SQL valida conversão/recuperação real do instante, não persistência de entidade ou evolução do schema; isso permanece na M02 com migrações/modelagem reais. Convenções de API/eventos documentadas sem criar serializadores ou endpoints. Avisos conhecidos de ausência de migrações e agente Mockito/Byte Buddy permanecem sem ocultação. Não repetidas validações manuais/infraestrutura anteriores; credenciais locais e Compose não alterados.
- Revisão do diff e `git diff --check` aprovados; pronto para revisão/versionamento. Sem commit ou push. Mensagem sugerida após revisão: `config: standardize UTC temporal handling`. Próxima implementação independente da M01.04 depende de autorização.

### 2026-12-07 — Incorporação do roteiro de revisão técnica

- Estado inicial: branch `main`, HEAD `ded73bba8e294478a26859d8ef33c8b0c5294ffb`; única pendência local `?? docs/10-ROTEIRO.md`. Confirmada conclusão/versionamento da padronização UTC em `ded73bb`, `config: standardize timestamps in UTC`, de 07/12 14:08:07 -03:00. Testes anteriores preservados como evidências históricas, sem reexecução nesta entrega documental.
- `docs/10-ROTEIRO.md` existente incorporado à documentação oficial, preservado integralmente. Seu conteúdo já inclui as implementações até UTC, distingue decisões de planejamento de funcionalidades implementadas e usa registros sequenciais em ordem cronológica. Não foi criado registro duplicado de UTC nem alterada a ordem dos itens.
- AGENTS atualizado nas referências oficiais, na manutenção documental e no fluxo de mentoria/encerramento: após cada implementação concluída, atualizar obrigatoriamente o roteiro no mesmo incremento, com número sequencial, data, assunto/conceitos de revisão, justificativa breve, referências aos arquivos reais e commit quando confirmado. Sem hash inventado enquanto o versionamento estiver pendente.
- Roteiro permanece enxuto, sem código, explicações extensas, logs ou resultados detalhados de testes. Detalhes operacionais e evidências ficam neste progresso. Planejamento não equivale a implementação; decisões substituídas preservam o histórico e são referenciadas em novo registro cronológico.
- Arquivos modificados nesta entrega: somente AGENTS.md e este progresso. O roteiro preexistente permanece não rastreado até versionamento pelo usuário; seu conteúdo não foi editado. Nenhuma mudança de código, infraestrutura, arquitetura, requisitos ou roadmap. Validação documental: revisão do diff, numeração e referências locais do roteiro, preservação do seu conteúdo e `git diff --check`; sem build ou testes de aplicação, não aplicáveis.
- Próxima ação: revisão e versionamento de AGENTS, progresso e roteiro pelo usuário. Sem commit ou push nesta sessão. Mensagem sugerida após revisão: `docs: formalize chronological technical review guide`. M01.04 permanece em andamento; próxima implementação independente depende de autorização.

### 2026-12-07 — M01.04 / UUID — Padronização documental

- Estado: estratégia documentada, aguardando revisão/versionamento; não há mapeamento JPA ou geração/persistência UUID implementados. M01.04 EM ANDAMENTO. Git inicial: `main`, HEAD `ab13740890689ce38d56d1e1b03a1f66dd65211f`, árvore limpa. Confirmado localmente roteiro versionado em `ab13740`, `docs: establish chronological technical review guide`, de 07/12 14:39:45 -03:00.
- Revisão remota: já confirmada pelo mentor, conforme reportado pelo usuário nesta instrução. Não houve consulta remota própria do Codex; não atribuir ao agente uma revisão não executada. A referência histórica remota anterior era `193e67b`; o resumo atual passa a registrar a confirmação reportada de `ab13740`.
- Alterados somente `docs/03-ARQUITETURA.md`, README, este progresso e `docs/10-ROTEIRO.md`. Nova seção de persistência §6.3: java.util.UUID e tipo PostgreSQL nativo; UUID v4 inicial; @Id/@GeneratedValue(strategy = GenerationType.UUID) para entidades com geração própria; UUID.randomUUID para eventos/operações independentes; preservar referências recebidas e IDs em retentativas; JSON canônico; imutabilidade, PK/NOT NULL, constraints de negócio e FKs locais. UUID não substitui autorização ou unicidade cadastral.
- Base técnica: documentação oficial Hibernate 7.4, Java 21 UUID e PostgreSQL 18 UUID referenciada na arquitetura. A versão efetivamente adotada é Hibernate 7.4.15.Final, gerenciada pelo Boot 4.1.3, conferida no BOM local. Inspeção estática por javap do JAR já resolvido confirmou UuidGenerator usando StandardRandomStrategy por padrão e essa estratégia retornando versão 4 e delegando a UUID.randomUUID; não foi executado teste de geração/persistência. A URL de fonte da tag exata não estava acessível pela ferramenta web; o JAR adotado forneceu a evidência específica da versão. Não atribuir a qualquer provedor JPA a garantia de versão 4 apenas pela anotação GenerationType.UUID.
- README resume a estratégia e seus limites. Roteiro recebeu o item 26 — Padronização de UUID — em 07/12/2026, no formato Revisar/Por quê/Onde, com links a arquivos reais e commit pendente, sem código ou resultados de testes. Itens anteriores e ordem cronológica preservados.
- Mapeamento, geração e persistência serão implementados e testados na M02 usando entidades reais. Sem entidades, repositories, migrações, utilitários, classes-base, geradores, dependências ou propriedades novas; nenhum arquivo de código/configuração/infraestrutura, requisito, contrato ou roadmap alterado.
- Validações desta entrega: revisão documental, referências locais e sequência do roteiro; `git diff --check` aprovado. Não executados build ou testes de integração, pois a entrega é exclusivamente documental. Pronto para revisão/versionamento; sem commit ou push. Mensagem sugerida após aprovação: `docs: standardize UUID identifier strategy`. Próxima implementação independente depende de autorização.

### 2026-12-07 — M01.04 / Tratamento global de exceções MVC

- Estado: implementação e validações concluídas, aguardando revisão/versionamento; M01.04 EM ANDAMENTO. Git inicial: `main`, HEAD `4809e257616bcd3c4bccc692e0287a34009ff0eb`, árvore limpa. Estratégia UUID versionada em `4809e25`, `docs: standardize UUID generation strategy`, de 07/12 14:58:53 -03:00; revisão confirmada pelo usuário nesta instrução. Nenhuma revisão remota própria alegada.
- Fontes: AGENTS, contrato §2, requisitos de proteção de dados, arquitetura/segurança, estratégia de testes e roadmap M01.04. API e implementação adotadas conferidas no JAR local e fonte oficial Spring Framework 7.0.11: https://raw.githubusercontent.com/spring-projects/spring-framework/v7.0.11/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ResponseEntityExceptionHandler.java . WebMvcTest usa o pacote Boot 4.1.3 efetivamente resolvido. Sem novas dependências, alteração do POM ou da infraestrutura.
- Criados `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java` e teste correspondente em `src/test/java/.../exception/GlobalExceptionHandlerTest.java`. Alterados README, contrato, progresso e roteiro. Sete testes de integração anteriores preservados integralmente; nenhum controller/DTO demonstrativo em produção.
- Implementação: @RestControllerAdvice estende ResponseEntityExceptionHandler, sobrescrevendo handleExceptionInternal e createResponseEntity; nenhum handler anotado redundante para exceções herdadas. Único @ExceptionHandler adicional para exceções inesperadas, com fallback que também preserva status/headers de ErrorResponse. ProblemDetail novo e sanitizado contém type/title/status/detail/instance/codigo; não reaproveita mensagens ou bodies potencialmente internos. Exceção inesperada retorna 500 ERRO_INTERNO. Não inventa traceId.
- Abrangência: MethodArgumentNotValidException, validação nativa MVC de parâmetros/retorno, JSON malformado, incompatibilidade de tipos, parâmetro obrigatório ausente, NoHandlerFound/NoResourceFound, método e mídia não permitidos, negociação e demais status MVC. Resposta já comprometida permanece intacta; status e headers pertinentes (Allow, Accept, Retry-After) são preservados. Falha de validação do retorno do servidor é 500, não 400. Sem classificação de conflitos de persistência ou exceções de domínio inexistentes.
- Sanitização: erros de campos possuem somente campo/codigo/mensagem, com categorias/mensagens controladas; mensagens de constraints, valores rejeitados e argumentos não são copiados. Caminhos contendo chaves de mapas/dados submetidos não reconhecidos são reduzidos a campo genérico. Instance usa o caminho da requisição, sem query string. Não há stack traces, SQL, dados pessoais ou mensagens internas nas respostas geradas.
- Negociação: usa ContentNegotiationManager MVC e regras de compatibilidade/qualidade para ProblemDetail JSON e fallback JSON, respeitando exclusão explícita por q=0. Quando JSON não é aceito, retorna status e headers sem forçar corpo incompatível. HttpMediaTypeNotAcceptableException mantém 406; não converte indiscriminadamente erros do framework em 500.
- Contrato §2.1: documentados códigos técnicos METODO_NAO_PERMITIDO (405), MIDIA_NAO_ACEITAVEL (406) e ERRO_HTTP para outros status de framework sem mapeamento específico. Mantidos os códigos de negócio existentes; códigos dos campos e limites de negociação/sanitização explicitados. TraceId e logs correlacionáveis reais permanecem para a próxima etapa.
- Testes próprios: 18 testes @WebMvcTest/MockMvc, com controllers/DTOs apenas nos testes, verificam RFC 9457/application/problem+json, status/estrutura/códigos, erros de campos, ausência de conteúdo interno fictício/valores rejeitados/query sensível/traceId, Allow em 405, Accept em 415, Retry-After em 503, 406 negociável, corpo ausente para Accept incompatível/q=0, 418 preservado, retorno inválido 500 e resposta comprometida. O slice não exige infraestrutura externa.
- Primeira execução: 18 testes MVC, 1 falha no fixture de Retry-After, que tentava modificar headers imutáveis de ResponseStatusException e gerava UnsupportedOperationException antes da exceção esperada. Fixture corrigido para ErrorResponseException com headers mutáveis; não houve relaxamento de assertions ou alteração do status para esconder a falha.
- Validação final: `./mvnw -B clean verify` em `colaborador-service/`, JDK 21 via JAVA_HOME/PATH `/usr/lib/jvm/java-21-openjdk-amd64`, com permissão fora do sandbox para Docker. BUILD SUCCESS em 19,781s, término 07/12 15:27:36 -03:00. Surefire 3.5.6: 18 testes MVC; Failsafe 3.5.6: sete testes PostgreSQL 18.7 Testcontainers com @ServiceConnection/profile test; todos com 0 falhas, 0 erros, 0 ignorados. Relatórios em target/surefire-reports e target/failsafe-reports; log temporário `/tmp/portal-m0104-exceptions-verify.log`.
- Limites: o advice cobre exceções resolvidas no fluxo Spring MVC, não falhas fora dele, filtros externos, Security ou OAuth2; nenhuma dessas integrações foi implementada. Não há garantia de resposta JSON para cliente que a rejeita ou resposta já comprometida. Não implementados logs correlacionáveis/traceId, regras de domínio, migrações, persistência ou tarefas independentes. Avisos anteriores Mockito/Byte Buddy e ausência de migrações permanecem sem ocultação.
- Roteiro: item 26 confirmado com 4809e25 e item 27 acrescentado, preservando ordem e formato. Diff revisado e `git diff --check` aprovado. Sem commit ou push; pronto para revisão. Mensagem sugerida após aprovação: `feat: add global MVC exception handling`. Próxima etapa de logs correlacionáveis depende de autorização individual.

### 2026-12-07 — M01.04 / Simplificação do tratamento global de exceções

- Git inicial: `main`, HEAD `54b33c2`, árvore limpa. Implementação inicial confirmada no histórico local; nenhuma nova revisão remota alegada. M01.04 permanece EM ANDAMENTO; simplificação sem commit ou push.
- Alterados: AGENTS, README, contrato §2, progresso, roteiro, GlobalExceptionHandler e GlobalExceptionHandlerTest. Nenhuma alteração em infraestrutura, dependências, profiles ou nos sete testes integrados.
- Handler: 202 → 48 linhas, sem meta artificial. Mantidos handleUnexpectedException (fallback seguro e preservação de ErrorResponse) e handleExceptionInternal (sanitização e codigo). Removidos construtor/injeção de ContentNegotiationManager, createResponseEntity, acceptsJson, quality, instance, fieldErrors, as duas sobrecargas fieldError, specification e record ProblemSpec. Sem transferência da complexidade para outras classes.
- O Spring constrói a resposta, negocia mídia e protege respostas comprometidas. ProblemDetail fornece status e título HTTP; MVC 7.0.11 fornece instance sem query. Atribuição explícita de type=about:blank necessária para manter o campo na serialização observada. Detail fixo por segurança, sem reaproveitar mensagens/corpos internos. Códigos HTTP existentes e headers preservados; erros inesperados continuam 500 ERRO_INTERNO.
- Alterações comportamentais autorizadas: type agora about:blank, title padrão HTTP (ex.: Bad Request), detail genérico seguro nos demais status. Não retorna erros individuais de campos; implementação adiada até DTOs reais. Negociação nativa pode retornar application/problem+json para Accept text/plain e para exclusão q=0 com wildcard, em vez do corpo vazio anterior. Sem garantia universal para todo Accept; sem lógica manual para restaurar a política antiga.
- Justificativas dos ajustes nos testes: validação do corpo passa a conferir type/title nativos e ausência de erros individuais, mantendo rejeição de dados sensíveis; validação de parâmetros, incompatibilidade de tipo e parâmetro ausente passam a conferir ausência de erros individuais, mantendo 400/codigo e sanitização. Os três cenários de negociação agora conferem corpo ProblemDetail nativo e os mesmos status 406/500/400. Nenhum teste excluído; permanecem 18 cenários MVC, incluindo Allow, Accept, Retry-After, 418, retorno inválido 500 e resposta comprometida.
- Execução exploratória do slice (`./mvnw -B -Dtest=GlobalExceptionHandlerTest test`, JDK 21): 18 testes, 17 falhas, sem erros/ignorados. Evidenciou omissão de type quando não atribuído e os três corpos agora presentes pela negociação nativa. Type corrigido na implementação, sem remover a garantia do contrato; expectativas de campos/negociação ajustadas apenas no escopo autorizado. Uma chamada inicial ao wrapper na raiz retornou 127; corrigido diretório para colaborador-service.
- AGENTS incorpora KISS, YAGNI, SRP, DRY, responsabilidade rigorosa, mecanismos nativos e manutenção por outros desenvolvedores; evita cenários hipotéticos, soluções provisórias e engenharia excessiva. Roteiro preserva o histórico, confirma 54b33c2 no item 27 e acrescenta item 28; README e contrato distinguem implementação atual e campos/rastreamento futuros.
- Validação final própria: `./mvnw -B clean verify` em colaborador-service, JAVA_HOME/PATH do `/usr/lib/jvm/java-21-openjdk-amd64`, com acesso autorizado ao Docker fora do sandbox. BUILD SUCCESS em 24,450s, término 07/12/2026 21:59:25 -03:00. Surefire 3.5.6: 18 testes MVC; Failsafe 3.5.6: sete testes PostgreSQL 18.7/Testcontainers. Zero falhas, erros ou ignorados. Relatórios em target/surefire-reports e target/failsafe-reports; log `/tmp/portal-exceptions-simplification-verify.log`. Diff revisado e `git diff --check` aprovado.
- Limitações observadas: avisos Byte Buddy/Mockito e Flyway sem migrações reais permanecem. O mecanismo herdado emite WARN com a mensagem da exceção no cenário de resposta comprometida; a resposta HTTP permanece intacta e segura, mas sanitização de logs não faz parte desta entrega. Sem correlação de logs, domínio, Security/OAuth2 ou persistência antecipados. Próxima implementação independente depende de autorização. Pronto para revisão; sugestão de commit após aprovação: `refactor: simplify global MVC exception handling`. Nenhum commit ou push executado.

### 2026-12-07 — M01.04 / Logs correlacionáveis

- Git inicial: `main`, HEAD `7216f02`, árvore limpa. Refatoração anterior versionada e revisada conforme confirmação do usuário; commit conferido localmente, sem alegar revisão remota própria. M01.04 EM ANDAMENTO; logs concluídos tecnicamente, aguardando revisão/versionamento. Nenhum commit ou push.
- Fontes: AGENTS, ADR-011, arquitetura §12, segurança, contratos §2, operação §10, testes e roadmap M01.04. Conferidos documentação oficial Boot 4.1.3 (tracing, logging/ECS, propriedades e suporte de testes), POMs e metadados dos JARs efetivamente resolvidos. Referências: https://docs.spring.io/spring-boot/4.1/reference/actuator/tracing.html , https://docs.spring.io/spring-boot/4.1/reference/features/logging.html , https://docs.spring.io/spring-boot/4.1/appendix/application-properties/index.html e https://docs.spring.io/spring-boot/4.1/reference/testing/spring-boot-applications.html .
- Arquivos: pom.xml, application.yml, GlobalExceptionHandler.java, novo CorrelatedLoggingIT.java, README, contrato, progresso e roteiro. Preservados 18 testes MVC e sete integrados anteriores, profiles, banco, pool, migrações e infraestrutura. Nenhum filtro, gerador de IDs, wrapper, XML Logback, utilitário ou endpoint de produção novo.
- Dependências gerenciadas: starter OpenTelemetry 4.1.3; Micrometer Tracing/bridge OTel 1.7.3; SDK OpenTelemetry 1.62.0; SLF4J 2.0.20; Logback 1.5.38. Adicionado somente o suporte de teste necessário spring-boot-micrometer-tracing-test 4.1.3, para @AutoConfigureTracing com instrumentação real em SpringBootTest. Sem versões manuais ou bibliotecas redundantes de logging.
- Configuração: logging.structured.format.console=ecs, MDC traceId/spanId automático e timestamp UTC nativo. management.tracing.propagation.type=w3c. Desabilitados os exportadores específicos management.tracing.export.otlp.enabled, management.otlp.metrics.export.enabled e management.logging.export.otlp.enabled. Não desabilitados SDK, geração de IDs ou opção global management.tracing.export.enabled, que também controla propagação. Sampling padrão de 10% preservado, sem impedir correlação de spans não amostrados. Sem endpoint externo configurado.
- Handler: traceId só é copiado do span corrente real; ausência do tracer/contexto não cria ID artificial. ERROR para 5xx com mensagem fixa/codigo, sem Throwable, motivo interno, query, dados de request ou pessoais. Guard curto para resposta comprometida evita o WARN herdado com ex.toString; emite WARN fixo com RESPOSTA_COMPROMETIDA (apenas diagnóstico, não novo código HTTP) e retorna sem modificar o corpo. Contrato HTTP, status, headers, ProblemDetail e negociação nativa preservados.
- Três testes novos do Failsafe: geração real de IDs, correspondência ProblemDetail/log e isolamento de requisições sem contexto recebido; continuidade de traceparent W3C e independência da próxima requisição na mesma thread HTTP reutilizada; sanitização de erros 5xx, validação, JSON malformado e resposta comprometida. Console ECS analisado como JSON: timestamp UTC, serviço, nível, codigo, traceId/spanId e ausência de dados sensíveis fictícios. HTTP por porta aleatória com tracer nativo, sem mock de spans/contextos; controllers/DTOs reutilizados exclusivamente dos testes. PostgreSQL 18.7 via Testcontainers/@ServiceConnection independente do Compose.
- Execuções: chamada inicial ao wrapper na raiz retornou 127, corrigida para colaborador-service. dependency:resolve inicialmente impedido pelo cache Maven somente leitura no sandbox; reexecutado com autorização externa, BUILD SUCCESS. Primeiro clean verify executou 18 MVC e dez integrados: uma falha no teste novo W3C porque @AutoConfigureTracing(export=false) também desabilitava propagação. Corrigido para @AutoConfigureTracing padrão, mantendo exportadores específicos desabilitados como na aplicação; nenhum teste removido ou assertion de continuidade relaxada.
- Validação final própria: `./mvnw -B clean verify`, JAVA_HOME/PATH `/usr/lib/jvm/java-21-openjdk-amd64`, acesso autorizado fora do sandbox para cache/Docker. BUILD SUCCESS em 38,147s, término 07/12/2026 22:37:34 -03:00. Surefire 3.5.6: 18 testes; Failsafe 3.5.6: dez testes (sete anteriores e três novos). Zero falhas, erros ou ignorados. Relatórios em target/surefire-reports e target/failsafe-reports; log temporário `/tmp/portal-correlated-logging-verify.log`. `git diff --check` aprovado e diff revisado.
- Limites: não implementados Collector, OTLP ativo, Kafka, armazenamento/visualização ou dashboards. Cobertura de sanitização refere-se aos fluxos testados e logs do advice, não a todas as bibliotecas ou níveis DEBUG/TRACE. Não registrar stack traces internos deliberadamente; diagnóstico atual usa código/correlação. Logs fora de requisições podem não conter IDs. Permanecem avisos de instrumentação dinâmica Byte Buddy/Mockito, API obsoleta no teste integrado anterior e ausência de migrações reais, sem ocultação. Geração/continuidade HTTP testadas; instrumentação de clientes de saída/Kafka e exportação serão validadas nas respectivas etapas.
- README/contrato distinguem rastreamento real implementado, erros de campos ainda futuros e limites; roteiro confirma 7216f02 no item 28 e acrescenta item 29. Próxima ação: revisão/versionamento pelo usuário e avaliação da M01.04 com o mentor; nenhuma etapa independente iniciada. Mensagem sugerida após revisão: `feat: add correlated structured logging`.

### 2026-12-07 — M01.04 / Restrição dos endpoints Actuator e conclusão técnica

- Git inicial: `main`, HEAD `eb98075`, árvore limpa. Logs correlacionáveis versionados em eb98075 e revisão confirmada pelo usuário; sem nova revisão remota própria alegada. M01.04 permanece EM ANDAMENTO: divergência no critério estrito de health exige decisão antes da conclusão. M01 segue em andamento e M01.05 permanece PENDENTE, não iniciada.
- Fontes: AGENTS (KISS/YAGNI/SRP/DRY), ADR-011, arquitetura/segurança/operação, testes, requisitos/contratos aplicáveis e roadmap. Restrições futuras de rede, autenticação, probes e observabilidade externa não foram antecipadas.
- Cinco arquivos alterados: application.yml, ColaboradorServiceApplicationIT.java, README, progresso e roteiro. Única mudança na configuração de produção: management.endpoints.web.discovery.enabled=false. Preservadas exposição HTTP include=health, exclusão JMX=*, show-details=never, show-components=never e todas as demais propriedades. Sem classes de produção, filtros, controllers, dependências ou segurança personalizados.
- Testes: @AutoConfigureMockMvc oficial do Boot 4.1.3 aplicado ao ColaboradorServiceApplicationIT existente. Reutiliza contexto, profile test e PostgreSQL 18.7 Testcontainers/@ServiceConnection; não cria outro contexto ou servidor de teste. Sete métodos anteriores preservados. Três testes novos verificam: GET /actuator/health 200 com JSON estrito contendo exclusivamente status UP; 404 nas sete rotas /actuator, /actuator/env, /actuator/beans, /actuator/loggers, /actuator/metrics, /actuator/mappings e /actuator/info; propriedade efetiva management.endpoints.jmx.exposure.exclude=* no Environment. Não se alega teste de conectividade JMX ou isolamento de rede.
- Critérios M01.04: profiles e conexão externa por ambiente, pool Hikari, salvaguardas Flyway/Hibernate, UTC, convenção UUID documental, tratamento MVC, logs correlacionáveis e Actuator restrito entregues nos incrementos registrados. Inicialização, conexão PostgreSQL e configurações efetivas cobertas pelos testes. Migrações SQL reais de domínio e testes de geração/persistência UUID permanecem para M02 com entidades reais; nenhuma migração artificial criada.
- Primeira execução própria de clean verify: 18 testes MVC e 13 integrados executados, uma falha somente na expectativa Content-Type do health: Actuator respondeu seu JSON nativo versionado (application/vnd.spring-boot.actuator.v3+json), incompatível com a expectativa application/json. Ajustado o teste para solicitar explicitamente Accept application/json; preservados status e comparação JSON estrita, sem modificar produção para satisfazer o teste.
- Segunda execução própria: `./mvnw -B clean verify` com JDK 21 em colaborador-service e acesso autorizado ao Docker/cache fora do sandbox. BUILD FAILURE em 33,070s, término 07/12/2026 23:14:20 -03:00. Surefire: 18 aprovados. Failsafe: 13 executados, 12 aprovados e uma falha no JSON estrito do health por campo extra groups=[liveness,readiness]; nenhum erro ou teste ignorado. Log `/tmp/portal-actuator-verify.log` e relatórios target/failsafe-reports. Não se afirma conclusão técnica ou build aprovado.
- Causa comprovada: metadados spring-boot-health-4.1.3.jar e documentação oficial https://docs.spring.io/spring-boot/4.1/appendix/application-properties/index.html indicam management.endpoint.health.probes.enabled=true por padrão. show-details/show-components=never não removem groups. Solicitada decisão explícita: autorizar também probes.enabled=false para atender JSON somente status, ou aceitar groups nativo no critério. Não adicionada propriedade fora do escopo nem relaxado teste. `git diff --check` aprovado. README/progresso registram estado real; item 29 confirmado com eb98075 e item 30 em validação, sem hash inventado. Próxima ação: revisão/versionamento pelo usuário; M01.05 somente com autorização própria. Nenhum commit ou push.

### 2026-12-07 — M01.04 / Preservação das probes nativas e validação final

- Continuação autorizada da última etapa, sobre os cinco arquivos locais já alterados; HEAD permanece eb98075. O usuário decidiu preservar as probes nativas do Boot 4.1.3 e aceitar somente status/groups no health principal, sem desabilitar probes ou personalizá-las antes da M09. Resolução da divergência documentada acima; histórico das tentativas anteriores preservado.
- Ajustado o teste principal em ColaboradorServiceApplicationIT: 200, JSON com status UP, exatamente liveness/readiness sem ordem e apenas duas propriedades na raiz, com ausência explícita de details/components. Comparação JSON LENIENT permite ordem variável, e a cardinalidade da raiz impede propriedades extras; a comparação das listas continua exigindo o mesmo conteúdo/tamanho. Acrescentado um teste para as duas probes com 200 e JSON estrito apenas status UP. Preservados todos os métodos anteriores, os testes de 404/JMX e os testes MVC/logs.
- Nenhuma nova mudança em produção: permanece somente discovery.enabled=false no diff contra eb98075. Mesmo contexto MockMvc/Testcontainers, sem novas dependências, propriedades de probes, classes ou segurança. README e roteiro item 30 registram a decisão; item 29 mantém eb98075 confirmado. Migrações reais de domínio e persistência UUID ficam na M02, personalização operacional de probes na M09, M01.05 não iniciada.
- Validação final própria: `./mvnw -B clean verify` em colaborador-service, JAVA_HOME/PATH `/usr/lib/jvm/java-21-openjdk-amd64`, com acesso autorizado fora do sandbox ao Docker/cache Maven. BUILD SUCCESS em 29,019s, término 07/12/2026 23:21:29 -03:00. Surefire 3.5.6: 18 testes MVC; Failsafe 3.5.6: 14 testes (11 do contexto principal, incluindo sete anteriores e quatro de Actuator; três de logs). Zero falhas, erros ou ignorados. Log `/tmp/portal-actuator-native-probes-verify.log`; relatórios em target/surefire-reports e target/failsafe-reports. Diff revisado e `git diff --check` aprovado.
- Conclusão: critérios autorizados da M01.04 atendidos, incluindo configuração inicial, persistência real via Testcontainers, UTC, estratégia UUID documental, tratamento MVC/logs e Actuator restrito com probes padrão saudáveis. M01.04 CONCLUÍDA tecnicamente; revisão/versionamento desta última etapa pendentes. M01 segue EM ANDAMENTO, M01.05 permanece PENDENTE. Sem autenticação/isolamento de rede implementados ou alegados, sem personalização de probes; migrações reais permanecem na M02. Avisos de instrumentação dinâmica e ausência de migrações reais continuam registrados, sem ocultação. Sem commit ou push. Próxima ação somente revisão/versionamento; sugestão após aprovação: `test: verify restricted Actuator endpoints and native probes`.

### 2026-12-08 — M01.05 / Dockerfile multi-stage do colaborador-service

- Git inicial: `main`, HEAD `a7d4414`, árvore limpa. Conclusão/revisão da M01.04 confirmadas pelo usuário; commit local `feat: restrict actuator endpoints` conferido. Sem nova consulta remota ou alegação de push. M01.05 iniciada exclusivamente pelo Dockerfile, não pela tarefa inteira.
- Fontes: AGENTS, roadmap M01.05, arquitetura §14, segurança, testes, operação e ADR-013. Imagens verificadas nas fontes oficiais https://github.com/docker-library/docs/blob/master/eclipse-temurin/README.md e https://github.com/adoptium/containers e no registry Docker Hub por `docker buildx imagetools inspect`. Docker local 29.6.2, buildx 0.35.0, host linux/amd64. PostgreSQL 18.7 existente saudável, contêiner portal-colaborador-postgres-1 e rede portal-colaborador_default; outros serviços preservados.
- Criados colaborador-service/Dockerfile e .dockerignore; atualizados README, progresso e roteiro. POM, fontes/testes Java, profiles, Wrapper e Compose inalterados. Dockerfile de dois stages: JDK para Wrapper/build, JRE para runtime. POM/Wrapper copiados antes dos fontes, dependency:go-offline em camada própria; package -DskipTests não representa execução dos testes. COPY transfere só o JAR executável para runtime; usuário/grupo app 10001:10001, ENTRYPOINT exec java -jar, EXPOSE 8080. Sem profile, banco, bind, credenciais ou tuning JVM fixados.
- Bases oficiais Noble/Ubuntu 24.04, Temurin 21.0.13.1+2: eclipse-temurin:21.0.13.1_2-jdk-noble@sha256:43151467884a80872f6b3683c08969a8d07188ce3d0c357da52bb7e931c350c1; eclipse-temurin:21.0.13.1_2-jre-noble@sha256:d8c4be3c3bfbb003cf84ce7ad32dd73533cee8f21bd8a0a1f9a38eaddcdfd443. Digests de índices OCI multi-arquitetura, contendo linux/amd64 e linux/arm64/v8 (entre outros); sem platform fixo no Dockerfile. Compatibilidade ARM64 de execução não validada; somente manifestos verificados.
- .dockerignore exclui target, metadados Git/IDE, temporários, .env, credenciais/settings, configurações locais sensíveis e chaves/certificados privados, preservando fontes, POM e .mvn/mvnw. Contexto limitado a colaborador-service; não há COPY de .env ou diretório raiz do monorepo. Mvnw já possui permissão 755, preservada.
- Validação própria Maven: `./mvnw -B clean verify` em colaborador-service, JAVA_HOME/PATH `/usr/lib/jvm/java-21-openjdk-amd64`, permissão fora do sandbox para Docker/cache. BUILD SUCCESS em 34,591s, término 08/12/2026 13:17:49 -03:00. Surefire: 18 testes; Failsafe: 14; zero falhas, erros ou ignorados. Log `/tmp/portal-dockerfile-verify.log`; relatórios target/surefire-reports e target/failsafe-reports. Sandbox inicialmente negou Docker; consultas/execuções repetidas com autorização apropriada.
- Build real aprovado: `docker build --progress=plain -t portal-colaborador/colaborador-service:m0105-local colaborador-service`, log `/tmp/portal-dockerfile-build.log`. dependency:go-offline concluído em 2m46s; package em 4,081s, término 08/12 16:26:16Z, com "Tests are skipped" explícito. Primeiro build incluiu download das bases/dependências. Repetido somente após finalizar exclusões adicionais no .dockerignore: `/tmp/portal-dockerfile-build-final.log`, todas as camadas de instruções reutilizadas em cache. Nenhum teste foi alegado a partir do empacotamento Docker.
- Imagem local final `portal-colaborador/colaborador-service:m0105-local`, ID observado `sha256:4e69a0e2a4610f37d14b3b20a9850b088675f1606e6ebb5fbc917355a2947f86`; tamanho por docker image inspect 159812714 bytes (152,41 MiB), plataforma efetivamente construída/executada linux/amd64. Java runtime informa 21.0.13.1 LTS. ARM64 consta nos índices das bases, mas não foi construído ou executado; não se declara validação de runtime ARM64.
- Validação de runtime própria: `python3 /tmp/portal-validate-dockerfile.py` (orquestração temporária, sem arquivo auxiliar na imagem/repositório). `docker run -d --name portal-colaborador-m0105-validation --network portal-colaborador_default -p 127.0.0.1::8080 -e SERVER_ADDRESS=0.0.0.0 -e SPRING_PROFILES_ACTIVE=dev -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/colaborador_db -e SPRING_DATASOURCE_USERNAME=colaborador_user -e SPRING_DATASOURCE_PASSWORD portal-colaborador/colaborador-service:m0105-local`. Senha existente do usuário colaborador obtida do ambiente do PostgreSQL somente em memória e repassada ao ambiente do Docker CLI, sem valor em argumentos, arquivo ou saída. Não lido .env nem usadas credenciais administrativas para a aplicação.
- Startup conectado ao PostgreSQL existente confirmado por contexto/JPA/Flyway inicializados e GET http://127.0.0.1:32768/actuator/health: 200, status UP, groups liveness/readiness. Inspeção de porta confirma HostIp=127.0.0.1. `docker exec ... id`, id -u/-g e /proc/1/status confirmaram UID/GID 10001 e Java PID 1 não root. Bind 0.0.0.0 definido só externamente; default local em application.yml inalterado.
- Runtime inspecionado: command -v não encontra javac, mvn, gradle, gcc ou make; ausência de /app/mvnw, /workspace e cache /root/.m2 também verificada no filesystem exportado. Metadados da imagem (`docker image inspect`/history), export do filesystem e entradas do JAR foram examinados sem imprimir valores de credenciais; senha local usada na validação não encontrada. Escopo é inspeção de composição e da credencial conhecida, não scanner de vulnerabilidades ou garantia sobre segredos futuros. Configurações externas permanecem nos metadados do contêiner acessíveis ao administrador Docker, não incorporadas à imagem.
- Shutdown: `docker stop --time 30 portal-colaborador-m0105-validation`; logs confirmaram Graceful shutdown complete, exit 143 (SIGTERM), OOMKilled=false, sem término forçado. `docker rm portal-colaborador-m0105-validation` removeu somente o contêiner criado. ID do PostgreSQL conferido antes/depois e preservado; nenhum serviço reiniciado, banco recriado, volume removido ou Compose alterado. Relatório sanitizado `/tmp/portal-dockerfile-validation.json`. Imagem e cache local mantidos.
- Resultado: incremento Dockerfile concluído tecnicamente, aguardando revisão/versionamento. M01.05 continua EM ANDAMENTO por não abranger CI/qualidade restantes. Diff revisado; `git diff --check` aprovado, incluindo verificação dos novos arquivos sem staging. Mensagem sugerida após revisão: `build: add multi-stage Dockerfile for colaborador service`. Avisos anteriores de instrumentação dinâmica e ausência de migrações reais continuam sem ocultação; migrações ficam na M02.
- README documenta build e exemplo local com senha fornecida por variável de ambiente sem valor nos argumentos, bind externo SERVER_ADDRESS=0.0.0.0 e publicação exclusivamente loopback. Roteiro confirma a7d4414 no item 30 e acrescenta item 31. Sem JaCoCo, GitHub Actions, Trivy, SonarQube, Kubernetes ou deploy; sem commit ou push. Próxima implementação independente depende de autorização após revisão desta entrega.

### 2026-12-08 — M01.05 / JaCoCo e cobertura combinada

- Git inicial: `main`, HEAD `e9bf1d13825b9a15cbb845ca04fbe142bcbcd04e`, árvore limpa. Dockerfile concluído/versionado em e9bf1d1 e revisão remota explicitamente confirmada pelo usuário; confirmação também atualizada no cabeçalho, sem alegar nova inspeção remota pelo Codex.
- Fontes: AGENTS, ADR-010, 06-TESTES §12.1, roadmap M01.05 e documentação oficial JaCoCo (release https://github.com/jacoco/jacoco/releases/tag/v0.8.16 , https://www.jacoco.org/jacoco/trunk/doc/maven.html , prepare-agent-mojo.html e report-mojo.html no mesmo diretório). A documentação trunk exibe versão SNAPSHOT, que não foi adotada. Boot 4.1.3 parent/BOM locais e POM efetivo não gerenciam JaCoCo; fixada versão estável 0.8.16, compatível com Java 21 e Maven 3.9.12 e resolvida efetivamente no build.
- Quatro arquivos alterados: pom.xml, README, progresso e roteiro. Sem mudanças em Java, testes, Dockerfile, dependências de aplicação ou infraestrutura. POM acrescenta apenas jacoco-maven-plugin: prepare-agent (initialize padrão) com append=true e report explicitamente em verify, formatos HTML/XML. Arquivo padrão target/jacoco.exec compartilhado; sem merge separado, check/minimum ou exclusões. M01.05 continua EM ANDAMENTO; incremento JaCoCo concluído tecnicamente, aguardando revisão/versionamento.
- Configuração efetiva: `./mvnw -B help:effective-pom -Doutput=/tmp/portal-jacoco-effective-before.xml` e descritores dos plugins 3.5.6 confirmam ausência de argLine explícito herdado, consumo nativo de ${argLine}, forkCount=1 e reuseForks=true. Configurações Surefire/Failsafe preservadas integralmente, incluindo classesDirectory efetivo do Failsafe, seleção Test/IT e execução sem duplicação. O agente prepara argLine com -javaagent e destfile=target/jacoco.exec,append=true, comprovado no log. Nenhum argumento existente foi substituído. Sandbox inicialmente impediu escrita no cache Maven na consulta de POM; reexecutada com autorização fora do sandbox, com sucesso.
- Única execução dos testes nesta etapa: `./mvnw -B clean verify` em colaborador-service, JAVA_HOME/PATH `/usr/lib/jvm/java-21-openjdk-amd64`, acesso autorizado ao cache Maven/Docker fora do sandbox. BUILD SUCCESS em 34,817s, término 08/12/2026 14:43:23 -03:00. Surefire 3.5.6: 18; Failsafe 3.5.6: 14 (três de logs e 11 do contexto principal). Total 32 testes, zero falhas, erros ou ignorados. Nenhum teste novo ou alterado. Log `/tmp/portal-jacoco-verify.log`; relatórios target/surefire-reports e target/failsafe-reports. Report 0.8.16 executado após Failsafe verify, sem erros de instrumentação ou classes incompatíveis.
- Contribuição efetiva das duas suítes: leitura dos blocos/sessões de target/jacoco.exec e do XML/HTML, sem rerodar testes. Sessão Surefire 17:42:54–17:43:00 UTC contém GlobalExceptionHandlerTest executado; sessão Failsafe 17:43:02–17:43:23 UTC contém CorrelatedLoggingIT e ColaboradorServiceApplicationIT executados. Duas sessões também no XML. No GlobalExceptionHandler, Surefire cobre 29 probes e Failsafe 26; seis exclusivas do Surefire, três exclusivas do Failsafe, união de 32. Assim não basta a presença de um arquivo: ambas as suítes efetivamente instrumentam produção e acrescentam cobertura. Probes não equivalem a linhas nem a quantidade de testes. Inspeção temporária `/tmp/portal-jacoco-evidence.py`, resultado `/tmp/portal-jacoco-evidence.json`; nenhum utilitário acrescentado ao projeto.
- Cobertura real combinada, contadores de raiz do XML: linhas 32 cobertas / 35 totais, três não cobertas, 91,43%; branches 21 cobertos / 24 totais, três não cobertos, 87,50%. Abrange ambas as classes de produção: GlobalExceptionHandler (31/32 linhas e 21/24 branches) e ColaboradorServiceApplication (1/3 linhas). Sem filtros/exclusões artificiais ou testes criados para subir percentuais. Metas obrigatórias de negócio ainda inaplicáveis: configurar no primeiro incremento com código de negócio conforme §12.1, não confundir este baseline com cobertura funcional/Sonar em código novo.
- Artefatos locais/ignorados pelo Git: colaborador-service/target/jacoco.exec; HTML target/site/jacoco/index.html; XML target/site/jacoco/jacoco.xml; sessões/classes em target/site/jacoco/jacoco-sessions.html. Clean evita acumular dados de execuções antigas; append atual combina JVMs sequenciais dos plugins. Novo modelo de forks/paralelismo exigirá rever a coleta; verify interrompido por falhas não garante relatório atualizado. Avisos anteriores Byte Buddy/Mockito e ausência de migrações reais permanecem sem ocultação.
- README documenta uso, métricas e limites; roteiro confirma e9bf1d1 no item 31 e acrescenta item 32. Diff revisado e `git diff --check` aprovado. Sem GitHub Actions, Trivy, SonarQube, commit ou push. Próxima ação: revisão/versionamento; próxima implementação independente somente sob autorização. Mensagem sugerida após revisão: `build: add combined JaCoCo coverage reports`.

### 2026-12-08 — M01.05 / GitHub Actions e CI inicial

- Git inicial: `main`, HEAD `7f63a780abb3b01e316d320f13918812d501ef79`, árvore limpa. JaCoCo concluído/versionado em 7f63a78, revisão remota confirmada pelo usuário e atualizada no cabeçalho; não alegada nova revisão remota própria do projeto. Aproveitadas evidências anteriores de 32 testes aprovados (18 Surefire, 14 Failsafe), 91,43% linhas/87,50% branches. Nenhum teste Maven repetido.
- Fontes: AGENTS, 06-TESTES §12.2, ADR-013, roadmap M01.05 e fontes oficiais das Actions. Criado somente .github/workflows/colaborador-ci.yml; atualizados README, progresso e roteiro. Sem mudança de Java, POM, Dockerfile, infraestrutura, branches/proteção/checks remotos ou credenciais. M01.05 permanece EM ANDAMENTO; workflow implementado localmente, ainda sem validação de execução remota.
- Workflow Colaborador Service CI: push à main, pull_request direcionado à main e workflow_dispatch; único job build-and-test, nome Build and Test, ubuntu-24.04 hospedado, timeout 15 minutos, contents:read. Checkout persist-credentials=false; Temurin 21/cache Maven com cache-dependency-path=colaborador-service/pom.xml; ./mvnw -B clean verify no diretório do serviço. Sem matrizes, filtros de caminhos, services, Compose, pull_request_target, continue-on-error, runners privados ou credenciais de cloud. Testcontainers usará Docker do runner; não se considera o runner remoto testado nesta sessão.
- Versões/SHAs verificados por consultas GET ao conector GitHub, referências oficiais git/ref/tags e action.yml/README nos commits resolvidos: checkout v7.0.1 → 3d3c42e5aac5ba805825da76410c181273ba90b1; setup-java v6.3.0 → d1374f8ac74474200d16ef8ecee22c7ae7a51880; upload-artifact v7.0.2 → cf430e030ddbb5b0abf93d22962f4752f3646cd9. SHAs completos fixados no YAML e versões comentadas. Todos usam Node 24; requisitos de runner compatíveis com hospedagem GitHub atual, permanecendo a execução concreta pendente. Fontes: https://github.com/actions/checkout/releases/tag/v7.0.1 , https://github.com/actions/setup-java/releases/tag/v6.3.0 e https://github.com/actions/upload-artifact/releases/tag/v7.0.2 .
- Relatórios: etapa após verify bem-sucedido exige presença de XMLs Surefire/Failsafe e arquivos HTML/XML JaCoCo não vazios. Artifact colaborador-service-reports retido por 14 dias, somente target/surefire-reports/, target/failsafe-reports/ e target/site/jacoco/. Upload com always() preserva arquivos disponíveis após falha; if-no-files-found=warn não converte falha do Maven em sucesso. JaCoCo pode não existir quando verify é interrompido; em sucesso, ausência obrigatória reprova a checagem. Sem upload de .env, workspace ou cache Maven; arquivos ocultos não incluídos por padrão. Não adicionados secrets ao contexto dos testes.
- Ferramenta temporária: actionlint 1.7.12 estável, release oficial https://github.com/rhysd/actionlint/releases/tag/v1.7.12 . Asset linux_amd64 obtido em /tmp, SHA-256 8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8 conferido contra digest do asset oficial pela API. Download no sandbox falhou por DNS; repetido com autorização fora do sandbox, concluído. Sem dependência permanente ou nova Action de lint no workflow.
- Validações próprias: `/tmp/portal-actionlint-1.7.12 -version`; `/tmp/portal-actionlint-1.7.12 .github/workflows/colaborador-ci.yml` aprovado, sem diagnósticos. ShellCheck não disponível; análise adicional ShellCheck não executada. Bash -n e execução da etapa Verify required reports aprovados com relatórios locais já existentes; cenário temporário com XML JaCoCo ausente retornou falha esperada. Não foram rerodados testes ou removidos relatórios reais. Revisão manual confirmou eventos, permissões, versões/SHA, cache, ordem/condições e limites de paths de upload. `git diff --check` aprovado, incluindo arquivo novo sem staging.
- Limitação explícita: CI remoto NÃO EXECUTADO/NÃO APROVADO. Somente após revisão, commit/push pelo usuário, conferir job no GitHub, execução dos 32 testes, relatórios completos/artifact e retenção. M01.05 não encerrada por lint estático; scanners/Sonar continuam pendentes. Sem Trivy, SonarQube, CD, publicação de imagens, deploy, commit ou push. Roteiro confirma 7f63a78 no item 32 e acrescenta item 33. Mensagem sugerida após revisão: `ci: add colaborador service build and test workflow`.

### 2026-12-08 — M01.05 / Trivy e análise de segurança

- Git inicial: `main`, HEAD `bd6ad3c5bc85f303b86c19cdbae7f447a6bb9c5a`, árvore limpa. Revisão remota confirmada pelo usuário; run 48180917490 bem-sucedido com 32 testes aprovados, relatórios obrigatórios verificados e artifact 16227640428 publicado/retido por 14 dias. Evidência reportada pelo usuário, sem alegar nova execução remota própria. Referência: https://github.com/chmoreira12/portal-colaborador/actions/runs/48180917490 . Não repetidos testes Maven.
- Fontes: AGENTS, ADR-010/013, 06-TESTES §12.2, roadmap e segurança aplicáveis; release oficial https://github.com/aquasecurity/trivy/releases/tag/v0.77.0 , metadados dos assets via API GitHub, checksums oficiais e help do binário efetivo. Trivy 0.77.0 release estável, binário Linux-64bit; SHA-256 c9504e6ff8184b91e8e7266c84ad8538f76347f1e5488e07cb083855883cd9a6 conferido contra digest da API e arquivo oficial de checksums. Instalação temporária /tmp/portal-trivy-0.77.0; nenhuma dependência permanente ou script remoto executado sem verificação.
- Alterados somente .github/workflows/colaborador-ci.yml, README, progresso e roteiro. Mantidos job Build and Test, runner hospedado, permissões contents:read, Actions/SHAs existentes, cache Maven, verify/testes/JaCoCo e artifact anterior. Timeout ajustado 15→30 minutos para download inicial das bases e construção da imagem. Novos passos instalam binário verificado, constroem imagem local e executam gates HIGH/CRITICAL com exit-code=1; erros ou achados de qualquer scan preservam resultado final não zero, sem continue-on-error. Sem supressões, ignore-unfixed, exclusões de vulnerabilidade, Sonar, CD, publicação ou deploy.
- Filesystem CI preparado por git archive HEAD em diretório temporário; alvo somente versionados, incluindo POM, Dockerfile e configurações suportadas. Scans vuln e misconfig/secret separados. Imagem colaborador-service:ci construída pelo Dockerfile existente; vuln os/library (Java empacotado) e secret separados. Download explícito prévio das bases vuln/Java em cache temporário novo, sem flags de skip; falha de atualização aborta o passo. Scans de configuração obedecem aos formatos suportados nativamente; não se alega suporte a formatos não reconhecidos.
- Segurança das saídas: relatórios de vulnerabilidades em table; template de misconfig/secret emite somente ID/RuleID e severidade, sem Match/Code ou trecho sensível. Artifact adicional colaborador-service-security com retenção 14 dias e always(); upload anterior de testes/cobertura preservado integralmente. Sem upload de .env, bases/caches ou JSON bruto de segredos. Não criadas credenciais nem solicitados tokens/cloud.
- Validação local: cópia /tmp/portal-trivy-source-no18eo4c feita somente de git ls-files, preservando alterações autorizadas e permissões; .env reais e symlinks externos rejeitados, .env.example versionado mantido. Não lidos .env reais ou caches pessoais. Scanner roda em contêiner temporário com binário oficial montado readonly, alvo /scan readonly e cache isolado /tmp/portal-trivy-cache-8oprj6u6; HOME/caches do host não montados. Acesso Docker limitado operacionalmente à imagem autorizada, sem modificar serviços existentes. Orquestração temporária /tmp/portal-run-trivy.py, sem script permanente no projeto.
- Imagem atual construída a partir da cópia com Dockerfile/POM/fontes existentes: portal-colaborador/colaborador-service:trivy-local; build real aprovado, log /tmp/portal-trivy-image-build.log. Empacotamento manteve skipTests; não é nova evidência de execução de testes. Naquele ponto as bases/scans ainda estavam em execução; as interrupções e a mudança posterior de estratégia estão registradas abaixo. Não representa execução local em andamento atualmente.
- Workflow aprovado no actionlint 1.7.12; git diff --check aprovado. Roteiro confirma bd6ad3c no item 33 e acrescenta item 34. Validação definitiva do novo CI somente após push pelo usuário. M01.05 EM ANDAMENTO; nenhum commit ou push. Achados bloqueantes exigirão decisão do mentor antes de qualquer mudança em dependências, Dockerfile ou infraestrutura.

### 2026-12-08 — M01.05 / OOMs e transferência da validação Trivy para o GitHub

- Decisão explícita do usuário: preservar a implementação e alterar somente a estratégia de validação. Proibidos novos downloads de bases, scans, builds Docker ou testes Maven locais; validação pesada definitiva no runner GitHub após revisão, commit e push pelo usuário. Esta sessão executou somente inspeções/validações estáticas e baixou novamente apenas actionlint (aproximadamente 2,24 MiB, não uma base Trivy).
- Diagnóstico preservado das inspeções anteriores: máquina com 7,1 GiB de RAM e 4 GiB de swap; antes do reboot, swap perto de 3,9 GiB e /tmp (tmpfs de 3,6 GiB) com aproximadamente 3,4 GiB ocupados pelo cache. Kernel confirmou OOM global encerrando IntelliJ às 21:02:06 e Chrome às 20:38:56; confirmou OOM de cgroup encerrando sha256sum às 21:16:46 e 21:24:40. Segundo travamento/reboot forçado reportado pelo usuário; não houve log posterior comprovando a causa exata desse último travamento. Não atribuir toda a causa exclusivamente ao Trivy sem evidência.
- Última etapa comprovada antes da interrupção: cálculo de hashes na realocação do cache, interrompido por sinal 9. Destino colaborador-service/target/trivy-validation/cache vazio após reboot; sem cópia íntegra confirmada. Somente binário, tar de instalação e auditoria parcial sobreviveram no SSD. Origem em tmpfs, bases, cópia de source e relatórios brutos em /tmp desapareceram com reboot (início do sistema 21:39:51). Não tentar recuperar bases a partir de hashes parciais nem tratar arquivos de auditoria como cache válido. Não houve limpeza de volumes, reconstrução ou reinício de serviços pelo Codex.
- Evidência reportada da sessão anterior: image-vuln retornou exit 0 e relatório então inspecionado indicava zero HIGH/CRITICAL para Ubuntu/OS e Java/JAR. Relatório bruto perdido; resultado não foi reexecutado nem é aprovação atual de todos os gates. Source-vuln/source-security falharam com Maven Central HTTP 429 e Retry-After=1795s; image-security falhou no template .Results. Portanto nenhum resultado válido de aprovação de filesystem, misconfig ou secret foi obtido. Não há identificadores/fixes HIGH/CRITICAL a registrar a partir do scan de imagem reportado; não presumir ausência no filesystem não validado.
- Workflow revisado: mantidos binário 0.77.0/checksum fixo, job/permissões/Actions, Maven/cache/JaCoCo, quatro gates HIGH/CRITICAL com exit-code=1, ausência de ignore-unfixed e --ignorefile vazio (supressões desabilitadas). Template corrigido usa {{range .}}, lista raiz observada no erro anterior, e emite apenas Severity/ID/RuleID, sem Match/Code/trechos/valores; runtime dessa correção ainda pendente. Vulnerabilidades detalhadas separadas em table. Ambos os artifacts continuam always()/14 dias; dados brutos de segredos e bases não são publicados. Qualquer scan não zero mantém exit final 1; falhas de atualização abortam o passo nativamente.
- Recursos: timeout do job mantido em 30 minutos para build/download inicial das bases e scans (base Java observada tinha cerca de 966 MiB); timeout Trivy 15m. Acrescentados --parallel 1 aos quatro scans e TMPDIR=$RUNNER_TEMP/trivy-tmp, criado antes dos downloads. Cache/source/reports/TMPDIR distintos em armazenamento do runner, fora do alvo versionado preparado por git archive. Não há modo offline, loops para contornar 429 ou mascaramento de dependências não resolvidas: verify preenche Maven do runner, e eventual 429 residual reprova a execução, respeitando Retry-After antes de nova tentativa autorizada. Duração/consumo reais e conclusão dos gates só poderão ser confirmados no GitHub; timeout não implica aprovação.
- Validações estáticas próprias: actionlint 1.7.12 baixado oficialmente, SHA-256 do tar conferido (8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8), execução sem diagnósticos; bash -n nos passos run; git diff --check aprovado. ShellCheck não instalado, análise adicional não executada. Nenhum novo build, scan ou teste Maven. Preservadas evidências do CI inicial bd6ad3c/run 48180917490 com 32 testes e artifact 16227640428/14 dias, conforme usuário.
- README, resumo atual e roteiro item 34 atualizados, sem criar novo incremento independente. M01.05 permanece EM ANDAMENTO; implementação pronta para revisão estática, mas scans pendentes NÃO APROVADOS. Somente após revisão, commit/push pelo usuário: validar bases atualizadas, resolução completa de dependências, gates e artifacts seguros no novo run; reportar bloqueios e aguardar mentor antes de alterar dependências/Dockerfile/infraestrutura. Arquitetura, Java, POM, Dockerfile e infraestrutura inalterados; sem Sonar, CD, publicação, deploy, commit ou push.

### 2026-12-09 — M01.05 / SonarQube Cloud e autenticação OIDC

- Estado: EM ANDAMENTO. Git inicial em main, HEAD `4838bf1e16d8eed49044db99dbf6d81f1bfefc28`, árvore inicialmente limpa. Commit `4838bf1` e run [48204479031](https://github.com/chmoreira12/portal-colaborador/actions/runs/48204479031) aprovados conforme contexto confirmado pelo mentor: segunda tentativa, sem alterações no código, gates Trivy sem bloqueios HIGH/CRITICAL. Evidência reportada, sem alegar execução remota própria. Supera as pendências de validação Trivy dos registros anteriores; os episódios de OOM e perda do cache/relatórios permanecem históricos.
- Consultados AGENTS, ADR-010/013, 06-TESTES §12.1/12.2, roadmap e documentos pertinentes; workflow, POM e testes inspecionados. Alterados exclusivamente workflow, README, progresso e roteiro. Preservados Java/POM/Dockerfile/infraestrutura, job Build and Test, Temurin 21, Wrapper 3.9.12, cache, verify/Surefire/Failsafe/Testcontainers/JaCoCo, Trivy e uploads always()/14 dias. M02/CD/deploy não iniciados.
- [Auth Action oficial v1.2](https://github.com/SonarSource/sonarqube-auth-action/tree/v1.2), SHA `b372e2c2930aadfcc4f4399446da1e12772709ad`, tag/release/action.yml conferidos nas fontes oficiais; Node 24 compatível com runner ubuntu-24.04. Checkout fetch-depth=0 e persist-credentials=false. Permissões contents:read e id-token:write no job (GitHub não oferece escopo de permissão por passo). Sem token permanente: export-env=false; token temporário mascarado, por projeto e válido por 30 minutos, passado somente ao ambiente do passo Sonar junto aos outputs organization/project-key. Sem upload do token ou diretório de trabalho do scanner.
- Auth/análise após Trivy, condicionados ao sucesso anterior, antes dos uploads preservados. PRs de forks omitem Sonar/OIDC: GitHub não concede id-token:write nesses eventos e não há fallback privilegiado. Demais gates permanecem ativos; sem pull_request_target. No Free, análise na main e PRs internos com destino main; dispatch fora da main omite apenas Sonar. Projeto importado e análise automática desativada conforme mentor; [Secretless analysis disponível inclusive no Free](https://www.sonarsource.com/products/sonarqube/cloud/whats-new/), sem custo adicional. Habilitação na organização/vínculo do projeto são pré-requisitos da Action a confirmar na execução; configurações remotas não alteradas.
- [SonarScanner for Maven](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/scanners/sonarscanner-for-maven) **5.8.0.7211** explicitamente fixado no goal direto, sem fase de build/testes adicional nem alteração do POM. Inspeção estática dos JARs publicados no Maven Central: META-INF/maven/plugin.xml de 5.8 declara requiredMavenVersion=3.6.3 e requiredJavaVersion=11; compatível com Maven 3.9.12/Java 21. Versão estável mais recente 5.9.0.7382 não adotada: descritor efetivo exige Maven 3.10.0. Nenhum scanner Maven foi executado localmente.
- Importação configurada de target/site/jacoco/jacoco.xml combinado. sonar.qualitygate.wait=true, timeout=600 segundos, sem continue-on-error/exclusões/supressões; falha/reprovação do gate mantém pipeline reprovado. Sonar way nativo e aplicabilidade conforme 06-TESTES §12.1/12.2, sem modificar limites ou confundir baseline de cobertura com código de negócio. Timeout do job 30→40 minutos para acrescentar margem de análise/espera às verificações anteriores; duração real a observar no runner.
- Achado consultado sem autenticação na API pública SonarCloud (issues/search e rules/show): issue `AaJaz72xMqMWYcCKvrO9`, regra `githubactions:S6506`, VULNERABILITY/MAJOR, OPEN; `.github/workflows/colaborador-ci.yml`, linha 49 da análise inicial. Regra: “HTTPS should be enforced on HTTP clients following redirects”, no cliente HTTP da instalação Trivy. [Achado público](https://sonarcloud.io/project/issues?id=chmoreira12_portal-colaborador&issues=AaJaz72xMqMWYcCKvrO9&open=AaJaz72xMqMWYcCKvrO9). Não houve acesso a credenciais pessoais, correção fora do escopo ou supressão; avaliação/remediação dependem do mentor. A numeração de linha pertence à análise inicial, não ao diff atual.
- Validação própria exclusivamente estática: actionlint 1.7.12 oficial com SHA-256 `8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8` conferido; workflow aprovado sem diagnósticos. Sintaxe dos seis blocos shell conferida com bash -n (sem executar comandos); git diff --check aprovado. ShellCheck ausente, análise adicional não executada. Ferramentas/descritores temporários, sem dependência permanente no projeto.
- Evidências anteriores reaproveitadas: 32 testes aprovados (18 Surefire, 14 Failsafe), cobertura combinada JaCoCo de 91,43% linhas e 87,50% branches em 7f63a78, e aprovação remota Trivy reportada acima. Nenhum teste Maven, build Docker, scan Trivy ou análise Sonar local repetido; sem servidor Sonar local. Essas evidências não comprovam a nova integração remota.
- Pendências: revisão pelo mentor, commit/push pelo usuário, autenticação OIDC real, análise, importação efetiva do XML e Quality Gate no GitHub, avaliação do achado e eventuais novos achados. M01.05 permanece EM ANDAMENTO até aprovação definitiva; nenhum commit/push nesta sessão. Roteiro confirma 4838bf1 no item 34 e acrescenta item 35 com commit pendente. Sugestão após revisão: `ci: integrate SonarQube Cloud with OIDC`.

### 2026-12-09 — M01.05 / Restrição HTTPS do download Trivy e revisão OIDC

- Estado: correção local implementada, resolução remota de S6506 ainda NÃO CONFIRMADA; M01.05 EM ANDAMENTO. Branch main, HEAD 4838bf1e16d8eed49044db99dbf6d81f1bfefc28; quatro arquivos da integração Sonar já alterados no início, preservados integralmente no escopo autorizado. Sem commit/push.
- Causa confirmada por inspeção de git show 4838bf1:.github/workflows/colaborador-ci.yml: linha 49 usava curl --location sem restrição de protocolo. Metadados oficiais consultados anteriormente na API pública (arquivo temporário preservado) identificam githubactions:S6506, “HTTPS should be enforced on HTTP clients following redirects”, MAJOR. A [publicação oficial Sonar](https://community.sonarsource.com/t/7-additional-new-rules-to-clean-your-dockerfiles/88412) descreve o risco de downgrade para texto claro; o [manual curl](https://curl.se/docs/manpage.html#--proto-redir) confirma as opções de restrição. Nova consulta direta à API SonarCloud indisponível por falha DNS, inclusive fora do sandbox; não foi inventado retorno remoto atualizado.
- Workflow: acrescidos exclusivamente --proto '=https' e --proto-redir '=https' ao curl, permitindo só HTTPS na transferência/redirecionamentos. Preservados URL, Trivy 0.77.0, checksum c9504e6ff8184b91e8e7266c84ad8538f76347f1e5488e07cb083855883cd9a6, retry, fail, location e demais configurações. Sem supressão, falso positivo ou alteração do estado remoto do achado.
- Revisão OIDC com [documentação oficial da Auth Action v1.2](https://github.com/SonarSource/sonarqube-auth-action/tree/v1.2#security): contents:read preservado; id-token:write no job é o menor escopo suportado mantendo job único, mas todos os passos desse job compartilham a capacidade de solicitar OIDC. Não concede escrita no repositório. Condição existente permite main/PR interno e exclui forks; GitHub também nega id-token:write nesses PRs conforme documentação da Action. Sem pull_request_target/fallback privilegiado; demais gates mantidos. Token Sonar temporário e mascarado somente no ambiente da análise via export-env=false, sem token permanente ou publicação em artifacts. PRs internos pressupõem contribuidores confiáveis; configuração OIDC preservada, sem expansão de privilégios.
- README atualizado com causa, correção e limites de OIDC; roteiro acrescenta item 36 em ordem cronológica, preservando item 35 e histórico. Validações próprias: actionlint 1.7.12 sem diagnósticos, bash -n dos seis blocos shell aprovado (sem execução) e git diff --check aprovado. Nenhum build, teste ou scan pesado executado; download Trivy não repetido.
- Próxima ação: revisão/versionamento pelo usuário e execução remota para confirmar autenticação, análise, importação JaCoCo, Quality Gate e resolução definitiva do achado. Não considerar a correção local como aprovação Sonar. Commit desta correção ainda pendente.

### 2026-12-09 — M01.05 / Diagnóstico CVE-2026-136270 e proposta de remediação

- Git inicial: main, HEAD `8dea57a8a1a681e9450a8e265e57dc18f3b327c5`, árvore limpa. git show confirma integração Sonar/OIDC e restrição HTTPS nesse commit; itens 35/36 do roteiro recebem a referência, sem afirmar revisão remota não reportada. Último commit com revisão remota confirmada no cabeçalho preservado; HEAD atual não equivale a revisão aprovada.
- [Run 48354197574](https://github.com/chmoreira12/portal-colaborador/actions/runs/48354197574), commit 8dea57a, diagnóstico confirmado pelo mentor (não execução própria): 32 testes aprovados, imagem construída, bases Trivy atualizadas, POM/JAR sem bloqueios, segredos/configurações sem achados. Trivy reprovado por CVE-2026-136270 HIGH em libc-bin/libc6/locales 2.39-0ubuntu8.12, correção 2.39-0ubuntu8.13. OIDC, análise Sonar e Quality Gate NÃO EXECUTADOS em razão do gate anterior. Aprovação anterior em 4838bf1 permanece histórica e não aprova o estado atual.
- [USN-9730-1](https://ubuntu.com/security/notices/USN-9730-1) consultado diretamente: publicado em 08/12/2026, correção libc6 Noble 2.39-0ubuntu8.13; CVE envolve OUTPUT_CHARSET em programas AT_SECURE e possibilidade de elevação local de privilégios. Nenhuma supressão, ignore-unfixed ou redução de severidade.
- Consultados AGENTS, progresso, roadmap, ADR-010/013 e diretrizes de testes/operação. Metadados públicos consultados por HTTPS (API Docker Hub /v2/repositories/library/eclipse-temurin/tags/<tag>) e catálogo oficial docker-library/official-images; sem pull/build/execução de imagem ou download de camadas. Consulta inicialmente bloqueada por DNS no sandbox, realizada com autorização fora dele. Tags versionadas e aliases Java 21/Noble ainda apontam para os digests já fixados. Índices atualizados em 04/12; imagens AMD64/ARM64 publicadas em 02/12, antes do aviso. Não identificada base corrigida nas referências consultadas; não se inventa novo digest nem se alega inspeção dos pacotes de uma imagem nova.

| Stage / tag versionada (alias consultado) | Digest do índice, igual ao Dockerfile | AMD64 | ARM64 |
|---|---|---|---|
| build / 21.0.13.1_2-jdk-noble (21-jdk-noble) | sha256:43151467884a80872f6b3683c08969a8d07188ce3d0c357da52bb7e931c350c1 | sha256:abf9481575ec50158e91bca2e040d1b2084a19d1489a8be3ec5867ecb24dc902 | sha256:a14e5d52d41c864d4ca5fdea9d31d3f09efc2c4114a6f53c182204153ee6e73c |
| runtime / 21.0.13.1_2-jre-noble (21-jre-noble) | sha256:d8c4be3c3bfbb003cf84ce7ad32dd73533cee8f21bd8a0a1f9a38eaddcdfd443 | sha256:4f118fe06b935715b14d033eeb156ceaf9cbd5707ef6d0d668aa9c9159f8a5ef | sha256:25a91951d0d1baa17329ed6989a83e802dea0dda7a4655c6004b820aadefb269 |

- Proposta concreta NÃO IMPLEMENTADA: após decisão do mentor, APT oficial com atualização pontual de libc-bin/libc6/locales para 2.39-0ubuntu8.13 nos dois stages, antes dos comandos existentes; sem upgrade geral. Resolver coerentemente eventuais dependências glibc já instaladas (como libc6-dev/libc-dev-bin no JDK), sem force/ignorar erros; limpar listas APT na mesma camada. Manter tag+digest, Java 21/Noble, multi-stage, usuário 10001:10001 e configurações existentes. Disponibilidade/resolução por arquitetura ainda não validadas; build e gates somente no runner após autorização/implementação. Alternativa: aguardar rebuild oficial e repetir somente consulta estática dos digests.
- Alterados apenas README, progresso e roteiro (item 37 de diagnóstico, sem alegar remediação concluída). Dockerfile/workflow/POM/infraestrutura inalterados. Verificações próprias: git status, rev-parse HEAD, show do commit, leitura estática e comparação das tags/digests/arquiteturas; git diff --check aprovado. Nenhum build Docker, teste Maven ou scan pesado local; sem commit/push.
- M01.05 EM ANDAMENTO. Próxima ação exige decisão do mentor sobre atualização APT pontual ou espera da base oficial, conforme instrução explícita do usuário nesta tarefa. Não implementar a alternativa por inferência. Após implementação/revisão/commit/push pelo usuário, CI deverá comprovar correção glibc, demais gates Trivy e execução efetiva OIDC/Sonar/JaCoCo/Quality Gate.

### 2026-12-09 — M01.05 / Aplicação da remediação pontual glibc autorizada

- Continuação do diagnóstico anterior, com autorização explícita do usuário para a alternativa APT; substitui a pendência de decisão, sem apagar seu histórico. main/HEAD 8dea57a8a1a681e9450a8e265e57dc18f3b327c5 preservados; README/progresso/roteiro já alterados no início. Dockerfile agora modificado exclusivamente para remediar CVE-2026-136270 nos dois stages. M01.05 EM ANDAMENTO, validação definitiva pendente no GitHub.
- Mantidas exatamente as duas referências Temurin Java 21/Noble com seus digests e as demais instruções originais, incluindo Wrapper, empacotamento, COPY, usuário 10001:10001 e ENTRYPOINT. Acrescentado um RUN autocontido após cada FROM; a atualização do stage build não corrige o runtime, que tem base independente.
- Seleção por dpkg-query dos pacotes com origem glibc e estado installed, mantendo nomes qualificados por arquitetura quando aplicável. Inclui libc-bin/libc6/locales presentes e pacotes relacionados instalados, como libc6-dev/libc-dev-bin, evitando instalar membros ausentes da família. Seleção vazia falha. APT install --only-upgrade --no-install-recommends --no-remove atualiza somente essa família e resolve dependências normalmente; sem upgrade geral, repositórios externos, remoções forçadas ou desativação de integridade. Consultadas as referências oficiais [APT](https://manpages.debian.org/bookworm/apt/apt-get.8.en.html) e [dpkg-query](https://manpages.debian.org/bookworm/dpkg/dpkg-query.1.en.html).
- No mesmo RUN por stage: set -eu, apt-get update --error-on=any, instalação com DEBIAN_FRONTEND=noninteractive restrito ao comando, comparação de cada versão efetiva por dpkg --compare-versions ge 2.39-0ubuntu8.13 e limpeza dos índices APT. Qualquer falha de índice/instalação/consulta ou versão abaixo do mínimo aborta o build; nenhum erro é ignorado. Não se afirma que o APT já executou ou que o Trivy aprovou esta imagem.
- Impacto na reprodutibilidade: bases por digest permanecem imutáveis, mas candidatos APT dos repositórios oficiais são móveis; reconstruções sem cache podem incorporar versões posteriores, portanto não há garantia bit a bit. Cache Docker pode reutilizar camada de atualização já construída. A proteção impõe mínimo corrigido e preserva gates HIGH/CRITICAL; não substitui atualização futura dos digests e scans regulares. Remover a medida complementar somente após adotar bases oficiais comprovadamente corrigidas e validar o CI.
- Verificações próprias exclusivamente estáticas: sh -n dos cinco RUNs aprovado, revisão da seleção/checagem e comparação automática confirmando todas as instruções anteriores e FROMs preservados; dois blocos de remediação idênticos. git diff --check aprovado. Não executados APT, builds Docker, testes Maven ou scans locais; sem alterações no workflow/Sonar/POM/política de segurança, sem commit/push.
- README, resumo atual e item 37 já iniciado atualizados, sem criar item duplicado da remediação. Evidência remota anterior permanece a reportada pelo mentor no run 48354197574/8dea57a: 32 testes/build aprovados, glibc HIGH bloqueante, OIDC/Sonar/gate não executados. Próxima ação: revisão, commit/push pelo usuário e build/gates no GitHub comprovando correção, dependências coerentes e etapas subsequentes. Não declarar aprovação da remediação antes dessa execução. Sugestão de commit após revisão: `fix: update glibc packages in container stages`.

### 2026-12-09 — M01.05 / Gerenciamento de dependências e remediação PostgreSQL JDBC

- Git inicial: main, HEAD 8fe34e0ce466983aaac2a2d244613edc4616da9f, árvore limpa. Revisão remota desse commit e [run 48372513981](https://github.com/chmoreira12/portal-colaborador/actions/runs/48372513981) explicitamente confirmados pelo mentor/usuário: 32 testes aprovados; remediação glibc aprovada nos stages build e runtime; Trivy aprovado; OIDC aprovado; importação JaCoCo confirmada; Quality Gate PASSED. Dashboard reportado: segurança A, confiabilidade A, manutenibilidade A, cobertura Sonar 89,8%, duplicação 0%, 13 riscos de dependências/classificação C. Evidência reportada, sem alegar nova execução remota pelo Codex; supera bloqueio glibc histórico de 8dea57a. Item 37 confirmado em 8fe34e0.
- Escopo único autorizado: postgresql.version=42.7.15 nas properties do POM. Dependência JDBC continua sem versão explícita e com scope runtime, sob parent/dependencyManagement Spring Boot 4.1.3. Nenhuma outra dependência ou configuração alterada. Preservados Java, Dockerfile, workflow, Sonar, testes, JaCoCo, infraestrutura e gates; nenhuma supressão.
- Base técnica reaproveitada da análise anterior: [release oficial pgJDBC 42.7.15](https://jdbc.postgresql.org/changelogs/2026-11-23-42.7.15-release/) corrige CVE-2026-134841 a CVE-2026-134848. Atualização estável na mesma linha, requisitos publicados Java 8+ e PostgreSQL 8.4+ compatíveis com Java 21/PostgreSQL 18 adotados; compatibilidade integrada ainda exige CI. Propriedade permite exceção pontual sem abandonar BOM nem duplicar versões na declaração. Remover sobrescrita quando o BOM adotado trouxer versão estável corrigida >=42.7.15, verificando previamente a versão efetiva.
- Validação própria leve: JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64, PATH com seu bin e MAVEN_OPTS=-Xmx256m; em colaborador-service, ./mvnw -B --no-transfer-progress org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom -Doutput=/tmp/portal-jdbc-effective-pom.xml. BUILD SUCCESS, exit 0, 0,925 s. Houve mensagens iniciais “Failed to create stream fd: Operation not permitted” no ambiente; não impediram o Maven de gerar o POM efetivo e retornar sucesso. XML inspecionado: dependencyManagement org.postgresql:postgresql 42.7.15; dependência efetiva 42.7.15/runtime. Não confundir geração do modelo com download do JAR, compilação ou testes.
- Propriedades efetivas conferidas e preservadas: opentelemetry.version 1.62.0, glassfish-jaxb.version 4.0.9, logback.version 1.5.38, commons-codec.version 1.21.0. HdrHistogram permanece 2.2.2 pela dependência Micrometer; nenhuma alteração autorizada nessas bibliotecas. Decisões de triagem: OpenTelemetry tem caminho W3C relevante e requer futura atualização coordenada (1.67.0 corrigida); JAXB sem release corrigida confirmada, sem entrada XML não confiável identificada; Logback sem SiftingAppender no projeto e atualização Classic/Core a avaliar (1.6.5 corrigida); HdrHistogram com CVE disputado e sem release corrigida confirmada; Codec é test/transitivo por Testcontainers e não tem uso Blake3 afetado identificado, com correção documental em 1.23.0. Não representam supressão/aceitação definitiva de risco; aguardar decisão do mentor antes de cada implementação independente.
- Limites da análise anterior preservados: severidade/fontes/escopos explicam parte da divergência Sonar/Trivy, mas ausência dos HIGH JDBC no Trivy não teve causa conclusiva. A aprovação do gate não elimina os riscos. Consulta pública anterior confirmou análise 8fe34e0 e S6506 CLOSED/FIXED, porém inventário atual só Java/POM, sem workflow; não comprova reanálise da correção HTTPS. Nesta entrega não houve nova consulta/alteração de escopo Sonar.
- README, progresso e roteiro item 38 atualizados; git diff --check aprovado e revisão do diff confirma somente propriedade JDBC no POM. Nenhum build, teste ou scan pesado local; consulta Maven não executa lifecycle de testes. M01.05 EM ANDAMENTO. Pendentes revisão/commit/push pelo usuário e execução GitHub para testar driver e reanalisar riscos; não declarar os oito CVEs resolvidos no dashboard ou contagem reduzida antes dessa evidência. Sem commit/push nesta sessão. Sugestão após revisão: `fix: upgrade PostgreSQL JDBC to 42.7.15`.

### 2026-12-09 — M01.05 / BOM OpenTelemetry e remediação CVE-2026-118259

- Git inicial: main, HEAD e0e7a71f601d5ff1fc3f96e9a5fc31f9ca632f39, árvore limpa. Evidência reportada pelo mentor/usuário: commit e0e7a71 revisado; [run 48437167690](https://github.com/chmoreira12/portal-colaborador/actions/runs/48437167690) aprovado na segunda tentativa, após HTTP 429 do Maven Central na primeira; PostgreSQL JDBC 42.7.15 resolvido; 32 testes sem falhas, erros ou ignorados; Trivy, OIDC e importação JaCoCo aprovados; Quality Gate PASSED. Riscos no indicador Sonar 13→5, consistente com remediação das oito CVEs JDBC. Sem alegar nova execução remota própria; item 38 confirmado em e0e7a71.
- Única mudança de implementação: opentelemetry.version=1.67.0 em properties. Preservados Spring Boot 4.1.3 e seu import nativo de opentelemetry-bom, JDBC 42.7.15, demais dependências, Java/configurações W3C/MDC/logs ECS/exportação, Dockerfile, workflow e infraestrutura. Sem dependências redundantes, versões isoladas, filtros ou supressões. [Advisory oficial](https://github.com/open-telemetry/opentelemetry-java/security/advisories/GHSA-ccrj-gw8r-854m) confirma correção em 1.67.0 da extração W3C tracestate com custo quadrático; [política de estabilidade](https://opentelemetry.io/docs/specs/otel/versioning-and-stability/) apoia compatibilidade das APIs estáveis, sem comprovar integração real por si só.
- Validações leves próprias, JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64, PATH com seu bin, MAVEN_OPTS=-Xmx256m, em colaborador-service: ./mvnw -B --no-transfer-progress org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom -Doutput=/tmp/portal-otel-effective-pom.xml; ./mvnw -B --no-transfer-progress org.apache.maven.plugins:maven-dependency-plugin:3.10.0:tree -Dverbose -DoutputFile=/tmp/portal-otel-dependency-tree.txt. Ambos BUILD SUCCESS/exit 0, respectivamente 1,432 s e 3,249 s. Primeira tentativa de effective-pom falhou por cache ~/.m2 somente leitura no sandbox (com mensagens iniciais de stream fd); repetida com autorização fora dele e download online de metadados, sem offline ou mascaramento de falha. Nenhum HTTP 429 observado nessas consultas. Não executados lifecycle de build/testes ou scans.
- POM efetivo: 23 coordenadas do grupo io.opentelemetry gerenciadas em 1.67.0. Árvore completa/verbose: 13 módulos desse grupo selecionados e todos em 1.67.0: api, common, context, sdk, sdk-common, sdk-trace, sdk-metrics, sdk-logs, extension-trace-propagators, exporter-common, exporter-otlp, exporter-otlp-common, exporter-sender-okhttp. Pedidos transitivos 1.62.0 de Boot/bridge gerenciados para 1.67.0, sem coexistência selecionada de versões antigas. API/SDK compile; propagadores/exportador OTLP runtime conforme árvore. Nenhum conflito relevante OpenTelemetry ou necessidade identificada de alteração adicional nesta inspeção.
- Boot/instrumentação integrada em 4.1.3; Micrometer Tracing e bridge-otel em 1.7.3. Não há coordenadas io.opentelemetry.instrumentation na árvore; instrumentação HTTP atual continua pela integração Boot/Micrometer. SemConv 1.41.1 e Proto 1.10.0-alpha são de grupos separados/versionamento próprio, fora do BOM estável io.opentelemetry, e permanecem inalterados; não forçar número 1.67.0 nesses módulos. A árvore contém mediação unrelated de org.jetbrains:annotations 13.0→17.0.0; isso não demonstra incompatibilidade OpenTelemetry. Compatibilidade binária/comportamental de toda a integração só será comprovada com os testes reais no CI.
- Conferidos e preservados na árvore: PostgreSQL 42.7.15/runtime, JAXB Core 4.0.9/runtime, HdrHistogram 2.2.2/runtime, Logback Classic 1.5.38/compile e Commons Codec 1.21.0/test. Decisões anteriores dessas quatro famílias continuam: acompanhar release corrigida JAXB sem introduzir XML desnecessário, avaliar cenário/appender e atualização conjunta Logback, acompanhar disputa/ausência de release HdrHistogram, avaliar uso Blake3 e atualização documental Codec; nenhuma dessas mudanças autorizada agora.
- Sobrescrita temporária: remover quando o BOM Spring Boot adotado incorporar versão corrigida e compatível, conferindo modelo, árvore e CI; não é nova política permanente de versionamento independente. README, resumo de progresso e roteiro item 39 atualizados. Revisão do diff confirma somente a nova propriedade OpenTelemetry no POM; git diff --check aprovado. Sem builds Docker, testes Maven, scans locais, commit ou push.
- M01.05 EM ANDAMENTO. Próxima ação: revisão e commit/push pelo usuário, CI com testes de correlação real/MDC e segurança, análise Sonar confirmando remediação e nova contagem de riscos. Não antecipar aprovação de compatibilidade funcional nem redução de 5 para 4 riscos antes da execução remota. Se o CI demonstrar incompatibilidade que exija outras alterações, apresentar diagnóstico e aguardar mentor. Sugestão após revisão: fix: align OpenTelemetry BOM to 1.67.0.

### 2026-12-09 — M01.05 / Cache Maven explícito e restore-keys

- Git inicial main, HEAD b400ae6d35b0baa842f04bcf6f8592c1abce98d9, árvore limpa. Mentor confirmou revisão do commit e [run 48445521039](https://github.com/chmoreira12/portal-colaborador/actions/runs/48445521039) aprovado na segunda tentativa: primeira interrompida por HTTP 429; 32 testes aprovados, inclusive três CorrelatedLoggingIT; módulos principais OpenTelemetry 1.67.0; Trivy, OIDC, importação JaCoCo e Quality Gate PASSED. Riscos Sonar 5→4, acumulado 13→4. Contexto reportado: primeiras tentativas de 48437167690 e 48445521039 falharam por 429 na resolução do parent Boot, com cache miss após mudanças do POM; segundas aprovadas. Não são novas execuções próprias do Codex. Item 39 confirmado em b400ae6.
- Substituído somente cache automático do setup-java, removendo cache/cache-dependency-path. Temurin 21 preservado; Actions oficiais actions/cache/restore e save v6.1.0, SHA 55cc8345863c7cc4c66a329aec7e433d2d1c52a9. Release estável/tag/SHA e action.yml verificados via fontes oficiais GitHub; runtime node24 compatível com runner ubuntu-24.04. Referências: [release](https://github.com/actions/cache/releases/tag/v6.1.0), [tag](https://api.github.com/repos/actions/cache/git/ref/tags/v6.1.0), [restrições nativas](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching).
- Um cache composto com paths idênticos restore/save: ~/.m2/repository e ~/.m2/wrapper/dists, excluindo !~/.m2/**/settings*.xml inclusive modelos dentro da distribuição. Não incluídos ~/.m2 inteiro, settings.xml/settings-security.xml/toolchains, credenciais, .env, tokens ou target/app build. Dependências Maven e distribuição são conteúdo esperado; cache não é artifact da compilação da aplicação nem armazenamento de segredos. Sem mecanismos duplicados, dependências permanentes, novos jobs ou alteração de permissões.
- Chave maven-v1-colaborador-service-ubuntu-24.04-${runner.os}-${runner.arch}-temurin-21-${hashFiles(pom.xml,.mvn/**,mvnw,mvnw.cmd do serviço)}. Único restore-key: mesmo prefixo completo sem hash. Considera SO, arquitetura, imagem runner, Java/distribuição, serviço, versão de esquema e arquivos relevantes. Hit exato usa entrada imutável e dispensa save; prefixo recupera entrada compatível mais recente para Maven completar diferenças; miss total baixa normalmente. Cache-hit false não significa necessariamente cache vazio: conferir cache-matched-key nos logs da Action. Modelo Maven/resolução/compilação/testes nunca pulados; ./mvnw -B clean verify preservado integralmente e incondicional.
- Restore antes de verify, em todos os eventos existentes; save somente após gates/uploads bem-sucedidos, ref refs/heads/main, evento push/workflow_dispatch e sem hit exato. PR interno/fork e dispatch não-main não executam save. Limites nativos GitHub mantêm main isolada dos caches de PRs/branches filhas; leitura da base por branches/PRs autorizados é esperada. Prefixo compartilhado permite reutilizar main sem misturar outros serviços/ambientes; não equivale a disponibilizar credenciais a forks, pois cache não contém configurações sensíveis.
- Transição avaliada pelo código oficial setup-java v6.3.0: chaves setup-java-<SO>-<arch>-maven-<hash> e maven-wrapper separado não codificam serviço/Java; paths antigos e novos também têm versões internas diferentes. Nenhum fallback legado amplo ou migração de arquivos antigos: primeira execução potencialmente fria. Não removidos caches remotos. Reutilização segura passa a ocorrer entre novas chaves do mesmo prefixo. Cache reduz downloads desnecessários, mas não elimina 429, dependências novas, falhas de restauração, evicção/cotas ou indisponibilidade Central. Não adicionados retry/backoff/mirror/offline.
- Validações próprias leves: actionlint 1.7.12 sem diagnósticos; bash -n dos seis passos run aprovado, sem executar comandos; revisão estática da ordem/condições/paths confirma verify e gates, artifacts, permissões e demais Actions preservados; git diff --check aprovado. Nenhum build, teste ou scan pesado local; Java/POM/Dockerfile/infraestrutura inalterados. Alterados somente workflow, README, progresso e roteiro item 40.
- Comprovação remota pendente: primeira main aprovada deverá criar chave completa; reexecução do mesmo commit/dispatch main comprova hit exato e save omitido. Próxima mudança legítima em POM/Wrapper/configuração deverá restaurar chave anterior por prefixo, completar dependências e salvar nova chave apenas na main aprovada. PR comprova save omitido. Comparar chaves pedida/recuperada e logs das Actions; confirmar clean verify/32 testes/gates em todos os cenários. Não fabricar alteração de dependência, apagar cache ou afrouxar prefixo para demonstrar fallback. Até surgir mudança real, prefixo permanece sem comprovação em execução.
- README, cabeçalho/resumo atual e roteiro atualizados; decisões sobre os quatro riscos restantes preservadas, sem supressões ou novas remediações. M01.05 EM ANDAMENTO até revisão e validação definitiva no GitHub. Sem commit/push; sugestão após revisão: ci: improve Maven cache fallback and isolation.

### 2026-12-09 — M01.05 / Buildx e cache persistente de camadas Docker

- Git inicial main, HEAD 175b094eb19264ae5f15b4c116ebb4941b546ea5, árvore limpa. Mentor confirmou [run 48449392556](https://github.com/chmoreira12/portal-colaborador/actions/runs/48449392556): tentativa 1 integralmente aprovada e cache Maven criado; tentativas 2 e 3 com recuperação exata (~132 MB), 32 testes aprovados e falha no Docker Build em RUN ./mvnw -B dependency:go-offline durante download apache-maven-3.9.12-bin.tar.gz. Código HTTP não confirmado, não atribuir a 429. Criação/hit exato Maven aprovados; recuperação por prefixo e restrição de save em PRs pendentes. Evidência reportada, não execução própria. Item 40 confirmado em 175b094.
- Diagnóstico estático preservado: cache runner ~/.m2 é independente do stage Docker; Wrapper obtém sua própria distribuição, alternando ZIP→TAR.GZ na ausência de unzip. Docker Build anterior sem import/export persistente. Cache local de builder efêmero não garante recuperação entre runners. Não alterados Wrapper, Dockerfile, POM/Java, remediação glibc dos dois stages ou imagens/digests.
- Actions oficiais confirmadas por release, referência de tag e action.yml: [setup-buildx-action v4.4.1](https://github.com/docker/setup-buildx-action/releases/tag/v4.4.1), SHA f87e5991a6d7451dcb8d9637bfbc97413f497069; [build-push-action v7.4.0](https://github.com/docker/build-push-action/releases/tag/v7.4.0), SHA c3c9e263c25d99ce0380d002d59b67737d91b0dc. Ambas node24, compatíveis com ubuntu-24.04. Driver explícito docker-container, builder referenciado pelo output; cache-binary=false evita cache automático extra da ferramenta. Sem novos jobs, permissões ou infraestrutura paga.
- Substituído somente passo docker build por Action com context ./colaborador-service (contexto local), platforms linux/amd64, tags colaborador-service:ci, load=true e push=false. Imagem carregada no daemon local para trivy image --image-src docker existente; nenhum registry recebe imagem. Não declarada execução ARM64. Build-record upload, summary e checks annotations desativados por env oficial; provenance/sbom false, sem atestações adicionais. Uploads anteriores/testes/JaCoCo/Trivy/OIDC/Sonar/Quality Gate e cache Maven preservados integralmente.
- Cache-from type=gha,scope=colaborador-service-linux-amd64-v1. Cache-to mesmo escopo com mode=max,ignore-error=true, somente push/workflow_dispatch na refs/heads/main; outros eventos/refs recebem string vazia e não exportam. PRs apenas importam; limites nativos GitHub mantêm isolamento da main de caches das branches/PRs filhas. Autenticação do backend nativa da Action, sem novos secrets ou uso de credenciais em build-args/COPY. Contexto/cópias/.dockerignore não ampliados.
- Exportação ocorre dentro do build, antes dos gates posteriores; cache exportado NÃO comprova aprovação da imagem. ignore-error=true aplica-se apenas a erros de exportação, como otimização indisponível; falhas reais de construção/load, Trivy ou Sonar continuam reprovando o pipeline. Sem continue-on-error de passo/gate ou skip por hit. Cache Maven continua gravando só no final de main bem-sucedida. Fontes: [gha](https://docs.docker.com/build/cache/backends/gha/), [modos/camadas intermediárias](https://docs.docker.com/build/cache/backends/), [mounts não exportados por padrão](https://docs.docker.com/build/ci/github-actions/cache/#cache-mounts).
- Cache Maven restaura diretórios no runner; camadas BuildKit guardam resultados do stage (inclusive distribuição/dependências Maven quando presentes) e mode=max exporta intermediários; cache mounts são separados e não persistem no gha automaticamente. Não implementados cache mounts/cache-dance. Builds frios/invalidados podem continuar baixando Maven/dependências/APT/bases e falhar por rede; cotas/evicção/cache API/serviços externos podem limitar a otimização. Não promete eliminar HTTP 429 ou toda indisponibilidade.
- Procedimento documentado, NÃO EXECUTADO: para atualização de segurança, revisar digests quando disponíveis; temporariamente no-cache=true e omitir cache-from para rebuild sem camadas; renovar ambos os escopos v1→nova versão para repovoar cache externo sem usar o anterior. Trocar escopo não elimina eventual cache local por si só. Após build/gates aprovados, retirar no-cache temporário. RUN APT em cache não procura pacotes novos; pull=true não muda digest fixo nem garante reexecução. Nenhum cache, volume ou infraestrutura removido.
- Pendência explícita independente: Wrapper não define distributionSha256Sum; suporta validação SHA-256, mas ZIP/TAR.GZ têm hashes distintos e a configuração futura precisa considerar o formato efetivo. Não foi implementada agora nem desabilitada integridade. Cache não substitui verificação de distribuição/dependências.
- Validações próprias exclusivamente leves: actionlint 1.7.12 sem diagnósticos; bash -n dos cinco run blocos restantes aprovado, sem execução; revisão do diff/preservação dos demais passos e git diff --check aprovados. Alterados somente workflow, README, progresso e roteiro item 41. Nenhum build Docker, teste Maven ou scan local; sem commit/push.
- M01.05 EM ANDAMENTO. Após revisão/commit/push pelo usuário: primeira main deverá construir/carregar imagem AMD64 e tentar exportar gha; reexecutar mesmo commit em novo runner e conferir importação e camada dependency:go-offline CACHED. Confirmar 32 testes/gates em ambos, PR sem exportação, e ausência de novos artifacts além dos anteriores. Erro de exportação deve ser visível nos logs, sem transformar falha real em sucesso; não executar testes destrutivos/artificialmente provocar falhas para demonstrar isso. Cache Maven prefixo/PR segue pendente de evidência própria. Sugestão após revisão: ci: persist Docker build layers with Buildx.

### 2026-12-09 — M01.05 / Integridade Wrapper: hash validado e proposta ZIP

- Git inicial main, HEAD d83a242fe439fce90c5c87fd0f751d05fc792e85, árvore limpa. Mentor confirmou [run 48452999714](https://github.com/chmoreira12/portal-colaborador/actions/runs/48452999714) aprovado nas duas tentativas: exportação e recuperação BuildKit, dependency:go-offline CACHED, cache Maven recuperado, 32 testes aprovados, Trivy/OIDC/JaCoCo/Quality Gate aprovados. Evidência reportada, não execução própria. Item 41 confirmado em d83a242; não inferir validação dos cenários Maven prefixo/PR anteriormente pendentes.
- Fontes: [Wrapper oficial](https://maven.apache.org/tools/wrapper/), scripts gerados versionados, [distribuição Apache](https://archive.apache.org/dist/maven/maven-3/3.9.12/binaries/) e [SHA-512 ZIP oficial](https://archive.apache.org/dist/maven/maven-3/3.9.12/binaries/apache-maven-3.9.12-bin.zip.sha512). SHA-512 publicado: 0ef0d074761a55e7b982fd7f2cd6ea2da028289c73156ebd488c0513efbff8a64ac5bc0c11c3b8bbced930ce15238ecef344b0e065ae54f7cdca8c86cf39e736. HTTPS sem credenciais. Primeiro curl no sandbox falhou por DNS; autorizado fora dele, Apache Archive excedeu max-time=60 s com 1.575.946/9.347.376 bytes, saída 28, arquivo parcial não usado para validação. Obtido uma vez o mesmo ZIP pelo Maven Central oficial, exit 0, 9.347.376 bytes em /tmp/portal-maven-3.9.12-central-bin.zip; sem instalação/execução de Maven ou extração.
- Hashes calculados com hashlib em chunks de 1 MiB: SHA-512 correspondeu exatamente ao publicado pela Apache; SHA-256 confiável derivado: 305773a68d6ddfd413df58c82b3f8050e89778e777f3a745c8e5b8cbea4018ef. Hash corresponde ao ZIP, não ao TAR.GZ. Não foram inventados checksums nem tratados arquivos incompletos como válidos.
- Compatibilidade: Wrapper 3.3.4 only-script tem uma única distributionSha256Sum; mvnw Linux troca ZIP por TAR.GZ se unzip ausente; mvnw.cmd Windows baixa ZIP e usa Get-FileHash. URL TAR.GZ não é aceita como configuração comum pelo Wrapper atual. Ferramentas locais conferidas: /usr/bin/unzip, sha256sum e sha512sum. Nenhum Windows/Docker executado. Runtime não utiliza Wrapper e não precisa de unzip.
- Proposta concreta, NÃO IMPLEMENTADA: manter Maven 3.9.12/Wrapper 3.3.4/only-script e URL ZIP; no RUN APT existente somente do stage build, acrescentar DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends unzip antes da comparação glibc/limpeza, aproveitando apt-get update já existente. Depois configurar distributionSha256Sum com hash ZIP e documentar unzip como requisito Linux. Preservar runtime, bases/digests/glibc e scripts gerados. Nenhuma edição manual de scripts nem troca para wrapper bin/JAR/gerador personalizado necessária. Instalação via repositórios oficiais, verificação APT preservada.
- Por que aguarda decisão: usuário determinou apresentar proposta antes de alteração adicional no Dockerfile/ferramentas. Aplicar apenas a property ZIP deixaria o bootstrap Docker incompatível com o TAR.GZ atualmente baixado. Portanto properties e Dockerfile continuam intactos; não se declara a verificação de integridade implementada. Após decisão, concluir este mesmo item 42, sem duplicação.
- Limite nativo: checksum validado no download/instalação, não quando diretório Maven já existe. Cache Maven restaurado por prefixo pode conter instalação anterior; hit não comprova validação de novo arquivo. Proposta de validação leve futura em MAVEN_USER_HOME isolado, sem apagar/alterar caches existentes, além de evidência real Windows/Docker quando autorizada. Cache BuildKit também não substitui integridade do bootstrap. Não alterar caches/gates por inferência.
- Alterados somente README, progresso e roteiro item 42 de preparação. Validações próprias: integridade SHA-512/SHA-256 do ZIP completo, leitura scripts/properties, sh -n colaborador-service/mvnw e git diff --check aprovados. Não executados builds, testes Maven ou scans pesados. Sem commit/push. M01.05 EM ANDAMENTO; próxima ação requerida é decisão do mentor sobre a proposta unzip antes da aplicação conjunta da property/Dockerfile.

### 2026-12-09 — M01.05 / Aplicação autorizada da integridade Maven Wrapper

- Continuação do item 42 após autorização explícita de unzip no stage build; supera a pendência de decisão do registro anterior, preservando histórico. main/HEAD d83a242fe439fce90c5c87fd0f751d05fc792e85; README/progresso/roteiro já modificados da preparação. Não houve commit/push.
- Implementação delimitada: acrescentada distributionSha256Sum=305773a68d6ddfd413df58c82b3f8050e89778e777f3a745c8e5b8cbea4018ef em .mvn/wrapper/maven-wrapper.properties. URL ZIP, Maven 3.9.12, Wrapper 3.3.4 e only-script preservados. Dockerfile recebe somente uma instrução apt-get install -y --no-install-recommends unzip (DEBIAN_FRONTEND=noninteractive restrito ao comando), dentro do RUN APT do build, sem --only-upgrade para unzip, após update e antes da verificação glibc/limpeza. Runtime, bases/digests, remediação glibc completa, scripts gerados e demais instruções preservados byte a byte, descontada apenas a linha unzip no build.
- Pré-requisitos documentados: Linux com unzip e sha256sum ou shasum; Windows/mvnw.cmd usa ZIP e Get-FileHash SHA256/extração PowerShell. Sem unzip, mvnw faz fallback TAR.GZ incompatível com o hash ZIP; não remover checksum para acomodar isso. Runtime não recebe ferramenta extra. Sem dependências Java, mudanças de cache/workflow/gates ou scripts auxiliares.
- Evidência leve própria: reutilizado /tmp/portal-maven-3.9.12-central-bin.zip completo da preparação, sem novo download; hashlib em chunks de 1 MiB confirma novamente SHA-512 oficial Apache e SHA-256 configurado. sh -n dos cinco RUNs e mvnw aprovados. Comparação automática com HEAD confirmou apenas a adição unzip no Dockerfile e igualdade integral de mvnw/mvnw.cmd; property/versões/URL revisadas; git diff --check aprovado. Não executados builds, testes Maven, scans ou ferramentas Windows.
- Limite nativo e critério remoto obrigatório: checksum verifica download/instalação, não distribuição já instalada. Primeira execução do novo commit deve comprovar RUN APT com unzip e dependency:go-offline executados, sem CACHED. A alteração do RUN anterior invalida camadas seguintes; stage build não monta .m2 do runner e ainda não instalou Maven antes dessa chamada. Com unzip e property nova, bootstrap deve baixar ZIP, validar hash e só então executar Maven. Exigir esses logs e os gates completos; se só houver cache hit ou evidência insuficiente, não considerar validado.
- Alternativa leve remota documentada (NÃO EXECUTADA nem adicionada ao workflow): em colaborador-service, MAVEN_USER_HOME="$RUNNER_TEMP/maven-wrapper-integrity-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT" MVNW_VERBOSE=true ./mvnw -version, com diretório novo/inexistente; força download sem apagar caches, compilar ou testar. Não alterar a estratégia de cache. Evidência Windows de bootstrap novo permanece pendente, sem declarar execução multiplataforma concluída.
- README/progresso/item 42 atualizados sem duplicar registro no roteiro. Implementação do item concluída, validação definitiva remota pendente e M01.05 EM ANDAMENTO. Aprovação anterior d83a242/run 48452999714 permanece evidência do estado anterior, não do checksum atual. Próxima ação: revisão/commit/push pelo usuário e conferência de bootstrap novo, testes e gates no GitHub. Sugestão após revisão: build: verify Maven Wrapper distribution checksum.

### 2026-12-10 — M01.05 / Escopo SonarQube em monorepo

- Git inicial main, HEAD a6b9666fe76f71c28d9bdb6617ba00700522185c, árvore limpa. Mentor aprovou [run 48458382533](https://github.com/chmoreira12/portal-colaborador/actions/runs/48458382533) na segunda tentativa: bootstrap novo com checksum configurado, cache Maven recuperado por prefixo, 32 testes, Trivy e Quality Gate aprovados; quatro riscos de dependências Sonar e zero novos problemas. Sem inventar motivo da primeira tentativa ou execução própria. Item 42 confirmado em a6b9666; cache Maven ausência de gravação em PRs ainda exige evidência específica.
- Diagnóstico prévio confirmado por API pública sem credenciais: análise a6b9666 em 2026-12-10T02:48:48Z, relativePathFromScmRoot=colaborador-service. Inventário: dois Java de produção FIL, três Java de teste UTS e pom.xml; Dockerfile/configurações/workflow ausentes. Não há migrations reais. S6506 issue AaJaz72xMqMWYcCKvrO9 continua CLOSED/FIXED, atualizado/fechado 2026-12-09T18:22:24Z; isso não comprova reanálise de arquivo fora do escopo. Consulta inicialmente impedida por DNS no sandbox, realizada com autorização fora dele; nenhuma configuração remota alterada.
- Implementação autorizada: novo pom-sonar.xml na raiz, groupId br.com.portalcolaborador, artifactId portal-colaborador-sonar, versão 0.0.1-SNAPSHOT, packaging pom, único módulo colaborador-service, sem parent/dependências/plugins. Agregação para análise, não herança: POM do serviço mantém parent Boot 4.1.3, versões próprias e build independente. Não executar clean verify pelo agregador como substituto do build aprovado do serviço.
- Somente passo Sonar do workflow passa à raiz GITHUB_WORKSPACE, executando ./colaborador-service/mvnw -B -f pom-sonar.xml org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar. Acrescentado sonar.maven.scanAll=true e XML JaCoCo absoluto $GITHUB_WORKSPACE/colaborador-service/target/site/jacoco/jacoco.xml. Preservados outputs organização/projeto OIDC, token temporário, versão scanner, mesmo projeto Sonar, wait=true/timeout=600 e demais gates. Nenhuma fase de build/testes adicional, scanner/projeto novo, migração artificial ou exclusão/supressão.
- Raiz real do projeto Maven agregador abrange .github; scanner 5.8 inclui essa pasta nativamente. scanAll coleta arquivos não JVM elegíveis; não definidos sonar.sources/sonar.tests, pois isso desativaria coleta adicional. Fontes/testes/classes e dependências do módulo continuam pelo modelo Maven. JaCoCo é importado para o módulo Java que detém src/main/java e target/classes; agregador não tem Java. Configurações como application-test.yml são arquivos elegíveis, não novos testes Java. Futuras migrations exigem comprovação de indexação/suporte do analisador, sem presumir semântica completa de PostgreSQL. Fontes: [Maven scanner](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/scanners/sonarscanner-for-maven), [JaCoCo](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/test-coverage/java-test-coverage).
- Validação leve própria: JDK /usr/lib/jvm/java-21-openjdk-amd64 em JAVA_HOME/PATH, MAVEN_OPTS=-Xmx256m; na raiz, ./colaborador-service/mvnw -B --no-transfer-progress -f pom-sonar.xml org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom -Doutput=/tmp/portal-sonar-aggregate-effective-pom.xml. BUILD SUCCESS/exit 0, 0,895 s, goal de modelo somente. XML contém agregador e serviço; parent Boot 4.1.3, Java 21, JDBC 42.7.15/OTel 1.67.0 e sourceDirectory/testSourceDirectory/outputDirectory/testOutputDirectory do serviço conferidos. Módulo SKIPPED no resumo do help não significa testes ignorados: nenhum lifecycle de build/teste foi invocado. Não foi executada análise Sonar local.
- Validações próprias adicionais: actionlint 1.7.12 sem diagnósticos, bash -n dos cinco run blocos, parse XML e revisão da preservação do workflow/POM do serviço; git diff --check aprovado inclusive novo agregador. Alterados somente pom-sonar.xml, passo Sonar do workflow, README, progresso e roteiro item 43. Dockerfile/Wrapper/caches/POM do serviço/Java e demais gates preservados, sem builds Docker, testes ou scans pesados.
- Estado da reanálise: NÃO EXECUTADA nesta entrega, pois alterações são locais e não houve commit/push. API ainda mostra a6b9666 e workflow fora do inventário. Não afirmar resolução revalidada só por CLOSED/FIXED. Após revisão/commit/push pelo usuário, confirmar no mesmo projeto: raiz repositório, workflow original e sensor GitHub Actions, Dockerfile/YAMLs elegíveis, três Java UTS, JaCoCo importado no colaborador-service com cobertura Java preservada, análise de dependências e gates aprovados; S6506 deve continuar resolvido após reanálise efetiva. Revisar impacto nos caminhos/chaves de histórico decorrente da mudança de raiz, sem ocultar novos problemas.
- M01.05 EM ANDAMENTO até comprovação remota e revisão do mentor. Demais riscos de dependência e limites de cache mantidos; sem melhorias independentes, commit ou push. Sugestão após revisão: ci: expand Sonar analysis scope through Maven aggregator.

### 2026-12-10 — Fechamento documental da M01 — Fundação técnica e CI inicial

- Estado: M01.05 CONCLUÍDO e M01 CONCLUÍDO. Git inicial main, HEAD f92b864dfe6ac2b6159d2402fd9526b68c4bb474, árvore limpa. Somente README, progresso e roteiro alterados. Sem código/POM/workflow/Dockerfile/infraestrutura/arquitetura novos, sem commit/push e sem início de M02. Próxima tarefa M02.01 permanece PENDENTE de autorização.
- Evidência final confirmada pelo mentor: [run 48462707917](https://github.com/chmoreira12/portal-colaborador/actions/runs/48462707917), commit f92b864, aprovado integralmente na primeira tentativa; 32 testes sem falhas/erros/ignorados; caches Maven e Docker recuperados; Trivy, OIDC, JaCoCo e Quality Gate aprovados. Sonar: 6→49 arquivos indexados, 563 linhas, segurança/confiabilidade/manutenibilidade A, sem problemas abertos, cobertura 89,8%, duplicação 0%, zero Security Hotspots, quatro Dependency Risks/classificação B. Evidência reportada; não alegar execução independente dos testes/gates nesta sessão.
- Conferência própria por consultas HTTPS anônimas à API pública Sonar (sem credenciais/configuração remota): project_analyses/search confirmou revision=f92b864dfe6ac2b6159d2402fd9526b68c4bb474, análise 2026-12-10T03:15:19Z, sem subdiretório relativo de raiz informado; componentes usam caminhos a partir da raiz do repositório. measures/component confirmou ncloc=563, coverage=89.8, duplicated_lines_density=0.0, security/reliability/sqale_rating=1.0 (A), bugs/vulnerabilities/code_smells/security_hotspots=0 e alert_status=OK. Quatro riscos/B e 49 arquivos indexados são métricas reportadas pelo mentor, sem inventar confirmação própria do endpoint SCA ou equivalência entre indexação e publicação. DNS no sandbox impediu consulta inicial; leitura autorizada fora dele concluída.
- Inventário próprio completo de components/tree (strategy=all, ps=500): 26 componentes no total, 14 arquivos FIL/UTS publicados, sem paginação adicional. Não confundir esse total com os 49 arquivos indexados do log. Distribuição publicada abaixo.

| Grupo | Arquivos publicados na API |
|---|---|
| Produção Java (FIL) | colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplication.java; exception/GlobalExceptionHandler.java no mesmo pacote-base |
| Testes Java (UTS) | colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java; exception/CorrelatedLoggingIT.java; exception/GlobalExceptionHandlerTest.java |
| Build/análise XML | pom-sonar.xml; colaborador-service/pom.xml |
| Docker | colaborador-service/Dockerfile (language=docker) |
| GitHub Actions | .github/workflows/colaborador-ci.yml (language=yaml) |
| YAML da aplicação | colaborador-service/src/main/resources/application.yml; application-staging.yml; application-prod.yml |
| Inicialização shell | infrastructure/docker/postgres/init/01-create-databases.sh; infrastructure/docker/kafka/init/01-create-topics.sh |

- [Achado individual S6506](https://sonarcloud.io/project/issues?id=chmoreira12_portal-colaborador&issues=AaJaz72xMqMWYcCKvrO9): issues/search retornou exatamente a issue AaJaz72xMqMWYcCKvrO9, CLOSED/FIXED, componente do workflow original. updateDate/closeDate continuam 2026-12-09T18:22:24Z; não houve novo fechamento a inventar. Diferentemente das consultas anteriores, agora a análise f92b864 inclui o workflow no inventário e o mentor confirmou sua análise efetiva. S6506 permanece resolvido após essa reanálise, sem supressão, falso positivo ou alteração remota do estado pelo Codex.
- Limite YAML explicitado: arquivos indexados não têm necessariamente resultados/sensores publicados; application-dev.yml/application-test.yml não aparecem nos 14 arquivos da API. Não se declara semântica Spring/profiles/binding/env validada pelo Sonar nem aplicação das regras específicas GitHub Actions a YAML genérico. Validações reais do contexto/profiles/configuração estão no histórico dos testes; ausência de achado estático não garante comportamento operacional. Não criadas migrations artificiais nem alegada análise de PostgreSQL SQL inexistente.
- Critérios do roadmap §4 conferidos no histórico e resumidos na seção 1: ambiente/versões; compilação/startup real colaborador-service e Testcontainers; infraestrutura M01.03 e isolamento/persistência de bancos reportados em 956caa6; configurações M01.04/a7d4414; build/smoke da imagem AMD64 não root, health via loopback e shutdown em e9bf1d1; CI final e cobertura/segurança com evidência. Produção ainda sem endpoints/regras de negócio. identidade-service é condicional à necessidade da fundação, não antecipado; migrações reais/UUID persistido/testes de concorrência foram explicitamente reservados à M02. Não identificado critério aplicável do roadmap sem evidência suficiente para o encerramento aprovado; não se transfere esse aceite para funcionalidades planejadas.
- Pendências não bloqueantes previamente triadas, sem nova implementação ou aceitação permanente/supressão de risco: JAXB 4.0.9 (release corrigida/aplicabilidade XML a acompanhar), HdrHistogram 2.2.2 (CVE disputado, sem release corrigida confirmada na triagem), Logback 1.5.38 (cenário de appender não usado, atualização coordenada a avaliar), Commons Codec 1.21.0 (test/transitivo, padrão Blake3 não usado identificado, correção documental a avaliar). Manter critérios HIGH/CRITICAL; seguir decisões do mentor para cada remediação futura. Sobrescritas JDBC/OTel e glibc APT devem ser revistas ao adotar BOM/digests corrigidos. Ausência de execução própria Windows/ARM64, evidência específica de PR sem gravação de cache e falha controlada de exportação são limites declarados, sem testes artificiais para encerramento; cache/cotas/rede e reprodutibilidade APT continuam condicionantes operacionais. Proteção remota de branch não configurada/verificada nesta sessão e não declarada entregue; obrigações normativas não foram alteradas.
- Corrigidos estados atuais de README/resumos/inventários, inclusive menção incorreta a ausência de agregador e ausência de cobertura. Histórico cronológico da seção 7 preservado, incluindo falhas reais/estados pendentes à época; não reinterpretar registros antigos como estado atual. Item 43 confirmado em f92b864 e item 44 registra exclusivamente este fechamento documental. M02.01 definida como próxima tarefa: decisão de mapeamento antes do código, setor/pessoa/papéis, unicidade global, UUID/versões, constraints/índices, migrations e testes PostgreSQL/concorrência, sem implementação nesta sessão.
- Validação desta entrega exclusivamente documental: revisão dos três diffs, links/referências/estados e git diff --check aprovados. Não executados Maven, actionlint, builds, testes ou scans; somente leituras Git/documentais e API pública. Documento pronto para revisão/versionamento pelo usuário; nenhum commit/push. Sugestão: docs: close M01 foundation and initial CI milestone.

### 2026-12-10 — M02.01 — Entidade Setor e primeira migration real

- **Estado:** EM ANDAMENTO. Escopo autorizado exclusivamente de persistência
  de Setor, sem completar a modelagem de Pessoa nem o restante da M02.01.
- **Continuidade confirmada pelo mentor:** fechamento M01 em `7a1ef2f`, run
  `48601196280` integralmente aprovado na primeira tentativa, 32 testes,
  caches Maven/Docker e todos os gates aprovados. Essa evidência antecede
  a implementação de Setor e não valida o código novo. Item 44 confirmado.
- **Inspeção inicial própria:** `git status --short --branch` mostrou main
  acompanhando origin/main sem alterações; `git log -3 --oneline` confirmou
  HEAD 7a1ef2f. Consultados AGENTS, progresso, RF-001–004, contratos §§3–4,
  arquitetura/persistência, roadmap M02.01, testes §4.3, segurança, operação
  PostgreSQL e ADRs 001/002. Não foram lidos arquivos .env.
- **Decisão anterior ao código:** arquitetura §6.4 e ADR-014 registram Setor
  e Pessoa. Os dois papéis serão representados na mesma tabela Pessoa, com
  unicidade global de CPF, matrícula e e-mail. Sem herança ou classes-base;
  Pessoa e suas constraints ainda não foram criadas.
- **Produção:** `setor/entity/Setor.java` e `SituacaoSetor.java`; UUID com
  GenerationType.UUID, campos/limites/normalização do contrato, enum STRING,
  Instant de criação via PrePersist e versão Long com @Version. ID/data/versão
  sem setters; criado_em e ID não atualizáveis pelo JPA. A imutabilidade da
  criação é do mapeamento/API, sem trigger contra SQL administrativo.
- **Migration:** `src/main/resources/db/migration/V1__criar_setores.sql`, tabela
  setores, UUID/timestamptz/BIGINT, PK/NOT NULL/UNIQUE e CHECKs de nome, sigla
  canônica ASCII, descrição, situação e versão não negativa. Collation C
  restringe o regex da sigla a ASCII. Sem índices além dos criados por PK/UNIQUE.
  A migration não foi aplicada localmente. Hibernate permanece em validate;
  configurações Flyway e demais propriedades foram preservadas.
- **Testes escritos:** oito testes na suíte aninhada SetorPersistence de
  ColaboradorServiceApplicationIT, reaproveitando o mesmo SpringBootTest,
  profile test, PostgreSQL 18.7, Testcontainers e ServiceConnection. Cobrem
  histórico Flyway V1, UUID v4/atributos normalizados, limites e descrição
  opcional, sigla duplicada após normalização, NOT NULL e CHECKs/limites SQL,
  incremento da versão/preservação da criação e rejeição de versão obsoleta.
  O cenário otimista carrega a mesma versão em duas transações/EntityManagers
  distintos, confirma a primeira e tenta flush da segunda, sem esperas fixas.
  Leituras posteriores usam novos contexts; registros próprios são limpos e
  SQL inválido é revertido mesmo se uma asserção falhar. Nenhuma infraestrutura
  de teste ou contexto adicional criado; 32 testes anteriores preservados.
- **Validação própria leve:** revisão estática do mapeamento/SQL/transações,
  comparação do teste existente e revisão de escopo do diff; `git diff --check`
  aprovado. Não há resultado próprio de compilação, aplicação da migration ou
  execução dos oito cenários. Não executados Maven, Docker, scans ou testes,
  conforme restrição para validação pesada exclusiva no GitHub Actions.
- **Documentos atualizados:** README, arquitetura, índice ADR/ADR-014, progresso
  e item 45 do roteiro. Histórico anterior preservado; commit deste incremento
  pendente. Sem novas dependências, repositories, services, DTOs, controllers,
  endpoints, Kafka ou Outbox. Workflow, Dockerfile, infraestrutura, configurações
  da fundação e gates não alterados.
- **Próxima ação:** revisão e versionamento pelo usuário, seguido do CI real
  para comprovar compilação, descoberta dos novos testes, V1/JPA validate,
  persistência e regressão dos testes/gates existentes. Só após avaliação dos
  resultados e autorização específica, prosseguir ao próximo incremento da
  M02.01; não declarar RF-001–004 ou M02.01 concluídos.

### 2026-12-10 — M02.01 — Pessoa, relacionamento JPA e migration V2

- **Estado:** EM ANDAMENTO. Somente entidade Pessoa, enums, vínculo com Setor,
  V2 e testes de persistência. Sem aceite funcional dos cadastros ou conclusão
  da M02.01; concorrência específica de unicidade fica no próximo incremento.
- **Evidência anterior confirmada pelo mentor:** commit `0b478b1`, run
  `48606307271` aprovado na primeira tentativa, 40 testes (18 unitários e 22
  de integração), V1 aplicada, persistência/UUID/constraints/controle otimista
  de Setor, Trivy e SonarQube Quality Gate aprovados. Item 45 confirmado.
  Esses resultados antecedem Pessoa/V2 e não comprovam os nove testes novos.
- **Inspeção inicial própria:** main acompanhando origin/main, HEAD 0b478b1 e
  árvore limpa (`git status --short --branch`, `git log -2 --oneline`). Lidos
  AGENTS, progresso, requisitos cadastrais, contratos §4, arquitetura §6.4,
  ADR-014, roadmap M02.01, estratégia de persistência real, segurança e operação
  PostgreSQL; inspecionados Setor/V1 e testes existentes. Sem leitura de .env.
- **Produção:** `pessoa/entity/Pessoa.java`, `PapelPessoa.java` e
  `SituacaoPessoa.java`. Mesma tabela para GERENTE/COLABORADOR, UUID gerado,
  nome/cargo com trim, CPF sem máscara (11 dígitos), e-mail lowercase e matrícula
  uppercase Locale.ROOT com trim/limites do contrato. Data de admissão em
  LocalDate/DATE, criação em Instant/timestamptz, enums STRING; telefone recebe
  exclusivamente E.164 ou null. ID/criação/papel sem setters e updatable=false.
  Nenhuma credencial/conta/bloqueio/estado de segurança de identidade armazenado.
- **Relacionamento e versões:** ManyToOne LAZY unidirecional, sem cascade.
  Setor opcional para gerente e obrigatório por CHECK para colaborador; FK
  mantém existência da referência. Não foi implementada validação de setor ativo.
  Versão cadastral Long com @Version; versão de integração Long inicial 1,
  default SQL 1 e CHECK >= 1, sem @Version, setter ou fluxo de incremento.
- **Migration:** `V2__criar_pessoas.sql`, com PK, NOT NULL, UNIQUE globais
  CPF/matrícula/e-mail, FK e CHECKs de forma canônica, enums, setor por papel e
  versões. Índice adicional somente em setor_id; sem duplicar PK/UNIQUE. V1
  integralmente preservada, assim como Setor, propriedades e ddl-auto=validate.
- **Testes escritos:** nove cenários PessoaPersistence no contexto existente:
  V1/V2 aplicadas; atributos/UUID/lazy loading; gerente com e sem setor;
  colaborador com setor (round trip) e rejeição sem setor; FK contra referência
  inexistente e exclusão do setor referenciado; três unicidades entre papéis;
  duas atualizações cadastrais mantendo versão de integração 1 e ID/criação/
  papel; NOT NULL; formas/limites/CHECKs SQL. Os 40 testes anteriores foram
  preservados. O helper inTransaction foi apenas movido do nested Setor ao
  escopo externo, sem mudança de comportamento, para uso pelas duas suítes.
  Sem novo contexto/contêiner ou infraestrutura genérica; cleanup exclui pessoas
  antes dos setores próprios, SQL inválido usa rollback e leituras usam novos
  persistence contexts. Testes de unicidade são sequenciais, sem alegar corridas.
- **Validação leve própria:** revisão estática de Java/SQL/mapeamentos,
  preservação de V1 e testes anteriores conferida contra HEAD, revisão do diff
  e `git diff --check` aprovado. Não executados compilação, Maven, testes,
  Docker ou scans. V2, lazy loading e comportamento dos novos testes ainda
  dependem de execução real no GitHub Actions; não há resultado inventado.
- **Documentação:** README, arquitetura, evolução do ADR-014, progresso e item
  46 do roteiro atualizados. Histórico preservado. Sem novas dependências,
  services, repositories, DTOs, controllers, endpoints, Kafka, Outbox ou Saga;
  workflow, Dockerfile e gates inalterados. Commit deste incremento pendente.
- **Limites e próxima ação:** semântica/dígitos verificadores de CPF, formato e
  domínios de e-mail, normalização completa do telefone e regra de setor ativo
  ficam para o domínio, sem validadores duplicados. Imutabilidade é garantida
  pela API/mapeamento JPA, sem trigger contra SQL administrativo. Aguardar
  revisão/versionamento pelo usuário e CI; depois, sob autorização específica,
  implementar os testes concorrentes de unicidade da M02.01.

### 2026-12-10 — M02.01 — Integridade concorrente e evolução V1→V2

- **Estado:** EM ANDAMENTO até aprovação remota. Última implementação técnica
  autorizada da M02.01, sem iniciar M02.02 ou regras de domínio posteriores.
- **Evidência anterior confirmada pelo mentor:** commit `1313dd6`, run
  `48615291205` aprovado na primeira tentativa; 49 testes (18 unitários e 31 de
  integração), V1/V2 aplicadas, relacionamento LAZY, unicidade global, constraints,
  versões independentes, Trivy e SonarQube Quality Gate aprovados. Item 46
  confirmado. Essa aprovação não abrange os seis testes escritos nesta sessão.
- **Inspeção própria inicial:** main acompanhando origin/main, HEAD 1313dd6 e
  árvore limpa (`git status --short --branch`, `git log -2 --oneline`). Lidos
  AGENTS, progresso, requisitos/contratos cadastrais e versionamento, arquitetura,
  ADR-014, roadmap M02.01, testes §4.3, segurança/operação PostgreSQL e testes/
  migrations existentes. Nenhum .env ou credencial pessoal foi consultado.
- **Arquivo técnico:** somente ColaboradorServiceApplicationIT, suíte aninhada
  CadastroIntegrity. Reutiliza SpringBootTest, PostgreSQL 18.7/Testcontainers,
  ServiceConnection, DataSource, EntityManagerFactory e helper transacional já
  existentes; nenhum contexto/contêiner adicional ou abstração em produção.
- **Quatro cenários de unicidade:** setores com a mesma sigla após trim/case;
  gerente e colaborador com o mesmo CPF, matrícula ou e-mail normalizados.
  Cada tarefa abre seu próprio EntityManager/transação/conexão e registra
  pg_backend_pid; os testes exigem PIDs distintos e positivos. CyclicBarrier
  coordena o flush após preparação simultânea. Resultado de sucesso só é
  retornado após commit; exige exatamente um sucesso e uma falha, com a
  ConstraintViolationException do Hibernate, nome exato da constraint e SQLSTATE
  23505. Falha de barreira, timeout ou outra constraint não é aceita como sucesso.
  Nova transação verifica um único registro vencedor e os valores normalizados.
- **Conflito otimista:** duas tarefas leem a mesma Pessoa antes da barreira,
  alteram o nome e disputam flush/commit. Exige um commit e uma rejeição
  OptimisticLockException. Releitura independente confere nome da vencedora,
  incremento único da versão cadastral e preservação da versão de integração,
  criação e papel. Não altera o modelo de versionamento existente.
- **Coordenação/limites/cleanup:** duas threads, await da barreira em 10 s,
  Future.get em 30 s, lock_timeout local 10 s e statement_timeout local 15 s.
  Futures são cancelados no finally, executor recebe shutdownNow e sua
  terminação deve ocorrer em até 10 s antes da limpeza. Sem Thread.sleep.
  IDs gerados são registrados em filas concorrentes antes do commit para
  permitir limpeza mesmo se houver falha. Toda transação ativa é revertida
  no finally; cleanup exclui apenas pessoas/setores próprios, nessa ordem,
  em transação separada com statement_timeout local de 10 s. Nenhum parâmetro
  de produção foi alterado.
- **Evolução de schema:** schema m0201_evolucao_<UUID> exclusivo no mesmo
  PostgreSQL descartável, sem modificar o schema compartilhado. Flyway com
  defaultSchema/schemas explícitos e targets 1 e 2, clean desabilitado e
  baseline automático desabilitado. Aplica V1, confirma histórico somente V1,
  insere e confirma setor por JDBC, aplica V2 e confere histórico V1/V2, tabela
  pessoas e todos os atributos originais do setor em outra conexão. O histórico
  do Flyway compartilhado continua na versão 2. Finally remove somente o schema
  gerado pelo próprio teste, com timeout; não utiliza Flyway clean ou altera V1/V2.
- **Validações leves próprias:** revisão estática dos cenários, transações,
  timeouts e isolamento; comparação dos 28 testes existentes deste arquivo e
  conteúdo de produção contra HEAD; revisão do diff e `git diff --check`
  aprovado. Os 49 testes anteriores foram preservados. Não executados build,
  Maven, Docker, testes ou scans, conforme restrição expressa. Não há resultado
  de corrida, SQLSTATE ou evolução de schema observado localmente; tudo aguarda CI.
- **Documentos:** progresso atualizado e item 47 acrescentado ao roteiro,
  preservando histórico. Entidades, migrations V1/V2, dependências, configuração
  de produção, workflow, Dockerfile e gates integralmente preservados. Nenhuma
  falha do modelo identificada pela revisão estática; compilação e comportamento
  só poderão ser confirmados remotamente. Commit deste incremento pendente.
- **Próxima ação:** revisão/versionamento pelo usuário e validação remota dos
  seis cenários com regressão dos 49 anteriores e gates existentes; mentor
  avalia as evidências para o fechamento da M02.01. Não declarar conclusão antes
  disso nem iniciar M02.02 por inferência. Sem repositories, services, DTOs,
  controllers, Kafka, Outbox, Saga ou regras de setor ativo nesta entrega.

### 2026-12-10 — Encerramento documental da M02.01

- **Estado:** CONCLUÍDO — modelagem cadastral e persistência. M02 permanece
  EM ANDAMENTO; M02.02 PENDENTE, começando pelo SetorRepository, sem código iniciado.
- **Evidência final aprovada pelo mentor, reportada pelo usuário:** commit
  `26740ba`, [run 48619483091](https://github.com/chmoreira12/portal-colaborador/actions/runs/48619483091)
  aprovado na primeira tentativa; 55 testes (18 unitários e 37 de integração),
  zero falhas, erros ou ignorados. Quatro disputas concorrentes de unicidade,
  controle otimista de Pessoa e evolução V1→V2 preservando os dados comprovados.
  Trivy e SonarQube Quality Gate aprovados; produção e migrations preservadas.
  Não há alegação de execução independente desses testes pelo Codex nesta sessão.
- **Revisão própria documental:** main acompanhando origin/main, HEAD 26740ba,
  árvore inicialmente limpa; Git/histórico, critérios M02.01/M02.02 do roadmap,
  estratégia de testes, documentos e referências reais consultados. Modelagem,
  versões/UUID, constraints/índice/FK, migrations e concorrência atendidos no
  escopo da M02.01. Não confundir com a conclusão integral da M02 ou aceite de APIs.
- **Arquivos alterados:** README, progresso, ADR-014 e roteiro; registros atuais
  corrigidos sem apagar histórico. Item 47 confirmado em 26740ba; item 48
  acrescentado. Este fechamento documental ainda não tem commit.
- **Validação própria:** revisão documental e `git diff --check` aprovado.
  Sem alteração de código, entidades, migrations, configurações ou infraestrutura;
  sem execução de builds, Maven, testes ou scans, commit ou push.
- **Limites preservados:** regras semânticas CPF/e-mail, normalização completa
  do telefone, setor ativo, serviços/APIs e fluxos de integração continuam nas
  tarefas correspondentes. Versão de integração ainda não possui fluxo de
  incremento. Não há repository de negócio, Outbox ou Saga implementados.
- **Próxima ação:** usuário revisa/versiona este fechamento; mediante autorização
  própria, M02.02 começa exclusivamente pelo SetorRepository. Nenhuma nova
  implementação foi iniciada neste encerramento.

### 2026-12-10 — M02.02 — Spring Data JPA e SetorRepository

- **Estado:** EM ANDAMENTO. Escopo exclusivamente SetorRepository e seus testes,
  sem implementar os demais componentes do domínio de setores.
- **Continuidade:** fechamento documental da M02.01 versionado em `1e1d31c`,
  confirmado no item 48. CI `48622914447` estava em execução na última conferência
  reportada pelo mentor; resultado final não confirmado nesta sessão, sem alegar
  aprovação. A evidência técnica aprovada continua sendo `26740ba`, run
  `48619483091`, com 55 testes/gates aprovados. Esses resultados não validam o
  repository novo ou seus três testes.
- **Inspeção própria:** main acompanhando origin/main, HEAD 1e1d31c e árvore
  inicialmente limpa; Git/histórico, AGENTS, progresso, RF-001–004, contratos de
  normalização/unicidade, arquitetura/ADR-002, testes de persistência real,
  roadmap M02.02, segurança/operação e Setor/testes existentes consultados.
- **Produção:** `setor/repository/SetorRepository.java`, interface estendendo
  JpaRepository<Setor, UUID>, com boolean existsBySigla(String) e boolean
  existsBySiglaAndIdNot(String, UUID). Implementação gerada pelo Spring Data JPA,
  sem @Query, SQL nativo, customizações, annotations redundantes ou dependências.
  Sigla deve estar previamente normalizada. As consultas são apoio à futura
  validação e não garantem unicidade concorrente; UNIQUE permanece definitiva.
- **Testes escritos:** três cenários em SetorRepositoryQueries, aninhada no
  ColaboradorServiceApplicationIT, sem novo contexto/contêiner. Injeta o bean
  real e usa o PostgreSQL 18.7/Testcontainers existente. Confere existsBySigla
  para ativo/inativo e sigla ausente; existsBySiglaAndIdNot exclui somente o
  próprio ID, encontra outro cadastro (também inativo) e retorna false se não
  houver sigla correspondente. saveAndFlush materializa o SQL; @Transactional
  do Spring Test reverte cada cenário, inclusive após falha, sem chamar delete.
  Não é teste de commit ou nova corrida; essas garantias pertencem à M02.01.
- **Validações próprias leves:** revisão estática do repository e dos testes,
  comparação dos 34 métodos @Test anteriores deste arquivo e dos arquivos já
  versionados em src/main contra HEAD; revisão do diff e git diff --check
  aprovado. Os 55 testes anteriores foram preservados. Sem compilação, Maven,
  build Docker, execução de testes ou scans locais. Queries e auto-configuração
  do repository aguardam execução real no GitHub Actions; não há sucesso inventado.
- **Escopo preservado:** entidades, V1/V2, dependências, configurações, workflow,
  Dockerfile e gates inalterados. Sem Service, DTO, Mapper, Controller, endpoints,
  paginação dinâmica, Specifications ou locks de negócio. JpaRepository herda
  operações CRUD internas; não foi criada operação de exclusão física na camada
  de negócio/HTTP nem serviço que a disponibilize.
- **Documentação/próxima ação:** progresso atualizado, item 48 confirmado em
  1e1d31c e item 49 acrescentado. Commit deste incremento pendente. Aguardar
  revisão/versionamento pelo usuário, validação remota e autorização antes de
  iniciar outro incremento da M02.02; não declarar a tarefa inteira concluída.

### 2026-12-10 — M02.02 — MapStruct, Records e DTOs de Setor

- **Estado:** EM ANDAMENTO. Somente configuração MapStruct, cinco DTOs, Mapper,
  extração mínima da normalização de Setor e unitários deste incremento.
- **Evidências reportadas pelo mentor:** fechamento M02.01 `1e1d31c`, run
  `48622914447` aprovado; SetorRepository `499336e`, run `48662055543` aprovado
  na primeira tentativa, 58 testes (18 unitários e 40 de integração), Trivy,
  JaCoCo e SonarQube Quality Gate aprovados. Item 49 confirmado. Os resultados
  não validam a nova dependência, código gerado ou os unitários desta sessão.
- **Inspeção inicial própria:** main acompanhando origin/main, HEAD 499336e,
  árvore limpa. Lidos AGENTS, progresso, contratos §4.1/normalização, requisitos
  de setores, arquitetura, ADR-002, roadmap M02.02, testes e segurança/operação.
  Inspecionados Setor, POM e estrutura existente; sem leitura de .env.
- **Decisão registrada antes do código:** MapStruct como padrão entidade/DTO
  nos microsserviços Java em AGENTS, arquitetura e ADR-015/índice. Mapeamento
  gerado e tipado em compilação, sem bibliotecas reflexivas alternativas,
  Lombok, BaseMapper ou configuração compartilhada prematura.
- **Fontes/compatibilidade:** guia oficial MapStruct estável consultado e
  identificado como 1.6.3, configuração Maven/annotationProcessorPaths e seleção
  do único construtor público documentadas. POMs parent/BOM 4.1.3 disponíveis
  localmente confirmam Compiler Plugin 3.15.0 gerenciado, parameters=true e
  maven.compiler.release=${java.version}=21. Revisão estática da herança, sem
  executar help:effective-pom, javac ou Maven. Não há conflito de configuração
  identificado; comprovação executável Java 21/Boot/processamento fica no CI.
- **Maven:** mapstruct.version=1.6.3 centraliza org.mapstruct:mapstruct e
  mapstruct-processor; processor exclusivamente no annotationProcessorPaths,
  não como dependência de runtime. Sem override da versão do Compiler Plugin,
  release, parent/BOM ou demais dependências. Nenhum download/resolução Maven
  próprio da nova dependência foi realizado; resolução e análise ficam no CI.
- **Normalização:** NormalizacaoSetor em setor.normalizacao extrai exatamente
  as expressões existentes de nome, sigla e descrição. Setor delega apenas seus
  três setters; campos, validações, construtor, lifecycle, UUID/JPA e comportamento
  permanecem iguais. Sem trocar trim por strip/isBlank ou mudar Locale.ROOT.
- **DTOs:** SetorCreateRequest/SetorUpdateRequest/SituacaoRequest em setor.dto,
  Records com Bean Validation e campos do contrato. Construtores compactos
  normalizam antes da validação da instância; nome 1–150, sigla ASCII 1–20,
  descrição opcional até 500/vazia para null, situação obrigatória. Respostas
  SetorResponse/SetorResumoResponse têm os campos tipados previstos, com optional
  descricao retornado como null quando ausente. Validação deverá ser acionada
  pela futura fronteira de entrada após construção; o mapper não a executa.
- **Mapper:** SetorMapper interface Spring/ReportingPolicy.ERROR, criação pelo
  construtor público de Setor e conversões completa/resumida. update com
  MappingTarget, ignoreByDefault e três mappings explícitos: nome/sigla/descricao.
  SET_TO_NULL mantém semântica PUT de remoção da descrição. Não altera ID,
  versão, situação ou criação; sem consultas, regras de negócio ou transações.
- **Unitários escritos:** SetorRequestTest cria/fecha ValidatorFactory real e
  valida normalização anterior aos limites, obrigatórios, siglas inválidas,
  limites mínimo/máximo, descrição opcional e situações. SetorMapperTest usa
  Mappers.getMapper para carregar implementação efetivamente gerada, sem mock,
  SpringBootTest ou PostgreSQL; testa criação, respostas, update/atributos
  imutáveis e remoção da descrição null/vazia. ReflectionTestUtils apenas
  preenche metadata fictícia na fixture, sem alegar persistência. Os 58 testes
  anteriores estão preservados e não foram reexecutados.
- **Validações leves próprias:** revisão estática de Java/XML/herança e do diff,
  comparação da extração com as três expressões originais, preservação dos
  arquivos de teste/repository/migrations e git diff --check aprovado. Nenhum
  build, teste, scan, geração ou compilação local. target já é ignorado pelo Git;
  não foram criados/versionados SetorMapperImpl ou outros Java gerados.
- **Arquivos/documentos:** POM, NormalizacaoSetor, três setters/imports de Setor,
  cinco Records, SetorMapper e dois testes novos; AGENTS, arquitetura, ADR-015 e
  índice, README, progresso e item 50 do roteiro. Repository, V1/V2, workflows,
  Dockerfile, configurações de produção e gates preservados. Sem services,
  controllers, endpoints, paginação ou idempotência. Commit pendente.
- **Próxima ação:** revisão/versionamento pelo usuário e CI para geração/compilação,
  execução dos novos unitários e regressão dos 58 anteriores, análise da nova
  dependência e gates. Só após avaliação do mentor e nova autorização seguir
  para outro incremento da M02.02; a tarefa não está concluída.

### 2026-12-10 — M02.02 — Cadastro transacional no SetorService

- **Estado:** EM ANDAMENTO. Exclusivamente cadastrar Setor, exceção de sigla e
  testes. Demais operações e corrida completa pelo Service ficam para incrementos
  autorizados posteriores; nenhuma API de cadastro foi publicada.
- **Evidência anterior aprovada pelo mentor:** commit `bb330bd`, run
  `48671120949` aprovado na primeira tentativa; 84 testes (44 unitários e 40 de
  integração), incluindo 19 DTOs e 7 Mapper. Geração/compilação MapStruct, Trivy,
  JaCoCo e SonarQube Quality Gate aprovados. Item 50 confirmado; ADR-015 e índice
  atualizados com a aprovação. Essa evidência não valida o Service novo.
- **Inspeção inicial própria:** main acompanhando origin/main, HEAD bb330bd e
  árvore limpa. Consultados AGENTS, progresso, RF-001–004, contrato de campos e
  conflitos §2/§4, arquitetura/camadas, ADR-002/015, roadmap M02.02, testes de
  unidade/persistência/transações, segurança/operação e código existente. Sem
  leitura de .env ou credenciais. Assinaturas getConstraintName/getSQLState e
  construtores conferidos estaticamente no Hibernate gerenciado 7.4.15.Final
  já em cache via javap do JDK 21, sem compilação ou execução de aplicação.
- **Produção:** SetorService em setor.service, Service/Validated, construtor
  explícito com SetorRepository e SetorMapper final. Único método de caso de uso
  cadastrar, com Transactional e parâmetro NotNull/Valid. Reutiliza o request
  normalizado, pré-consulta existsBySigla sem filtrar situação, mapeia para
  entidade, saveAndFlush e retorna o DTO da entidade efetivamente retornada
  pelo repository, com metadata gerada na persistência.
- **Conflito e rollback:** SiglaDuplicadaException em setor.exception, mensagem
  pública fixa sem sigla recebida, SQL ou detalhes internos. A pré-consulta é
  apenas antecipação; UNIQUE permanece definitiva sob concorrência. Somente
  DataIntegrityViolationException cuja cadeia contenha ConstraintViolationException
  Hibernate com nome uk_setores_sigla e SQLSTATE 23505 na mesma violação é
  convertida. Não lê mensagens textuais PostgreSQL, não adiciona dependências
  e não usa parser genérico de erros. Causa original retida somente internamente,
  sem compor mensagem pública. Outros erros propagados com a mesma instância.
  RuntimeException mantém rollback padrão; depois de erro de flush o método
  lança imediatamente, sem mapper de resposta ou nova operação de banco.
- **HTTP futuro:** conforme contrato existente, a exceção será associada a
  HTTP 409/codigo SIGLA_DUPLICADA no incremento HTTP. Não há associação específica
  implementada agora: GlobalExceptionHandler permaneceu integralmente preservado.
- **Unitários escritos:** SetorServiceTest usa JUnit Jupiter/Mockito/AssertJ sem
  contexto ou banco. Verifica sucesso com retorno do mapper da entidade devolvida
  por saveAndFlush, ordem necessária e sigla normalizada; conflito antecipado
  sem mapper/persistência; violação conhecida em causa intermediária; outras
  constraints/SQLSTATEs, metadata ausente e falha de acesso não reclassificadas.
  Confere mensagem segura e nenhuma operação de repository/mapper após falha.
  Entidades são objetos reais simples; somente Repository/Mapper são mocks.
- **Integração escrita:** SetorRegistration reutiliza o SpringBootTest e
  PostgreSQL 18.7/Testcontainers existentes, com bean Spring real de SetorService.
  Sem Transactional no teste/suíte nem transação externa à chamada do Service.
  Cenários parametrizados ATIVO/INATIVO validam commit, UUID, criação, versão,
  campos normalizados e rejeição de sigla inclusive de cadastro inativo.
  Releituras e contagens usam novos EntityManagers/transações independentes.
  Data é comparada considerando precisão PostgreSQL de microssegundos.
  Null request e request inválido exigem ConstraintViolationException de Bean
  Validation pelo proxy e ausência de inserção; caminho de erro nome deve conter
  a propriedade do parâmetro, distinguindo-o de validação JPA isolada.
- **Falha real/limpeza:** uma fixture com NUL interno no nome provoca erro
  nativo de armazenamento de texto PostgreSQL, sem alterar schema, constraints,
  beans ou validação de domínio. Espera DataIntegrityViolationException original,
  nenhuma linha persistida e cadastro válido subsequente em outra transação.
  Não estabelece regra nova para caracteres; testa propagação/rollback de falha
  não reconhecida. Cleanup exclui somente siglas sintéticas registradas antes da
  chamada, em transação independente, inclusive após asserções com falha. A corrida
  completa pelo Service não foi executada nem implementada neste incremento.
- **Validação própria:** somente revisão estática de código, metadata Hibernate,
  transações, escopo e diff; testes anteriores e arquivos de produção existentes
  comparados contra HEAD; git diff --check aprovado. Nenhum build, Maven, teste
  ou scan local. Os 84 anteriores foram preservados. Novos unitários/integração,
  tradução e rollback real não possuem resultado de execução nesta sessão e
  aguardam GitHub Actions; não se declara sucesso dos cenários escritos.
- **Arquivos/documentação:** novos SetorService, SiglaDuplicadaException e
  SetorServiceTest; nova suíte no ColaboradorServiceApplicationIT. Progresso e
  item 51 do roteiro acrescentados; item 50 e ADR-015/índice confirmados em
  bb330bd. Sem alteração de entidades, V1/V2, DTOs, Mapper, Repository, POM,
  configurações, workflow, Dockerfile ou gates. Sem consultas/atualização/situação,
  controllers/endpoints, idempotência, Kafka ou Outbox. Commit pendente.
- **Próxima ação:** revisão/versionamento pelo usuário e CI para os novos testes
  e regressão dos 84/gates; avaliar resultados com o mentor e aguardar autorização
  antes de outro incremento da M02.02. A tarefa permanece em andamento.

### 2026-12-10 — M02.02 — Consultas RF-002, filtros e paginação

- **Estado:** EM ANDAMENTO, aguardando CI. Apenas buscarPorId/listar e suporte
  de filtros/Specifications/paginação/ordenação; sem endpoint ou aceite de acesso
  administrativo RF-002. Cadastro e testes aprovados foram preservados.
- **Evidência anterior reportada pelo mentor:** commit `f7c8859`, run
  `48685606600` aprovado na primeira tentativa, 100 testes (53 unitários e 47 de
  integração), zero falhas/erros/ignorados; Trivy, JaCoCo e SonarQube Quality Gate
  aprovados. Item 51 confirmado; essa evidência não valida as novas consultas.
- **Inspeção própria:** main acompanhando origin/main, HEAD f7c8859 e árvore
  inicialmente limpa. Lidos AGENTS, progresso, RF-002, contratos §3/§4/filtros,
  arquitetura, ADR-002, testes unidade/persistência, roadmap M02.02 e diretrizes
  de segurança/operação. Inspecionados Service, Repository e estrutura de testes.
  Sem leitura de .env, execução Maven ou acesso a credenciais.
- **Produção:** SetorRepository acrescenta JpaSpecificationExecutor<Setor>, com
  métodos existentes intactos. SetorFiltro Record usa normalização existente,
  Size(150) para nome/sigla e enum opcional. Após trim, vazio vira ausente/null.
  Consulta não reutiliza o limite de 20 caracteres da sigla de cadastro.
  SetorSpecification cria predicados Criteria somente para filtros presentes,
  combinados por AND, sem restrição implícita de situação. Nome contém sem
  distinção de caixa (lower na coluna/Locale.ROOT no valor), sigla e situação
  por igualdade. Escape ! trata !, % e _ literalmente; barra invertida é texto
  comum. Concatenação somente do valor do pattern, nunca de SQL; Criteria usa
  valores vinculados pelo Hibernate. Sem QueryDSL ou abstrações genéricas de specs.
- **Paginação/ordenação:** PageResponse<T> em common.dto contém só os cinco
  campos contratuais, com lista copiada; PageImpl não é exposto. SetorPaginacao
  é uma política pequena específica de Setor: padrao() fornece 0/20 e nome ASC,
  id ASC; validar() exige página não negativa, tamanho 1–100, consulta paginada
  e propriedades nome/sigla/situacao/criadoEm/id. Preserva ordem/direção, adiciona
  id ASC apenas se ausente. Offset calculado em long e limitado ao int exigido
  pelo JPA, rejeitando antes do repository. Comportamento técnico conferido via
  javap no PageableUtils/JpaSpecificationExecutor do Spring Data JPA 4.1.3 em
  cache, sem compilar ou executar a aplicação. Não interpreta strings/parâmetros
  HTTP; nulls são rejeitados pelo proxy, não significam defaults implícitos.
- **Service:** buscarPorId com NotNull UUID, mapper completo e exceção segura
  SetorNaoEncontradoException; listar com NotNull/Valid filtro e NotNull Pageable,
  validação interna, findAll(spec, pageable), mapper resumido por item e metadados
  da Page nativa. Ambos Transactional(readOnly=true). Página sem resultados ou
  válida além da última mantém os metadados corretos e items vazio. Método
  cadastrar, inclusive annotation e tratamento de conflitos, permanece intacto.
- **HTTP futuro:** SetorNaoEncontradoException → 404/RECURSO_NAO_ENCONTRADO;
  ConsultaSetorInvalidaException → 400/VALIDACAO_INVALIDA. Nada integrado ao
  GlobalExceptionHandler, nenhum controller/endpoint/segurança nesta entrega.
- **Unitários escritos:** SetorConsultaServiceTest com mocks de Repository/Mapper,
  sem mocks de Criteria: ID presente/ausente, DTO completo, itens/metadados,
  defaults, tamanho máximo, preservação de sorts múltiplos/id explícito, página
  além da última, unpaged, página/tamanhos internos inválidos/offset e allowlist.
  PageImpl é apenas fixture interna para simular retorno do repository.
  SetorFiltroTest usa Validator real sem contexto/banco: trim/vazio/null,
  normalização antes do limite de 150 e rejeição acima desse limite.
- **Integração escrita:** SetorQueries no contexto/PostgreSQL/Testcontainers
  existentes. Seeds sintéticos confirmados em transação própria e limpos por IDs
  no AfterEach. Confere detalhe de inativo/ID inexistente, listagem de ambas as
  situações, cada filtro, AND/mismatch, parcial sem caixa, sigla normalizada,
  caracteres %, _, !, barra invertida e composição literal. Testa ordens múltiplas,
  desempate de nomes iguais por UUID através de páginas, totais/vazios e rejeições
  pelo proxy de nulls, textos longos, size/unpaged/offset/sort inválidos.
  UUIDs esperados ordenados pelo texto canônico, evitando a comparação assinada
  de UUID.compareTo distinta da ordem PostgreSQL. Nenhum schema alterado.
- **Documentação:** contrato atualizado apenas para as decisões autorizadas
  (vazio ausente, LIKE literal, política interna/defaults/offset e HTTP futuro),
  progresso e item 52 do roteiro. Histórico anterior preservado, item 51 f7c8859
  confirmado. Commit deste incremento pendente.
- **Verificações próprias:** revisão estática de Java, Criteria, parâmetros,
  transações, escopo e diff; comparação do cadastro, métodos anteriores e demais
  fontes/configuração contra HEAD; git diff --check aprovado. Os 100 testes
  anteriores preservados. Nenhum build, teste ou scan local; geração de queries,
  comportamento PostgreSQL e novos testes ainda aguardam execução no CI.
- **Preservados/próxima ação:** entidades, V1/V2, DTOs/Mapper existentes,
  dependências, configurações, workflows, Dockerfile e gates. Sem atualização,
  alteração de situação, controllers, segurança, idempotência ou Outbox.
  Revisão/versionamento pelo usuário e CI com regressão dos 100 anteriores;
  avaliar evidências com o mentor antes de novo incremento da M02.02.

### 2026-12-11 — Nova metodologia de desenvolvimento, autonomia e versionamento

- **Estado:** diretrizes formalizadas, aguardando revisão/versionamento pelo
  usuário. Alteração exclusivamente documental, sem iniciar implementação funcional.
  M02.02 permanece EM ANDAMENTO.
- **Evidência técnica aprovada pelo mentor, reportada pelo usuário:** commit
  `02dc41f`, run `48690647707` aprovado na primeira tentativa; 139 testes (78
  unitários e 61 de integração), zero falhas, erros ou ignorados. Consultas,
  Specifications e paginação aprovadas; Trivy, JaCoCo e SonarQube Quality Gate
  aprovados. Item 52 confirmado. Não houve repetição local ou consulta remota
  para alegar verificação independente desses resultados.
- **Revisão própria:** main acompanhando origin/main, HEAD 02dc41f e árvore
  inicialmente limpa; Git/histórico, AGENTS, progresso, roteiro e próximo escopo
  do roadmap M02.02 consultados. Instruções antigas de atividades isoladas e
  autorização entre implementações do mesmo bloco removidas das diretrizes
  vigentes, mantendo os registros históricos como evidência de sua época.
- **Metodologia:** prioridade à conclusão/publicação profissional; aprofundamento
  principalmente após publicação com código-fonte, Git e roteiro. Uma instrução
  pode incluir atividades relacionadas e marcos completos quando autorizados.
  Codex resolve decisões ordinárias/correções do escopo sem pedir confirmações
  intermediárias e continua o que for independente/seguro diante de impedimentos.
  Intervenção somente indispensável, especialmente por mudança de escopo,
  conflito arquitetural, custos, credenciais, operações destrutivas ou autorização
  efetivamente ausente. Não amplia arquitetura funcional, escopo ou poderes externos.
- **Versionamento/rastreabilidade:** planejar commits antes de cada bloco,
  com implementações lógicas, código/testes/docs, preferencialmente compiláveis
  isoladamente; não misturar mudanças independentes. Preservar Conventional
  Commits em inglês e separar deltas em arquivos compartilhados. Com autorização
  expressa para commits locais, executá-los nos momentos planejados sem pedir nova
  confirmação; sem ela, fornecer limites/comandos ao usuário. Não há autorização
  de commit ou push nesta sessão. Commit realizado não equivale a CI aprovado.
- **Roteiro/qualidade:** cada implementação mantém item próprio, numeração/data
  e cronologia no formato Revisar/Por quê/Onde, com o quê/por quê/como, conceitos,
  tecnologias, arquivos/classes/métodos e commit quando disponível. Nada de apostila
  ou reescrita histórica. KISS/YAGNI/SOLID/DRY, testes, cobertura, segurança e gates
  preservados; builds/testes pesados/scans no GitHub Actions, verificações leves
  locais. Aprovação remota continua necessária onde os critérios a exigem.
- **Arquivos alterados:** somente AGENTS.md, docs/08-PROGRESSO.md e docs/10-ROTEIRO.md;
  item 53 acrescentado. Seções 7/10/11/12/13/14 e pontos relacionados de objetivo,
  procedimento inicial e validação revistos para consistência. Protocolo vigente
  da seção 8 deste progresso alinhado, sem alterar o histórico da seção 7.
- **Validação:** revisão documental e git diff --check aprovado; código de
  produção, testes, migrations, configurações, tecnologias e arquitetura funcional
  preservados. Nenhum build, teste, scan, commit, push ou deploy realizado.
  A evidência de 139 testes é anterior e reportada, não execução própria atual.
- **Limite do commit deste ajuste:** um commit documental com os três arquivos,
  sugestão `docs: formalize autonomous development methodology`, a ser executado
  pelo usuário. Hash deste ajuste ainda inexistente; não confundir com 02dc41f.
- **Próximo bloco planejado:** conclusão técnica da M02.02 — atualização,
  alteração lógica de situação e validação de concorrência, com limites de commits
  planejados antes da execução e critérios de validação do roadmap. Não iniciado
  nem autorizado por esta solicitação documental; nenhuma implementação funcional
  ou autorização de versionamento local é presumida.

### 2026-12-11 — M02.02 — RF-003: atualização cadastral de setores

- Implementado SetorService.atualizar com versão obrigatória não negativa, proxy de validação, consulta JPQL bloqueante específica e comparação anterior à mutação. Mapper atualiza somente campos cadastrais; Dirty Checking/flush retornam a versão efetiva, preservando ID, situação e criação. No-op não força incremento.
- Tratamento de uk_setores_sigla/23505 compartilhado com cadastro; conflitos otimistas reconhecidos traduzidos sem classificar outras falhas. Exceção de versão terá HTTP 412 futuramente; GlobalExceptionHandler preservado.
- Testes escritos: SetorAtualizacaoServiceTest e nested SetorUpdates no contexto PostgreSQL existente, incluindo ativos/inativos, duplicidade, no-op, validação, metadados e rollback real por texto inválido no PostgreSQL. Não executados localmente.
- ADR-016, arquitetura §6.5, contratos e roteiro item 54 atualizados. Metodologia 9a71de91 confirmada; run 48837900422 sem resultado confirmado. Revisão estática e git diff --check; CI novo pendente. Commit local `ab3ff52`, sem aprovação remota; próximo passo já autorizado: situação.


### 2026-12-11 — M02.02 — RF-004: alteração lógica de situação

- SetorService.alterarSituacao reutiliza bloqueio/versão, altera apenas situação e retorna a versão após flush quando há mudança. Mesmo em no-op exige versão atual; não exclui setor nem altera vínculos.
- Testes escritos: SetorSituacaoServiceTest e nested SetorStatusChanges no contexto existente: ativação/inativação/reativação, vínculos reais, preservação de campos, versão/no-op, inexistência, validação e ausência de efeitos nas rejeições. Execução exclusivamente no CI, pendente.
- ADR-016/arquitetura formalizam o protocolo obrigatório da M02.03: mesma trava no setor de destino, verificação ATIVO sob lock até commit da associação. PessoaService não implementado. Roteiro item 55; item 54 confirma ab3ff52.
- Revisão estática e git diff --check concluídos; commit local `e9cfa55`, sem aprovação remota. Próxima atividade já autorizada: disputas reais pelo Service e teste do protocolo, sem iniciar M02.03. M02.02 EM ANDAMENTO.


### 2026-12-11 — M02.02 — Concorrência no Service e protocolo transacional

- Adicionada nested SetorServiceConcurrency, reutilizando PostgreSQL/Testcontainers e contexto existentes. Operações reais do Service executam em transações/conexões independentes via TransactionTemplate; o primeiro flush fica retido por latch até comprovação da espera do concorrente via pg_blocking_pids. Sem mocks de persistência ou Thread.sleep.
- Testes escritos cobrem cadastro com siglas normalizadas iguais, atualização de setores distintos para mesma sigla, duas atualizações com mesma versão, atualização versus situação nas duas ordens, rollback de situação já enviada ao banco e estado final lido em nova transação. Disputas UNIQUE exigem exatamente um commit e uma SiglaDuplicadaException com metadata uk_setores_sigla/23505; disputas de versão exigem rejeição da versão obsoleta após espera real.
- Protocolo futuro de pessoa simulado apenas no teste: mesma trava de destino, ATIVO verificado sob lock até commit. Vínculo confirmado antes da inativação permanece; tentativa posterior é rejeitada sem persistir Pessoa. Isso não implementa cadastro/transferência funcional de pessoas ou PessoaService.
- Timeouts finitos nas tarefas, coordenação e SQL; encerramento do executor e remoção explícita dos registros sintéticos, pessoas antes de setores. Revisão ajustou uma fixture nova de duplicidade para comparar instantes após releitura PostgreSQL, respeitando precisão persistida; não altera testes anteriores ao bloco.
- README, índice de ADRs, inventário atual e roteiro item 56 atualizados; item 55 confirma e9cfa55. Arquivos produtivos, migrations, dependências, workflows e gates não foram alterados nesta terceira atividade.
- Validação própria exclusivamente estática e git diff --check, sem erros. Nenhum build, teste ou scan executado; compilação, totais finais, comportamento concorrente e gates aguardam GitHub Actions. Os 139 testes aprovados anteriormente continuam preservados; não se declara aprovação dos novos casos. M02.02 EM ANDAMENTO; M02.03 não iniciada.
- Três commits locais autorizados: atualização ab3ff52 e situação e9cfa55 realizados; concorrência compõe o terceiro commit autorizado, cujo hash será confirmado no próximo incremento, sem autorreferência artificial. Sem push. Próxima ação: revisão do bloco pelo usuário/mentor, publicação autorizada e validação remota antes de encerrar M02.02.


### 2026-12-11 — M02.02 — Correção do dado do teste de rollback

- Evidência reportada e verificada pelo mentor: run `48844161182` do commit `4e59765` compilou, aprovou 91 testes unitários e executou 80 testes de integração com uma falha. Todos os oito novos testes de concorrência passaram. Demais gates não foram executados devido à reprovação do Maven Failsafe; não há aprovação integral do bloco.
- Falha em `ColaboradorServiceApplicationIT.SetorUpdates.shouldRollbackDirtyChangesAfterRealDatabaseFailure`: nenhuma exceção lançada, pois o nulo no final do nome sintético era removido pela normalização com String.trim(). O dado não chegava inválido ao PostgreSQL e não exercitava o rollback pretendido.
- Correção exclusiva da fixture: nulo no interior do nome, seguido de texto, para sobreviver ao trim. Mantidas integralmente as verificações de DataIntegrityViolationException, estado persistido após rollback e atualização posterior com incremento de versão. Nenhuma alteração em produção, normalização, contratos, migrations ou quality gates.
- Referências reais conferidas no histórico local: `ab3ff52` — atualização; `e9cfa55` — situação; `4e59765` — concorrência (confirmado no item 56). Aprovação do run documental `48837900422` em `9a71de91` confirmada pelo mentor; isso não representa aprovação do bloco funcional.
- Roteiro item 57 registra interação entre normalização, String.trim() e teste de rollback. Revisão estática e git diff --check sem erros; nenhum build, teste ou scan local executado. A correção depende de nova execução remota; M02.02 EM ANDAMENTO e M02.03 não iniciada.
- Um commit local autorizado: `test: fix setor update rollback scenario`, reunindo somente teste, progresso e roteiro; hash a confirmar no próximo incremento. Sem push.


### 2026-12-11 — Bloco 02 — Encerramento do domínio de setores

- M02.02 concluída conforme evidência do mentor: f26581f/run 48847502838, primeira tentativa, 91 unitários e 80 integração aprovados; oito concorrentes aprovados; todos os gates aprovados. Item 57 confirma f26581f. Aprovação do estado integrado, não de execuções isoladas anteriores.
- Protocolo de vínculo será efetivamente aplicado em M02.03; nenhum aceite público/autorização. Bloco 02: sete commits planejados, encerramento, normalização, DTOs/mapper/repository, cadastro, consultas, atualização não sensível e concorrência/proteção de dados. M02.03 EM ANDAMENTO, novas entregas dependem de CI.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `f26581f`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 02 — Normalização, validação de CPF, telefone E.164 e Configuration Properties

- Implementadas normalizações reutilizáveis e validação de telefone por libphonenumber 9.0.45 (release/POM oficiais conferidos, Java 8 compatível com 21, versão explicitamente fixada). CPF usa validador já disponível; DTOs do próximo incremento aplicarão as constraints semânticas.
- Lista corporativa por ConfigurationProperties, vazia por padrão com rejeição segura; comparação de domínio completo. Testes unitários escritos para normalização, CPF, telefone e domínios. Migrações e testes anteriores preservados; nova dependência e execução pendentes no CI.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `977bf20`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 02 — Repository, DTOs por papel, MapStruct e associação ManyToOne LAZY

- DTOs por papel e requests internos não sensíveis, sem CPF/e-mail/matrícula editáveis. Respostas exatas do contrato, sem versão de integração; resumo sem CPF/telefone. Mapper Spring/ERROR com allowlist; setor passado explicitamente na criação e resolvido fora do mapper.
- Repository usa consultas derivadas globais e por papel, JpaSpecificationExecutor. Não foram criadas consultas de exclusão do próprio ID sem necessidade de alteração de identificadores únicos. Testes de DTOs/mapper gerado e repository escritos, aguardam CI.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `a8ef0d5`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 02 — Cadastro transacional, unicidade global e regras de associação por papel

- Cadastro de gerente/colaborador com lógica compartilhada, domínio fail-closed, unicidade global e tradução somente das três constraints conhecidas/23505. Setor opcional para gerente, obrigatório para colaborador; existência/ATIVO conferidos sob findByIdForUpdate até commit. Flush precede a resposta, integração inicia em 1.
- Testes unitários e integração escritos para papéis/situações, metadados, unicidade, domínio, vínculos, validação por proxy e rollback real. Testes usam domínio fictício explicitamente configurado. Não representa conta provisionada ou API pública. Execução pendente no CI.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `89ddedd`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 02 — Specifications, paginação e consultas segregadas por papel

- Consultas readOnly segregadas por papel; papel incompatível retorna recurso inexistente. Nome literal case-insensitive com escape !/%/_, situação/setorId por AND, sem filtros sensíveis. Defaults 0/20, máximo 100, offset JPA limitado e desempate ID; validação comum extraída sem mudar allowlists/erros de Setor.
- Testes escritos para filtros, papéis, metadados, páginas vazias, ordenação e contagem real de carregamento de Setor via estatísticas Hibernate somente no teste (não deve carregar entidades Setor para mapear IDs). Execução pendente no CI.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `f981d7a`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 02 — Atualização cadastral, controle de versão e transferência de setor

- Atualização não sensível por papel com versão obrigatória não negativa, @Version e trava de Pessoa inclusive em no-op. Mapper permite nome/cargo/data/telefone; Service resolve mudança de setor. Transferência trava destino e exige ATIVO até commit, vínculo inalterado pode permanecer inativo; gerente pode remover, colaborador não.
- ADR-017 registra ordem Pessoa antes de um único setor de destino, sem lock da origem nem fluxo inverso. Preservados CPF/matrícula/e-mail, papel/situação, ID/criação e integração. Testes unitários/IT escritos para transferência, histórico, versão/no-op, proxy, rollback e metadados; aguardam CI. Rotas, alterações sensíveis e M02.04 não iniciadas.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `29beb4d`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 02 — Concorrência no domínio de pessoas, integridade transacional e proteção de dados nos logs

- Testes escritos de concorrência real entre papéis para CPF/matrícula/e-mail exigem um commit e rejeição pela constraint/23505. Versão concorrente inclui tentativa no-op. Cadastro e transferência disputam inativação nas duas ordens com Services reais; validação do estado final/rollback e preservação de vínculos em nova transação.
- Reaproveitado helper transacional antes local à suite SetorServiceConcurrency no mesmo contexto Testcontainers, preservando os oito cenários anteriores e evitando infraestrutura duplicada. Latches, pg_blocking_pids, timeouts SQL/tarefas e encerramento/limpeza explícitos; sem Thread.sleep.
- Categorias JDBC específicas error/warn/batch/bind/extract OFF em configuração comum; demais logs Hibernate preservados. PessoaService registra apenas códigos estáveis, sem valores/throwables. Categoria error confirmada pelo mentor e nos fontes Hibernate disponíveis em cache (7.4.13); sem inferir nova resolução Maven. Regressão escrita captura mensagens/throwables/MDC durante violações reais com dados fictícios.
- Revisão estática adicional: XML do POM válido, delimitadores Java e métodos anteriores conferidos; migrations, Dockerfile e workflows sem deltas. BOM local Boot 4.1.3 conferido: libphonenumber não gerenciada, justificando versão própria. Isso não substitui resolução/compilação no CI.
- Logs do servidor PostgreSQL/infraestrutura permanecem pendência operacional explícita antes de publicação, sem alteração de infraestrutura neste bloco. README, arquitetura, contratos, segurança, operação, ADRs, progresso e roteiro atualizados. Nenhuma rota, conta, saga, idempotência ou Outbox implementada; M02.04 não iniciada. M02.03 EM ANDAMENTO aguardando compilação/testes/gates integrados no GitHub Actions.

- Revisão estática e git diff --check executados; builds/testes/scans locais não executados. Commit anterior confirmado: `fdb7202`. Commit deste incremento autorizado; hash será confirmado no seguinte. Sem push.

### 2026-12-11 — Bloco 03 — Autonomia permanente e versionamento por implementação

- Autorização permanente expressa do usuário para commits locais no escopo autorizado, válida nos próximos blocos. Conventional Commits em inglês, sem alterações alheias ou acúmulo independente. Permissões da ferramenta continuam obrigatórias. Sem autorização para push/deploy/destruição ou ampliação de escopo. Bloco 03 planejado em sete commits, sem execução pesada local.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `30685ef`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — Bloco 03 — Encerramento do domínio de pessoas

- Evidências reportadas pelo mentor: 30685ef/run 48912978570, primeira tentativa, 123 unitários/103 integração e gates aprovados, sem falhas/erros/ignorados; sete commits do Bloco 02 conferidos e libphonenumber integrada. Item 64 confirma 30685ef.
- M02.03 concluída pelo estado integrado, não por validações isoladas dos commits. ADR-016 efetivamente aplicado/testado em PessoaService. Logs do servidor PostgreSQL continuam pendentes antes de publicação. M02.04 em andamento; sem endpoints/autorização ou provisionamento entregue.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `54fc66c`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — Bloco 03 — Contratos assíncronos, JSON Schema e versionamento de eventos

- Schemas de leitura/produção e exemplo fictício versionados antes da Outbox. NetworkNT 3.0.9, Apache 2.0, Java 17+/Jackson 3.1.8, fontes oficiais conferidas e BOM local compatível; dependência somente de teste. Formatos explicitamente assertivos. Testes positivos/negativos escritos; execução/compilação no CI pendentes. Sem Spring Kafka ou eventos futuros.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `ad3f491`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — Bloco 03 — Transactional Outbox, JSONB, Flyway e propagação transacional

- Outbox com UUID, FK, versão, ocorrência/registro UTC, payload JSONB consistente/imutável e UNIQUE pessoa/versão. Estado PENDENTE e índice parcial; sem publicação/lease/ACK. Serialização Jackson gerenciada, MANDATORY. Testes de persistência/schema/duplicidade/imutabilidade/rollback escritos.
- Teste histórico V1→V2 agora compara a versão do schema compartilhado capturada antes do teste, em vez de assumir V2 como última após novas migrations; mesma garantia de isolamento preservada. V1/V2 inalteradas. Execução no CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `3762da6`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — Bloco 03 — Idempotência, hashing, constraints e controle de concorrência

- Infraestrutura MANDATORY com JdbcTemplate/JPA no mesmo DataSource; INSERT ON CONFLICT e bloqueio consistente. SHA-256 de JSON recursivamente ordenado, versão esperada e formato de canonicalização incluídos; somente DTOs permitidos, sem entrada bruta/segredos persistidos.
- Resultado original durável, conflitos por entrada divergente, replay anterior à mutação/versão, retenção inicial 7 dias configurável e limpeza em lotes SKIP LOCKED. Protege pendências e pessoa com Outbox pendente. Testes unitários/IT escritos para hash, replay, conflito, rollback, conexão compartilhada e retenção; execução CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `d9e5b0b`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — Bloco 03 — Orquestração de serviços, atomicidade e integração entre domínio, idempotência e Outbox

- Cinco operações orquestradas: cadastro de setor/colaborador/gerente e atualizações internas não sensíveis por papel. Pessoa/evento/resultado na mesma transação; evento da entidade persistida, integração 1. Setor/atualizações sem eventos.
- Ordem de locks documentada: chave idempotente, Pessoa ao atualizar e único Setor de destino. API futura deve usar exclusivamente estes fluxos após autorização atual; núcleos não viram endpoints. Testes escritos de sucesso/replay/conflito e snapshot preservado após alterações posteriores; CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `70e5ec9`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — Bloco 03 — Atomicidade, rollback, repetição idempotente e concorrência distribuída

- Novos testes escritos: mesma chave concorrente com entrada normalizada equivalente cria um cadastro/evento; payload divergente rejeita; atores/recursos isolados; falha de negócio desfaz reserva; repetição preserva snapshot mesmo após alteração posterior e não reavalia versão persistida nem repete efeitos.
- Fault injection com CHECKs temporárias específicas de fixtures, removidas em finally: falha real ao inserir Outbox ou concluir resposta exige rollback de pessoa/evento/reserva e permite nova tentativa válida. Não são migrations de produção nem mocks no caminho real.
- Retenção testa pendente, não expirado e resultado de pessoa protegido por Outbox pendente; evolução V2→V4 preserva pessoa e setor em schema isolado, removido pelo próprio teste. Conteúdo real de evento validado contra schema e logs capturados sem CPF/matrícula/nome/telefone/credenciais; parâmetros JDBC restringidos.
- Revisão incluiu marcador estável de contrato de entrada no hash para evitar aliasing entre DTOs por papel, e formato STRING explícito do timestamp do evento para garantir RFC3339 UTC independente de defaults de Jackson. Testes unitários complementares de reserva/replay/conflito e retenção padrão escritos.
- Validações próprias: XML do POM, sintaxe JSON, delimitadores Java, preservação de métodos dos testes anteriores e git diff --check. V1/V2, workflow, Dockerfile e gates preservados. Nenhum build/teste/scan local. Compilação, 226 testes anteriores e novos testes/gates aguardam CI; não declarados aprovados. M02.04 EM ANDAMENTO; sem M02.05, endpoints, autenticação/autorização, Kafka produtor/consumidor, publisher, saga ou provisionamento.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `591e48f`. Hash deste incremento será confirmado no seguinte; sem push. Novas implementações aguardam CI.

### 2026-12-11 — M02.04 — Compatibilidade das fixtures de e-mail com o contrato

- Evidências reportadas pelo mentor para `4612037`, run `48918955911`: tentativa 1 falhou por HTTP 429 do Maven Central. Tentativa 2 resolveu a dependência e compilou; 136 testes unitários executados, 135 aprovados e uma falha em CadastroEventContractTest.shouldAcceptExampleAndOptionalConsumerFieldsButRejectExtraProducerData, linha 20 original. Não foi reportada aprovação de integração/gates posteriores.
- NetworkNT rejeitou colaborador@empresa.example em format: email (RFC 5321); erros de unevaluatedProperties também reportados podem ser derivados da falha base, sem evidência suficiente de defeito no fechamento do schema. Não foi desabilitada nenhuma asserção nem relaxado schema.
- Alterados exemplo JSON e exemplo Kafka documental, todas as fixtures @empresa.example/maiúsculas correspondentes, allowlist em application-test.yml e asserções associadas para empresa.example.com, sob domínio reservado IANA. Inclui payloads reais de Outbox/atomicidade e predicados de fault injection, além de fixtures equivalentes do hash. Casos de domínio corporativo proibido mantêm domínio distinto, também documental quando aplicável.
- Compatibilidade: @Email cadastral/allowlist e format: email não são equivalentes automaticamente, conforme aceitação cadastral anterior versus rejeição reportada pelo schema. Nota em docs/contracts/kafka/README.md; não há mudança no validador de produção nem garantia universal para domínios reais. Uso de .example.com evita depender da aceitação de TLD reservado por cada implementação.
- Testes negativos agora validam a fixture base no produtor antes da mutação, verificam a keyword e o valor inválido no contrato base e preservam a rejeição do produtor. Propriedades extras verificam exclusivamente unevaluatedProperties; e-mail de sintaxe inválida isola format sem depender do pattern. Novo teste compara a aceitação do endereço documental pelas duas camadas.
- Item 71 confirma `4612037`; item 72 registra dados sintéticos/contratos. Revisão estática e git diff --check sem erros. Nenhum build/teste/scan local executado; correção e eventual desaparecimento de erros derivados serão confirmados pelo CI. M02.04 EM ANDAMENTO; M02.05 não iniciada. Commit local: fix: align event contract test fixtures with email validation, hash a confirmar no próximo incremento; sem push.


### 2026-12-12 — Bloco 04 — Encerramento da infraestrutura de idempotência e Outbox

- Mentor confirmou 9bfcab5/run 48920754891 tentativa 2: 254 testes (137/117), sem falhas/erros/ignorados, todos os gates/cache aprovados, oito commits e V3/V4/ADR-018 revisados. Item 72 confirma 9bfcab5. Histórico de HTTP 429 e falha de e-mail sintético preservado, sem inferir execução individual por commit.
- M02.04 concluída; M02.05/M02 em andamento. Bloco 04 em sete commits, sem exposição HTTP produtiva. Kafka, autorização, automatização de limpeza e logs PostgreSQL permanecem pendentes.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `9bfcab5`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 04 — Rastreabilidade e organização do estudo técnico

- Preservada sequência 01–73 e formato Revisar/Por quê/Onde. Itens recentes recebem links reais a classes/métodos; continuidade remete aos encerramentos sem apagar o estado histórico. Base ded73bb separada da revisão de 12/12/2026.
- Índice conciso relaciona Persistence Context, Dirty Checking, Optimistic/Pessimistic Locking, SELECT FOR UPDATE, INSERT ON CONFLICT DO NOTHING, MANDATORY, READ_COMMITTED, SHA-256, canonicalização, JSONB, Outbox, idempotência, atomicidade/rollback ao código existente. Caminhos relativos e sequência conferidos estaticamente; auditoria prévia dos 72 itens confirmada pelo mentor.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `114e0ea`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 04 — OpenAPI, Swagger e contratos REST executáveis

- Versionadas onze operações com schemas, exemplos, filtros/ordenações, headers, Bearer, Problem Details e códigos. Springdoc 3.2.1 test-scope, Apache 2.0, compatibilidade Boot 4.1 declarada na matriz oficial; Swagger-core 3/Jackson 3, gerenciamento Boot preservado.
- Recursos para geração/conferência em teste preparados; controllers reais e comparação executável serão compostos no último incremento. Sem UI/runtime Springdoc; api-docs desativado no perfil de teste normal. Diferenças de nomes genéricos, nulabilidade e normalização documentadas; integração efetiva no CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `38448ac`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 04 — Semântica HTTP, versionamento por ETag, validação de headers e ProblemDetail

- Headers canônicos com rejeição de múltiplos/listas/wildcard/fraco/overflow e ausência 428/400. Paginação HTTP estrita reutiliza allowlists via SetorPaginacao/PessoaPaginacao; mantém transações/concorrência no núcleo.
- Advice mapeia domínio a 400/404/409/412/428, preserva nativos/Allow, RFC9457/trace real, sanitização e falhas de retorno 500. JSON desconhecido rejeitado por configuração Jackson nativa. Unitários e slice MVC escritos, CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `a5d21a4`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 04 — Spring MVC, REST Controllers, ResponseEntity e camada HTTP de setores

- SetorController preparado no pacote irmão do scan principal: cadastro/consulta/listagem/atualização/situação. POST exclusivamente ComandosCadastrais com Principal e chave; demais operações SetorService, sem regra/lock duplicados ou exclusão.
- Location relativo e ETag da versão cadastral; atualização/situação exigem If-Match. Teste no contexto PostgreSQL existente verifica ausência de registros administrativos e GETs 404, incluindo Swagger/api-docs. Testes MVC de comportamento serão completados no incremento final; execução CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `9041d15`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 04 — Controllers de pessoas, identidade do ator, DTOs e integração com a camada de aplicação

- Controllers de pessoas fora do scan, somente POST/GET/listagem. Ator exclusivamente do Principal autenticado, UUID obrigatório; Idempotency-Key validada, ComandosCadastrais exclusivo no cadastro, consultas por papel no núcleo, no-store em sucesso com dados pessoais. Sem PUT/PATCH, consulta própria ou autenticação produtiva.
- Binding de filtros usa @Valid ModelAttribute nativo e verificação de parâmetros repetidos/desconhecidos, incluindo setores; evita depender da validação do mock do Service ou duplicar constraints em Controller. Identidades/métodos/segurança serão testados via Spring Security Test no contexto isolado do último incremento; CI pendente.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `1070a88`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 04 — MockMvc, testes de contrato, Spring Security Test e preparação segura de APIs

Implementados testes MVC com controllers reais e serviços/orquestrador substituídos por Mockito: cadastro, consultas, mutações de setor, headers, validação, paginação, erros sanitizados, identidade e segregação. Spring Security Test fornece os principals; CSRF permanece habilitado no contexto isolado. A política de GERENTE desse contexto não comprova autenticação JWT, sessão ou autorização produtivas.

Springdoc 3.2.1 gera a especificação em target/contracts/colaborador-v1.generated.json durante o teste; comparação independente cobre operações, schemas, parâmetros, respostas e headers relevantes. Corpos HTTP são validados contra o contrato normativo. Diferenças de normalização e metadados estão em docs/contracts/README.md. Anotações nativas explicitam 201; Principal UUID é exigido também nas consultas. Classes HTTP continuam fora do scan, sem propriedade de bypass.

Dependências adicionais exclusivamente de teste: spring-security-config, spring-security-web e spring-security-test, versões gerenciadas pelo BOM (7.1.3 na leitura estática do BOM local; resolução efetiva e compatibilidade aguardam CI). Sem starter produtivo, autenticação padrão ou mudança de gates. Spring Framework 7.0.11 identificado no BOM local. Springdoc permanece test-scope, Apache 2.0, sem UI.

Diagnóstico automatizado documenta que @Email aceita endereço com TLD .example rejeitado pelo format: email do schema Kafka. Nenhuma validação foi relaxada; solução semântica permanece obrigatória antes da publicação do produtor na M03.01. A baseline aprovada continua sendo 254 testes em 9bfcab5, run 48920754891 tentativa 2, reportada pelo mentor. Nenhum novo teste ou gate foi executado localmente; M02.05 e M02 permanecem EM ANDAMENTO até aprovação integrada.

- Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior confirmado: `25d163d`. Hash desta entrega confirmado no próximo incremento; sem push. Novos testes/compilação/gates aguardam CI.

### 2026-12-12 — Bloco 05 — Encerramento do domínio cadastral e preparação dos contratos REST

Mentor confirmou 057733d/run 48928116944, primeira tentativa, 319 testes (201 unitários/MVC e 118 integração), todos gates aprovados. M02.05/M02 concluídas; M03.01 iniciada, sem M03.02. Preservadas pendências de identidade, autorização, alterações sensíveis e logs PostgreSQL.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `057733d` confirmado. Implementação nova aguarda CI; sem push.

### 2026-12-12 — Bloco 05 — Compatibilidade de contratos, validação de e-mail e garantia de integridade de eventos

NetworkNT 3.0.9 promovido de teste a runtime, sem alteração de versão. Fonte única de schemas no classpath; documentação usa symlinks. Validação assertiva antes da persistência Outbox; e-mail incompatível resulta 400/VALIDACAO_INVALIDA, falhas estruturais 500. Escritos testes de regressão e rollback de pessoa/reserva/evento; não executados localmente. Cadastros internos de domínio continuam núcleos; fluxos públicos futuros usam orquestração. Publicador deverá validar também eventos legados e mantê-los pendentes com alerta sanitizado.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `cf06469` confirmado. Implementação nova aguarda CI; sem push.

### 2026-12-12 — Bloco 05 — Spring Kafka, brokers, tópicos, partições, serialização e configuração do produtor

Adicionados starter Kafka e Testcontainers Kafka, gerenciados pelo Boot 4.1.3. BOM local: Spring Kafka 4.1.3/kafka-clients 4.2.2/Testcontainers 2.0.5. Fontes oficiais consultadas; versões efetivamente resolvidas pendentes de CI. Broker local apache/kafka:4.2.2, três partições/retencões e kafka-init preservados. Configuração externa em staging/prod; sem credenciais. Listener seguro não registra chave, valor ou throwable.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `f155c04` confirmado. Implementação nova aguarda CI; sem push.

### 2026-12-12 — Bloco 05 — Concorrência entre réplicas, SKIP LOCKED, leases, fencing e recuperação

V1–V4 preservadas; V5 substitui constraint de estado PENDENTE por estados recuperáveis e preserva imutabilidade/versão inicial. Claim SKIP LOCKED retorna um único evento, sem expirar fila de lote; updates exigem token atual e lease vigente. Backoff respeitado pelo banco; versões anteriores não publicadas impedem avanço. Retenção idempotente protege PENDENTE e EM_ENVIO. Não há garantia de ordenação física após timeout/ACK incerto, nem exactly-once. Testes reais serão adicionados no incremento 86 e executados no CI.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `0f9ef1e` confirmado. Implementação nova aguarda CI; sem push.

### 2026-12-12 — Bloco 05 — KafkaTemplate, ACK, chave de particionamento, entrega at-least-once e idempotência do produtor

Publicador com Propagation.NEVER valida eventos legados e aguarda ACK finito. Só então confirma token vigente em nova transação curta. Timeout não confirma nem garante ausência de emissão; falha PostgreSQL após ACK preserva republicação. Resultado categorizado sem mensagem bruta/PII. Testes unitários escritos para payload/chave, ACK, falhas, fencing e contrato inválido; execução pendente no CI. W3C é responsabilidade da observação oficial do template com contexto real, sem contexto histórico artificial.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `c887ad7` confirmado. Implementação nova aguarda CI; sem push.

### 2026-12-12 — Bloco 05 — Scheduling, Polling Publisher, backoff exponencial, jitter, retenção e métricas

Polling 1s/lote100, backoff exponencial com jitter até60s, sem descarte por tentativas. Lease45s/ACK20s, janela30s e scheduler shutdown60s; processa um claim por envio. Retenção7d e limpeza1h em lotes limitados incluindo idempotência existente. Métricas sem IDs/PII e alertas fixos limitados por intervalo. Test profile desliga scheduler para execução determinística. Escritos testes unitários de limites, backoff, encerramento e limpeza, aguardando CI.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `d6c348f` confirmado. Implementação nova aguarda CI; sem push.

### 2026-12-12 — Bloco 05 — Testcontainers Kafka, testes distribuídos, recuperação, duplicidade e falhas de comunicação

Testes reais escritos com PostgreSQL 18.7 e Kafka 4.2.2/Testcontainers, sem Embedded Kafka ou dependência do Compose. Script de tópicos original executado no broker do teste. Cobertura prevista: cadastro→Outbox→Kafka, snapshot/schema/chave/W3C, ACK, rollback, claim concorrente/SKIP LOCKED, recuperação/fencing, backoff/repetidas falhas, pausa real do broker e cadastro durante indisponibilidade, falha PostgreSQL real após ACK/republicação, limpeza concorrente/retencão e evolução V4→V5 preservando setor/pessoa/payload. Logs/labels são conferidos com dados fictícios. Consumidores somente de teste; sem garantia de ordenação para eventos futuros.

Revisão final refinou limites de metadados Kafka (3s) e validação startup de max.block/delivery/ACK versus lease, além de INFO em categorias que emitiriam record em DEBUG/TRACE. Validação de schema usa allowlist nativa de referências e metaschemas embarcados, sem busca remota; JsonMapper é reutilizado. O teste histórico V2→V4 foi fixado em target4, sem reduzir suas asserções. Cenário diagnóstico de e-mail foi substituído por regressão, conforme autorização; demais testes preservados.

Dependências: starter Kafka e Testcontainers Kafka pelo BOM Boot 4.1.3 (versões gerenciadas 4.1.3/4.2.2/2.0.5), NetworkNT3.0.9 promovido ao runtime. Fontes oficiais registradas na operação. Nenhum build/teste/scan local; a compilação, execução, segurança, cobertura e gates do conjunto novo permanecem pendentes. Última aprovação reportada: 057733d/run48928116944, 319 testes, antes deste bloco. M03.01 EM ANDAMENTO; consumidor/Inbox/DLT/quarentena/provisionamento/segurança e logs PostgreSQL pendentes; sem M03.02/push/deploy.

Revisão estática e git diff --check; nenhum build/teste/scan local. Commit anterior `882cd9a` confirmado. Implementação nova aguarda CI; sem push.

Conferências leves efetivamente executadas: parse XML do POM e JSON dos contratos; sequência 1–86 e existência dos links do roteiro; delimitadores Java (conferência léxica, não compilação); comparação byte a byte de V1–V4, conteúdo dos schemas oficiais e Compose/Dockerfile/workflow contra 057733d; preservação dos métodos anteriores, exceto substituição autorizada do diagnóstico de e-mail. git diff --check sem erros. Nenhum processo Docker/Maven/scan foi iniciado.

### 2026-12-12 — Correção da composição do teste de legado Outbox

- Evidência reportada pelo mentor: run `49002419813`, tentativa 1, commit `af8c32b`, falhou na compilação de KafkaOutboxIT.java (linha 178 naquele commit). O construtor de PollingOutbox requer MetricasOutbox, mas recebeu MeterRegistry. Não há evidência de aprovação dos testes/gates para esse estado; a última aprovação integrada continua 057733d/run48928116944.
- Correção restrita ao teste: injetar o bean real MetricasOutbox e fornecê-lo à instância local. MeterRegistry continua sendo utilizado nas asserções das métricas. Manter polling independente é necessário para isolar proximoAlerta, estado do limitador compartilhado pelo singleton Spring; reutilizar esse singleton poderia suprimir o alerta exigido pelo teste conforme a ordem dos cenários.
- Preservadas todas as asserções de processamento, estado PENDENTE, código CONTRATO_INVALIDO, alerta sanitizado, ausência de dados pessoais nos logs, backoff e integridade do evento. Nenhum código produtivo, dependência, migration ou gate alterado.
- Revisadas estaticamente as duas instanciações de PollingOutbox nos testes, as assinaturas e dependências de PublicadorOutbox e MetricasOutbox; nenhuma outra incompatibilidade semelhante identificada nessa revisão. Isso não equivale a compilação aprovada.
- Revisão estática e git diff --check executados; sem builds, testes ou scans locais. Roteiro: af8c32b confirmado no item 86, item 87 acrescentado. Commit local autorizado: fix: correct outbox polling dependency in integration test. Hash confirmado posteriormente, sem commit de autorreferência.
- M03.01 permanece EM ANDAMENTO, aguardando CI; M03.02 não iniciada. Sem push.

### 2026-12-12 — Remediação das bibliotecas de compressão do Kafka

- Mentor confirmou `74edecd`/run `49004504344`, tentativa 1: compilação e 349 testes aprovados (215 unitários/MVC, 134 integração, incluindo 15 KafkaOutboxIT), zero falhas/erros/ignorados; Docker Build aprovado. Trivy reprovou dependências Java no código-fonte e imagem, SonarQube não executou. Não declarar aprovação integral; última evidência de todos os gates permanece 057733d.
- CVE-2026-106451 em at.yawk.lz4:lz4-java 1.11.2, corrigida em 1.11.4; CVE-2026-108106/CVE-2026-93451 em org.xerial.snappy:snappy-java 1.1.10.7, corrigidas em 1.1.10.9. Releases, advisories e correção do mantenedor consultados; fontes detalhadas no README. Divergência de severidade LZ4 (Low no advisory do mantenedor, HIGH no relatório Trivy) registrada sem flexibilizar o gate.
- Origem transitiva confirmada pelo POM publicado de kafka-clients 4.2.2: ambas declaradas runtime, trazidas por Spring Kafka/módulo Boot/starter. BOM Boot 4.1.3 local não contém gerenciamento/propriedade dessas coordenadas. Implementados dois overrides em dependencyManagement com propriedades locais usadas explicitamente. Nenhuma dependência direta nova, exclusão ou mudança de escopo; Boot/Spring Kafka/Kafka Clients e demais dependências preservados.
- Disponibilidade: consulta HTTPS somente dos POMs oficiais kafka-clients4.2.2, LZ4 1.11.4 e Snappy 1.1.10.9, todos HTTP 200/XML válido. Primeira consulta via shell teve DNS bloqueado pelo sandbox; consulta autorizada fora dele funcionou, sem instalar artefatos ou repetir cargas pesadas. Compatibilidade estática: alvos Java7/8 e limites LZ4 compatíveis com Kafka; compatibilidade binária/operacional efetiva aguardam CI. Não foi executada resolução Maven local, build, teste ou scan.
- Overrides temporários: remover individualmente quando gestão oficial Boot/BOM ou Kafka adotado fornecer versões corrigidas compatíveis, após conferir a resolução efetiva, ausência das antigas no JAR/imagem e aprovação de testes/Trivy/demais gates. Não são soluções permanentes nem substituição geral do BOM.
- Revisão estática do POM/documentação e git diff --check; roteiro 87 confirma 74edecd e item88 registra esta implementação. Código Java, testes, migrations, Dockerfile, Compose, workflow e política de segurança inalterados. Commit local autorizado: fix: remediate Kafka compression dependency vulnerabilities; hash confirmado em incremento posterior, sem commit de autorreferência.
- M03.01 EM ANDAMENTO até aprovação integral do CI. Sem push, sem M03.02.

### 2026-12-12 — Bloco 06 — Encerramento da publicação confiável de eventos Kafka

Mentor confirmou16ea815/run49007205144 na primeira tentativa, 349 testes/gates, versões LZ4/Snappy e nove commits. M03.01 concluída. Histórico af8c32b/74edecd e correções preservado. M03.02 iniciada, sem M03.03.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `16ea815` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

### 2026-12-12 — Bloco 06 — Microsserviços independentes, isolamento de bancos e fundação Spring Boot

Criada fundação Java21/Boot4.1.3 independente, identidade_db/identidade_user, porta8081 e loopback. Copiados Wrapper e checksum já aprovados e Docker multi-stage com digests/remediação glibc/usuário não root. POM sem MapStruct/libphonenumber/Springdoc/segurança HTTP desnecessários; Kafka/NetworkNT/OTel/JPA/validação/Actuator/testes/JaCoCo pelo padrão aprovado. Profiletest isolado por ServiceConnection. Testes de contexto/UTC/configuração/health/restrição escritos, não executados. Migração inicial real de contas será a atividade4; sem migration artificial.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `708fc1a` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

### 2026-12-12 — Bloco 06 — Monorepo, pipelines independentes, agregação de cobertura e qualidade contínua

Pipeline evoluído sequencialmente no job existente; ambos clean verify, relatórios obrigatórios, Docker/Trivy com gates HIGH/CRITICAL e upload always14dias. Sonar único após duas coberturas, caminhos absolutos por módulo; OIDC/SHAs/Quality Gate preservados. CacheMaven chave monorepo restrita ao ambiente, cacheDocker distinto por serviço; sem filtros prematuros. Timeout60min; execução remota pendente. Harness entre processos reais será adicionado no incremento96, sem dependência produtiva entre aplicações.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `a70c8ea` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

Validação desta etapa: parse YAML/XML e bash -n dos comandos aprovados. actionlint não estava instalado; tentativa de obtenção oficial/checksum bloqueada por HTTP403/rate limit da API GitHub, sem repetição. Revisão semântica manual realizada; execução remota pendente.

### 2026-12-12 — Bloco 06 — Modelagem de identidade, estados de conta, invariantes e fences de segurança

Modelados conta local, pessoaId/e-mail únicos, papel imutável, snapshot cadastral, PENDENTE_ATIVACAO, versões observada/segurança/@Version e timestampsUTC. Restrições independentes pré-conta preservadas em tabela local; âncora via INSERT ON CONFLICT+FOR UPDATE antes de demais locks. V1 real do identidade-service, sem modificar migrations do colaborador. Unitários escritos; integração PostgreSQL seguirá no incremento94/96, CI pendente.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `da363b7` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

### 2026-12-12 — Bloco 06 — Inbox Pattern, deduplicação, hashing, constraints e idempotência do consumidor

Inbox persiste somente identificadores, versão/tipo/hash/data; campos opcionais futuros são tolerados e excluídos do hash, campos conhecidos e eventId permanecem vinculados. ON CONFLICT DO NOTHING e leitura consistente sob âncora, sem captura de UNIQUE. Nenhuma limpeza automática; mínimo90dias e preservação de fences após futura limpeza. Teste unitário de ordem/campos opcionais/divergência escrito; PostgreSQL real no incremento94/96, sem execução local.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `934e21a` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

### 2026-12-12 — Bloco 06 — Provisionamento de contas, consistência eventual, atomicidade Inbox e regras de segurança

Implementado núcleo transacional READ_COMMITTED com schema de leitura tolerante, validação de formatos e somente classpath; cópia física do schema tem cmp obrigatório no CI contra fonte normativa. Inbox e conta rollback juntas; reentrega equivalente não muta conta, divergência rejeita; snapshot novo/antigo não sobrescreve conta existente. Restrição pré-conta preservada e INATIVO inelegível; nenhuma ativação/convite/sessão/credencial. Testes reais escritos de papéis, UUID/versões, deduplicação, unicidade, restrições e rollback por constraint PostgreSQL, não executados localmente.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `f12ea1d` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

### 2026-12-12 — Bloco 06 — KafkaListener, consumer groups, offsets, acknowledgments e processamento at-least-once

Listener chama processarKafka transacional sem transação própria; chave textual estrita validada antes de locks. AckMode.RECORD/autoCommitfalse; erro sanitizado sem causa bruta e CommonContainerStoppingErrorHandler param consumo, sem descarte/commit por esgotamento. Limitação: poison pill pode parar todas partições até intervenção/restart autorizado; retry/DLT/quarentena completos continuam M03.03. Timeouts finitos, observação nativaW3C e contadores de baixa cardinalidade. Testprofile não auto-inicia listener; testes reais o iniciarão explicitamente. Unitário escrito, CI pendente.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `4e35154` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

### 2026-12-12 — Bloco 06 — Testes entre microsserviços, integração Kafka real, offsets, duplicidade e consistência eventual

Escritos testes de contrato/formato, papéis/estado pendente, unicidade/duplicação/divergências, versões antigas/futuras, extras compatíveis, rollback PostgreSQL, chave Kafka, concorrência e restrição pré-conta. KafkaConsumerIT verifica offset após commit, parada sem ACK em falha real de constraint e retomada, janela pós-commit/pre-offset com fault injection test-only, W3C real e logs/métricas sem dados pessoais.

Harness externo test-only com dois PostgreSQL e Kafka Testcontainers inicia identidade pelo JAR e colaborador por launcher exclusivo de teste, em JVMs separadas e bancos/usuários distintos. Cadastro real ComandosCadastrais→Outbox→polling→Kafka→consumer→conta/Inbox; replay do JSON original confirma offset sem duplicar efeitos. Nenhum endpoint de bypass ou dependência Maven produtiva cruzada; classpath isolado da fixture, ambiente dos processos restrito e logs efêmeros não publicados. Harness exige ambos builds prévios; cada serviço mantém build independente. CI executa harness separadamente e Sonar agrega um único projeto com ambos módulos e harness classificado como testes.

Novas dependências somente de teste: Awaitility4.3.0 gerenciado; harness usa JUnit/AssertJ/Testcontainers/KafkaClients/JDBC pelo BOM, com overrides de compressão aprovados. PluginDependency3.10.0 gera classpath sem repetir testes. Nenhum build/teste/scan local; compilação, contagem de testes, cobertura, imagens, resolução e gates do novo estado aguardam CI. M03.02 EM ANDAMENTO; sem M03.03, login/JWT/BCrypt/sessão/convite/ativação/saga, push ou deploy. Última aprovação reportada continua16ea815/run49007205144, anterior ao bloco.

Revisão estática e git diff --check; sem builds/testes/scans locais. Commit anterior `63fe703` confirmado; hash desta entrega confirmado no incremento seguinte. Sem push.

Conferências leves efetivas: XML dos três POMs/agregador, YAML de workflow/profiles, bash -n dos comandos CI, delimitadores Java (checagem léxica, não compilação), roteiro1–96/links, cópias do schema byte a byte, Wrapper/scripts/checksum e permissão executável. Comparação contra16ea815 confirmou preservação integral dos fontes/testes/migrations existentes do colaborador; somente novo launcher de teste e propriedade Sonar no POM acrescentados. Compose e Dockerfile do colaborador preservados. Novo Dockerfile mantém digests/blocosAPT e usuário aprovados. Nenhuma dependência produtiva cruzada ou controller na identidade. git diff --check aprovado; actionlint indisponível (403na obtenção oficial). Novo conjunto ainda não compilado/testado/scaneado; somente CI poderá aprovar.

A revisão final removeu uma consulta de e-mail não utilizada do repository da conta, sem introduzir busca de login antecipada. Testes da identidade usam identidade_db/identidade_user com senhas efêmeras geradas, nunca credenciais reais; o harness também verifica rejeição de conexão cruzada.

### 2026-12-13 — Correção do ciclo de vida do registry no teste do listener

- Evidência reportada pelo mentor: commit `bdd58be`, run `49143256999`, tentativa 1. Os 349 testes do colaborador-service foram aprovados; compilação dos testes do identidade-service falhou em CadastroListenerTest.java, linha 11 naquele commit. SimpleMeterRegistry não implementa AutoCloseable na versão gerenciada, embora disponibilize close. Etapas posteriores não executadas; sem aprovação da identidade, harness ou gates desse estado.
- Corrigido somente o teste: registry criado antes do try e encerrado explicitamente no finally. Todas as asserções anteriores preservadas: processados, duplicados, falhas, mensagens sanitizadas, ausência de causa bruta e tags sem dados pessoais. O finally também executa quando uma asserção lança erro.
- Revisados estaticamente os try-with-resources dos testes novos da identidade, harness e launcher cadastral: demais tipos são recursos JDBC, stream de Files.walk, contexto Spring e escopo de tracing; nenhum outro registry usado como AutoCloseable identificado. Não equivale a compilação aprovada.
- Código produtivo, dependências, migrations, workflow e quality gates preservados. Revisão estática e git diff --check realizados; sem builds, testes ou scans locais. Roteiro confirma bdd58be no item96 e acrescenta item97. Commit local autorizado: fix: correct meter registry lifecycle in listener test; hash confirmado posteriormente, sem commit de autorreferência.
- M03.02 EM ANDAMENTO até aprovação integral do CI; M03.03 não iniciada. Sem push.

### 2026-12-13 — Correção do restubbing Mockito e revisão preventiva

- Evidência reportada pelo mentor: `ab45910`, run `49146960092`, tentativa 1. Compilação corrigida, 349 testes do colaborador-service aprovados; 10 unitários da identidade executados (9 aprovados, 1 erro). O novo when(service.processarKafka(...)).thenThrow(...) avaliava a chamada já configurada para lançar exceção, causando erro na preparação. Etapas posteriores não executadas; sem aprovação integrada do Bloco06.
- Os dois stubbings de exceção do listener agora usam doThrow(...).when(service).processarKafka(...). O stubbing inicial de retornos permanece when/thenReturn. Todas as asserções e close explícito do SimpleMeterRegistry no finally foram preservados, incluindo contadores, mensagens sanitizadas, ausência de causa e tags pessoais.
- Revisão preventiva abrangeu os demais mocks/stubbings, recursos JDBC/Kafka, contexto Spring, escopo de tracing, streams, timeouts e configurações dos testes de integração novos. Nenhum outro restubbing semelhante encontrado nesses testes. Identificada inconsistência concreta no harness: exceção ao encerrar o produtor impediria encerramento da identidade e limpeza dos arquivos. Finally encadeados agora garantem tentativa de cada etapa, sem alterar asserções, timeouts ou fluxos de negócio.
- Somente dois arquivos de teste e esta documentação/roteiro alterados; nenhum código produtivo, dependência, migration, requisito ou quality gate modificado. Compatibilidade e configuração revisadas estaticamente, sem afirmar execução de integração ainda pendente.
- Revisão estática e git diff --check executados; sem builds/testes/scans locais. Referência ab45910 confirmada no item97; item98 acrescentado com Revisar/Por quê/Onde. Commit local autorizado: fix: correct exception restubbing in Kafka listener test; hash confirmado posteriormente, sem commit de autorreferência.
- M03.02 EM ANDAMENTO até aprovação integral do CI; sem push ou início da M03.03.

## 8. Protocolo de retomada e atualização

Em cada nova sessão:

1. Ler AGENTS e este arquivo; conferir branch, HEAD, alterações locais e histórico. Se houver somente acesso remoto, distinguir o estado consultado do local não verificado.
2. Consultar roadmap, requisitos, arquitetura, segurança, contratos, testes, operação e ADRs pertinentes; conferir implementações e evidências existentes.
3. Identificar o bloco efetivamente autorizado, que pode abranger várias atividades relacionadas ou um marco completo. Distinguir o próximo bloco apenas planejado; não inferir autorização funcional de uma tarefa documental.
4. Apresentar objetivo/impactos e planejar atividades, dependências e limites coerentes de commits antes de executar. Resolver decisões ordinárias e avançar entre atividades já autorizadas sem confirmação intermediária.
5. Diante de impedimento real, registrar alcance, continuar o trabalho independente seguro e solicitar intervenção somente quando indispensável. Preservar testes, cobertura, segurança e gates; builds/testes pesados/scans no CI, revisão e verificações leves locais.
6. Atualizar progresso/docs e registrar cada implementação individualmente no roteiro cronológico, sem apostila. Com autorização expressa, realizar commits locais planejados sem nova confirmação; sem ela, fornecer limites/comandos ao usuário. Distinguir commits realizados de CI aprovado. Push/deploy/operações destrutivas dependem de autorização aplicável.

Se o usuário mudar de conversa, retomar pela fonte versionada. O estado local prevalece como evidência de alterações ainda não publicadas; a main é a referência remota, não uma garantia de sincronização local. Não substituir requisitos/arquitetura por este registro operacional.

### Modelo de registro para cada avanço

Preencher somente com fatos observados; remover campos inaplicáveis ou indicar motivo. Manter o resumo inicial atualizado e acrescentar registros cronológicos sem apagar histórico útil.

```markdown
### AAAA-MM-DD — Mxx.yy — Nome da tarefa
- Estado: PENDENTE | EM ANDAMENTO | BLOQUEADO | CONCLUÍDO
- RFs e contratos aplicáveis:
- Objetivo e critério de conclusão:
- Arquivos/componentes alterados:
- Decisões/ADRs e documentação atualizada:
- Validações executadas (comandos, ambiente e resultados):
- Validações não executadas e motivo:
- Pendências/bloqueios e impacto:
- Conceitos estudados / evidências de aprendizado:
- Commit/PR/execução CI (quando confirmados):
- Próxima tarefa específica e dependências:
```

Não manter credenciais, tokens, dados pessoais reais, valores de segredos ou logs sensíveis neste arquivo. Referenciar relatórios e commits sanitizados quando existirem. O registro deve facilitar auditoria, handoff e retomada; não substituir os contratos, os testes nem a Definition of Done de `06-TESTES.md`.

### 2026-12-13 — Correção de timeouts e revisão integral do Bloco06 (item 99)

- Origem da falha: evidência do mentor sobre `6bec67b`/run `49147972158`; 369 testes aprovados e um erro de integração. Configurados request.timeout.ms=5000 e default.api.timeout.ms=10000 tanto em KafkaConsumerIT.offset quanto no AdminClient do harness distribuído.
- Bloco autorizado: revisão de produção/testes, clientes Kafka, transações/offsets, recursos, harness e pipeline; compilação/unitários dos dois serviços, clean verify sequencial e harness real. Commits lógicos para correções independentes; sem push e sem M03.03.
- Recursos iniciais observados: RAM total 7294 MiB, disponível 2256 MiB; swap livre 2547 MiB; nenhum contêiner em execução. IntelliJ e navegador mantidos intactos. `/tmp` é tmpfs; temporários e logs desta revisão em `/var/tmp/portal-bloco06-review` (disco).
- JDK 21 em `/usr/lib/jvm/java-21-openjdk-amd64`; Maven limitado a heap 192 MiB, JVMs de teste a 384 MiB/2 CPUs, sem paralelismo de suítes. Monitor externo encerra somente o grupo de processos da própria execução se RAM disponível ficar abaixo de 650 MiB ou swap livre abaixo de 450 MiB em duas amostras. Não executar Docker Build, Trivy ou Sonar localmente.
- Validação própria até este registro: `colaborador-service/./mvnw -B test-compile` e `./mvnw -B test` aprovados. Demais etapas em andamento; nenhum resultado pendente foi declarado aprovado. Relatório final será registrado após execução.
- Referência oficial: [AdminClient Kafka 4.2](https://kafka.apache.org/42/configuration/admin-configs/). Preservados os fechamentos dos clientes e todas as asserções de offsets, privacidade e recuperação.

### 2026-12-13 — Controle de recursos do harness (item 100)

- Revisão identificou que `ProcessBuilder.environment().clear()` preservava o isolamento, mas também impedia a aplicação dos limites locais de JAVA_TOOL_OPTIONS às duas aplicações filhas. Agora cada filho recebe heap 256 MiB, metaspace 192 MiB, 2 CPUs e java.io.tmpdir do executor; sem herdar tokens/ambiente do CI e sem alterar Dockerfiles ou configuração produtiva.
- Correção de timeout versionada em `05c7709`. Etapa A executada e aprovada nos dois serviços (test-compile e test, JDK21). Clean verify do colaborador em andamento, sequencialmente; harness ainda não aprovado.
- Workflow validado com actionlint 1.7.12, binário oficial baixado em disco e checksum conferido. Não houve Docker Build, Trivy ou Sonar local.

### 2026-12-13 — Revisão técnica/funcional completa e liberação local do Bloco06 (item 101)

**Origem das evidências:** execuções próprias do Codex nesta sessão; não são aprovação do GitHub Actions. Preservada a evidência do mentor do run49147972158/6bec67b (349 cadastrais +10 unitários e10 integrações da identidade aprovados, 1 erro; total369 aprovados). Correções anteriores: `05c7709` timeouts dos dois AdminClients; `bf557b5` limites das JVMs filhas. A revisão adicional reforçou a asserção W3C: localizar o traceId em qualquer log poderia aceitar apenas o produtor; agora exige o log do CadastroListener com o traceId de origem e spanId. Nenhuma asserção anterior foi removida.

**Revisão realizada:**

- Clientes Kafka: Admin API10000>=request5000; configurações administrativas produtivas3000/3000 e consumidor15000/15000 coerentes; session/heartbeat10000/3000; producer do harness acks=all/idempotência, entrega10000>=request5000+linger padrão. Operações e fechamentos finitos. APIs efetivamente compiladas: Spring Kafka4.1.3, Kafka Clients4.2.2, Testcontainers2.0.5, Spring Framework7.0.11, Micrometer1.17.3.
- Produção: âncora por pessoa antes de Inbox/Conta, READ_COMMITTED, reserva ON CONFLICT, hash de campos conhecidos, rejeição de divergências; JPA/JDBC na mesma transação. Commit do proxy de provisionamento precede retorno do listener/AckMode.RECORD; falha interrompe container sem recuperação fictícia ou avanço de offset. Preservação de restrições e versões; não há ativação por situação ATIVO.
- Testes: assinaturas/construtores/imports, doThrow para restubbing, fechamento explícito do registry, executores e barreiras com timeout, reinício de listeners e recursos Testcontainers. KafkaConsumerIT passou recuperação após falha real, janela pós-commit/pre-offset, duplicidade, rejeição de chave e privacidade. Protocolo de proteção concorrente e rollback Conta/Inbox aprovado com PostgreSQL real.
- Harness: classpath com apenas launcher test-only, não todas as fixtures; duas JVMs e dois bancos/usuários separados, ambiente limpo, credenciais exclusivamente externas, encerramento em finally independentes e temporários removidos. Cadastro orquestrado real, Outbox publicado após ACK, mensagem Kafka original, consumidor produtivo, Conta/Inbox atômicos, repetição e offsets comprovados; sem dependência produtiva entre aplicações ou endpoint de bypass.
- Pipeline: builds sequenciais independentes e harness antes dos scans; caches Maven/Docker sem colisão, relatórios de ambos serviços, uma análise Sonar agregada após coberturas, OIDC condicionado a contexto confiável, gates preservados e uploads always. Dockerfiles/digests, Wrapper/checksum, profiles, credenciais externas, JPA/Flyway/UTC, endpoints técnicos e schemas conferidos; sem alteração produtiva nesta revisão.

**Comandos executados, na ordem (JDK21):**

```text
cd colaborador-service
./mvnw -B test-compile
./mvnw -B test
cd ../identidade-service
./mvnw -B test-compile
./mvnw -B test
cd ../colaborador-service
./mvnw -B clean verify
cd ../identidade-service
./mvnw -B clean verify
cd ../colaborador-service
./mvnw -B org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -DincludeScope=test -Dmdep.outputFile=target/integration-classpath.txt
cd ..
./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify
cd identidade-service
./mvnw -B clean verify
```

O último clean verify revalidou toda a identidade após reforçar a asserção de rastreamento. Não foi necessário repetir o colaborador ou o harness, cujos códigos/produção não mudaram depois das execuções aprovadas.

| Alvo | Unitários/slices | Integração | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|---:|
| colaborador-service | 215 | 134 (inclui15 KafkaOutboxIT) | 0 | 0 | 0 |
| identidade-service | 10 | 11 (inclui KafkaConsumerIT real) | 0 | 0 | 0 |
| harness externo | — | 1 | 0 | 0 | 0 |
| Total distinto | 225 | 146 | 0 | 0 | 0 |

**371 testes distintos aprovados.** Reexecuções não somadas ao total. Todos os processos Maven retornaram0; nenhum teste ignorado ou flag para pular testes. XMLs/Surefire/Failsafe, testcases individuais e failsafe-summary.xml conferidos. Particularidade do relatório aninhado cadastral: o atributo tests do XML de ColaboradorServiceApplicationIT informa115, mas contém116 testcases distintos; summary e log Failsafe confirmam134 integrações totais (116+15+3). Sem teste ausente/ignorado; não alterado plugin ou contagem para ocultar a diferença.

| JaCoCo combinado | Linhas cobertas/total | Cobertura linhas | Branches cobertas/total | Cobertura branches |
|---|---:|---:|---:|---:|
| colaborador-service | 900/940 | 95,74% | 332/420 | 79,05% |
| identidade-service | 114/119 | 95,80% | 47/68 | 69,12% |

HTML/XML presentes em colaborador-service/target/site/jacoco/ e identidade-service/target/site/jacoco/. Surefire/Failsafe em cada target; harness em integration-tests/target/failsafe-reports/. Harness contém somente código de teste, sem relatório de cobertura produtiva próprio. Relatórios locais ignorados pelo Git; não versionar logs, credenciais ou artefatos. Métricas JaCoCo não representam nova análise Sonar.

**Recursos e segurança:** execução sequencial, sem paralelismo Maven; monitor externo em disco registrou mínimo1033 MiB de RAM disponível (harness), sem atingir limiar crítico ou interromper suítes. Mínimos dos clean verify: colaborador1169 MiB, identidade1425 MiB na primeira execução e1560 MiB na final. JVMs filhas256 MiB heap/192 MiB metaspace/2CPUs; demais limites do item99 preservados. Sem OOM observado nesta sessão. Nenhuma aplicação do usuário foi encerrada ou volume de desenvolvimento removido; infraestrutura de testes efêmera encerrada pelos próprios testes/Testcontainers.

**Verificações leves finais:** actionlint1.7.12 (binário oficial com SHA256 conferido); bash -n em todos os comandos run do workflow; 4 POMs/XML válidos; 12 YAMLs de configuração/workflow/Compose válidos e sem chaves duplicadas; schemas Kafka idênticos; links relativos do roteiro existentes; git diff --check sem erros. Logs/saídas de testes avaliados sem publicar dados pessoais ou credenciais. A falha inicial do helper externo de sumarização era apenas uma contagem esperada de8 comandos versus9 efetivamente executados (incluindo revalidação); helper corrigido e conferência concluída, sem falha de teste/produto.

**Parecer local: PRONTO PARA PUSH pelo usuário.** M03.02 permanece EM ANDAMENTO até aprovação integral do GitHub Actions. Docker Build, Trivy e Sonar não executados localmente por limite autorizado; seus gates continuam obrigatórios no runner. Sem push/deploy/provisionamento, sem M03.03. Limites funcionais preservados: autenticação/autorização produtivas, proteção dos logs do servidor PostgreSQL, convites/ativação e tratamento completo retry/DLT/quarentena pendentes. O teste distribuído comprova o fluxo de cadastro v1, não processamento de eventos futuros ou exactly-once.

### 2026-12-13 — Item 102: Encerramento da M03.02

Mentor confirmou16032bc/run49150730669, tentativa1 SUCCESS. M03.02 concluída. Bloco07 autorizado em incrementos lógicos102–110, com testes locais sequenciais por código e suíte final; sem Docker Build/Trivy/Sonar locais, push ou M03.04. Git inicial limpo emmain, HEAD16032bc. Memória inicial disponível2384MiB, swap4005MiB; nenhum contêiner ativo; temporários/logs em /var/tmp/portal-bloco07 no disco. Preservados os limites/monitor do bloco anterior.

### 2026-12-13 — Item 103: Política permanente de validação local

Política atualizada; autonomia de commits preservada. Testes aplicáveis obrigatórios a cada implementação e estado final. Docker Build/Trivy/Sonar permanecem exclusivos do runner. Revisão documental e git diff --check aprovados.

### 2026-12-13 — Item 104: Classificação segura de falhas e política de retry bloqueante

Compilação e12 testes unitários da identidade aprovados com ./mvnw -B test, JDK21/monitor em disco, mínimo2197MiB. Listener preserva tipo/código seguro sem causa. Política nativa pronta para composição; container ainda usa parada intermediária até persistência/DLT/isolamento estarem implementados nos próximos itens autorizados. APIs verificadas por javap das dependências4.1.3 e documentação oficial4.1; nenhuma dependência adicionada.

### 2026-12-13 — Item 105: Quarentena durável e identidade de transporte

Validação própria: clean verify aprovado com12 unitários/14 integrações; após guarda de provisionamento, verify -Dit.test=QuarentenaIT aprovou12 unitários/3 integrações focadas. Falhas de compilação encontradas/corrigidas antes do commit: inferência AssertJ/TransactionTemplate e referência de classe digitada incorretamente no novo teste. Review adicional tornou retenção de JSON estruturalmente inválido fail-closed. Mínimo1470MiB disponível, sem interrupção por memória. Material e identidade protegidos por trigger; PUBLIC sem privilégios; nenhum descarte automático. ADR-022 registrado antes da adoção de DLT/isolamento; demais etapas em andamento.

### 2026-12-13 — Item 106: Publicação DLT confirmada e sanitizada

Verificações próprias aprovadas:14 unitários e2 integrações KafkaConsumerIT com PG/Kafka reais. Tópico existente3partições/ret30dias conferido no script; nenhuma criação duplicada pela aplicação. Configurado produtor String,acks=all,idempotência,timeouts finitos; max.poll.interval180s cobre4transações10s+backoff7s+envio/registroDLT com margem. FailedRecordTracker OFF evita log nativo de ConsumerRecord em falha de recoverer; diagnóstico seguro próprio. Próximo passo ajustado por dependência: recuperação operacional antes da troca do handler, para adaptar os cenários existentes diretamente ao mecanismo real sem teste provisório.

### 2026-12-13 — Item 107: Recuperação operacional restrita e auditoria durável

Validação própria aprovada: verify focado QuarentenaIT,15 unitários/7 integrações incluindo processo real profile recuperacao sem web/listener; teste unitário adicional de replay de recuperação de partição aprovado na revalidação16unitários. Falhas detectadas/corrigidas: locale removida por environment.clear quebrava caminho acentuado; LANG=C.UTF-8/TZUTC explícitos; senha padrão efêmera "test" causava falso confronto com texto do log — fixture agora usa usuário/banco exclusivos e senha aleatória, preservada a asserção de não vazamento. Recuperação repetida de partição consulta resultado durável antes de exigir suspensão ainda ativa. Mínimo1737MiB no teste comJVM filha. Autorização externa não simulada como segurança produtiva; CLI não é endpoint e não usa identidade declarada como prova. Eventos irresolúveis v1 permanecem em quarentena; sem limpeza automática.

### 2026-12-13 — Item 108: Eventos pendentes, isolamento e retry integrado ao consumidor

Validação própria:11 cenários KafkaResilienciaIT reais aprovados (inclusive troca transitória→permanente, 3 retries, PG/broker indisponíveis, falhas pós-ACK/persistência, chaves e redistribuição); após leitor JSON estrito, verify focado aprovou21 unitários e13 integrações (10QuarentenaIT,2KafkaConsumerIT,1KafkaMaterialInseguroIT). Suíte completa do estado final será executada após observabilidade.

Defeitos concretos corrigidos durante validação: pausa direta do consumer antes de pausePartition impedia estado interno correto do container; stubbing através de proxy transacional com PG pausado abria transação e contaminava Mockito (agora configura alvo via AopTestUtils); fault injection inicialmente atingia assignment fora da transação (agora apenas transação ativa); rollback real JPA substituía falha original por SQLException sem SQLSTATE — getOriginalException nem sempre está disponível, então Flow captura classificação segura dentro de TransactionTemplate antes do rollback; callback encerra e nunca reutiliza transação abortada. Teste de payload extra precisava também invalidar schema, pois leitura evolutiva tolera extras: fixture corrigida sem enfraquecer contrato. JSON duplicado agora rejeitado para não ocultar segredos no texto retido.

Testes de resiliência usam grupo efêmero por cenário, posição inicial no fim antes de produzir dados; reinícios/rebalances do cenário não resetam offsets. Métodos independentes, sem dependência de ordem. Monitor sequencial em disco, nenhum OOM/limiar crítico. V1–V4 preservadas após seus commits; V5 aditiva inclui backfill das suspensões anteriores. DLT mantém identidade/body originais na duplicação pós-ACK. Recuperação e consumo concorrentes reais usam mesma âncora; evolução2→4→5 preservaConta/Inbox/fences e histórico. Sem novo endpoint/dependência/infraestrutura.

### 2026-12-13 — Item 109: Observabilidade, alertas sanitizados e revisão da recuperação

Implementação e verificação local da identidade concluídas:25 unitários e35 integrações, zero falhas/erros/ignorados, JDK21 e monitor em disco. Métricas reais de retry e gauges PostgreSQL verificadas nos testes Kafka, sem IDs em labels; alertas sem SQL/payload e limitados por código. Falhas de infraestrutura na medição retornam NaN e alerta sanitizado. Recuperações rejeitadas persistem resultado REJEITADA_<CODIGO>, sem mensagens de exceção; nomes/UUIDs/partições inválidos do CLI não são refletidos em erros.

Revisão final encontrou e corrigiu liberação de partição com schema válido mas material durável inseguro: agora compara hash/identidade do transporte e rejeita ausência do material antes de remover suspensão. Teste real usa campo adicional tolerado pelo leitor e falha PostgreSQL, remove a causa e comprova que a retomada ainda é rejeitada com MATERIAL_INSEGURO; nenhum valor extra foi retido. Detecção estrita de propriedades JSON duplicadas e tokens após o objeto impede conteúdo oculto no texto original. Teste de broker indisponível agora aguarda o contador de falha real de publicação antes de restaurar o broker, pois stop pode retornar pelo timeout de shutdown antes do envio terminar.

Teste operacional real encerra somente a própria JVM durante transação bloqueada por trigger de teste: Conta, Inbox e reserva da operação sofrem rollback; mesmo UUID de operação/eventId pode ser reaplicado sem duplicar efeitos. Nenhum processo do usuário foi encerrado. Harness e consolidação final registrados no próximo item; aprovação de CI permanece pendente.

### 2026-12-13 — Item 110: Validação integrada e documentação final da M03.03

410 testes distintos aprovados localmente:349 cadastrais,60 identidade,1 distribuído, zero falhas/erros/ignorados. Compilação e execuções sequenciais com JDK21/limites de JVM e temporários em disco; nenhuma validação pesada simultânea. Interrupção ocorreu somente por limite temporário do Codex, não OOM. M03.03 permanece EM ANDAMENTO até CI; sem push/M03.04.

### 2026-12-13 — Consolidação do Bloco07 e retomada após limite de utilização

Interrupção exclusivamente por limite temporário do Codex, não OOM. Retomada confirmou
main em720f771, sete commits locais, alterações válidas de observabilidade/recuperação,
relatórios preservados e nenhum processo Java/contêiner remanescente. RAM disponível
3741MiB/swap2924MiB; mantidos diretório em disco e limites. Clean verify da identidade
já tinha25 unitários/35 integrações aprovados; evidência aproveitada. Revisão posterior
identificou material inseguro ainda capaz de liberar partição com schema válido;
corrigido e revalidado, com histórico/código de rejeição e asserção de transporte.
Teste de broker agora observa falha efetiva antes da restauração, sem depender apenas
do retorno de stop. Colaborador não mudou: evidências349 preservadas, sem repetição
sem causa. Não houve descarte de trabalho, alteração em infraestrutura ou push.

**Comandos próprios finais, JDK21, sequenciais:**

```text
# colaborador-service
./mvnw -B test-compile
./mvnw -B test
./mvnw -B clean verify
# identidade-service (reexecutados após correções pertinentes)
./mvnw -B test-compile
./mvnw -B test
./mvnw -B clean verify
# colaborador-service
./mvnw -B org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -DincludeScope=test -Dmdep.outputFile=target/integration-classpath.txt
# raiz
./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify
```

| Alvo | Unitários/slices | Integração | Falhas | Erros | Ignorados |
|---|---:|---:|---:|---:|---:|
| colaborador-service | 215 | 134 | 0 | 0 | 0 |
| identidade-service | 25 | 35 | 0 | 0 | 0 |
| harness distribuído | — | 1 | 0 | 0 | 0 |
| Total distinto | 240 | 170 | 0 | 0 | 0 |

410 testes distintos; reexecuções não somadas. Incluídos todos os371 anteriores,
com adaptação da parada intermediária, sem remover garantias. Harness comprova duas
aplicações/JVMs/bancos/usuários separados, cadastro orquestrado, Outbox/ACK, Kafka,
Conta/Inbox, deduplicação/offsets e encerramento. Cenários novos incluem falhas reais
PostgreSQL/broker/constraints, janelas pós-ACK e crash controlado do processo de
recuperação. Sem flags para ignorar testes. Testcases individuais e failsafe-summary
conferidos; diferença histórica do atributo tests do XML aninhado cadastral não
representa teste faltante (134 casos e resumo concordam).

| JaCoCo combinado local | Linhas | Branches |
|---|---:|---:|
| colaborador-service | 900/940 (95.74%) | 332/420 (79.05%) |
| identidade-service | 446/466 (95.71%) | 259/362 (71.55%) |

HTML/XML presentes em cada serviço/target/site/jacoco/; Surefire/Failsafe nos respectivos
targets e integration-tests/target/failsafe-reports/. Harness só contém testes, sem
relatório produtivo próprio. Métricas JaCoCo não equivalem ao Sonar remoto. Relatórios,
logs e checkpoints em disco são evidência local, não arquivos versionados/artifacts
publicados pelo agente. Nenhuma dependência nova, supressão/exclusão artificial,
redução de severidade/cobertura/gate ou migration anterior alterada.

**Revisão/verificações:** APIs efetivas Spring Kafka4.1.3/Kafka Clients4.2.2 e Jackson3
conferidas nas dependências/documentação; classificação por tipos/SQLSTATE, rollback,
ACK/offset, hashes/identidade, locks, idempotência, recursos e perfis revisados.
Métricas sem labels pessoais, logs/DLT/erros sem valores sensíveis fictícios nos
cenários testados. Source checkpoint confirma192 arquivos de implementação/build/
workflow sem mudanças após a validação final. actionlint1.7.12, bash -n nos comandos
run do workflow/scripts, sh -n wrappers, 4XML/13YAML/7JSON, schemas equivalentes,
links do roteiro e git diff --check aprovados. Nenhum teste foi substituído por lint.

**Recursos:** RAM disponível mínima nos comandos finais 1973MiB; no conjunto de todo o bloco 1136MiB, swap livre mínima 2755MiB. Sem OOM ou interrupção por limiar. Monitor amostrou em disco, limites Maven192MiB/testes384MiB/metaspace256MiB/2CPUs;
JVMs filhas256MiB/metaspace192MiB/2CPUs, Kafka de teste512MiB. Limiar650MiB RAM ou
450MiB swap em duas amostras encerra somente execução própria; nunca atingido.
Temporários em /var/tmp/portal-bloco07, não /tmp tmpfs. Nenhum processo do usuário,
contêiner/volume/dado de desenvolvimento removido; somente recursos próprios de teste.

**Critérios e limites:** código do Bloco07 implementado e validação local aprovada;
PRONTO PARA PUSH pelo usuário após revisão. M03.03 EM ANDAMENTO até CI integrado;
M03.04 não iniciada. Docker Build/Trivy/Sonar não executados localmente e continuam
obrigatórios no runner. Sem exactly-once; duplicação DLT preserva ocorrência/eventId.
Conflitos irresolúveis v1/material inseguro mantêm quarentena/suspensão; não editar
payload ou resetar offsets. Retomada de partição exige reinício controlado da aplicação
normal após liberação persistida (rebalance isolado não garante limpar flags locais).
Se infraestrutura impedir isolamento durável, fail-closed exige recuperação operacional.
Autorização IAM/OS do profile é obrigação externa, não identidade declarada nem segurança
pública implementada. Inbox mínimo90dias/fences/pendências sem limpeza automática;
retenção terminal/LGPD, criptografia/backup, ACLs reais e logs PostgreSQL/infraestrutura
seguem pendentes antes da publicação. Fonte remota aprovada permanece16032bc, não os
novos commits locais. Push/deploy/provisionamento não realizados.

### 2026-12-13 — Item 111: AutoCloseable, try-with-resources e simplificação do fluxo de controle

Mentor confirmou ea5042e/run49181561630 tentativa1:410 testes sem falhas/erros/ignorados, Docker dos dois serviços e Trivy aprovados, Quality Gate FAILED. API pública confirmou revisão ea5042ead0b02db620b3e8191794d32884564e27 e três achados abertos: java:S2095 BLOCKER (Consumer), java:S1751 MAJOR (break), java:S2699 BLOCKER (asserção explícita ausente em teste). Correções implementadas sem supressões ou alteração de gates/dependências. Resolução remota somente poderá ser confirmada na próxima análise.

Validação própria desta correção, JDK21 e execução sequencial:

- Nos dois serviços: `./mvnw -B test-compile`, `./mvnw -B test`, `./mvnw -B clean verify`.
- No colaborador: `./mvnw -B org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -DincludeScope=test -Dmdep.outputFile=target/integration-classpath.txt`.
- Na raiz: `./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify`.
- Colaborador:215 unitários/MVC +134 integrações =349; identidade:28 unitários +35 integrações =63; harness:1 integração. **413 testes distintos aprovados**, zero falhas/erros/ignorados. Preservados os410 anteriores e acrescentados3 testes de recuperação. Harness real com aplicações/bancos independentes aprovado.
- Relatórios Surefire/Failsafe e JaCoCo conferidos nos targets dos serviços e harness. Memória disponível mínima nesta execução:1395MiB; nenhum abort por memória. Temporários/logs em `/var/tmp/portal-bloco07`, limites Maven192MiB/JVM384MiB e2 processadores; sem suítes pesadas simultâneas. Nenhum recurso de desenvolvimento removido.
- Primeira compilação do novo teste detectou uso de OptionalLong onde Store retorna Optional<Long>; fixture corrigida para Optional.of(7L), compilação e toda suíte final aprovadas. Sem alteração de API produtiva.

| Cobertura JaCoCo local | Linhas | Branches |
|---|---:|---:|
| colaborador-service | 900/940 (95.74%) | 332/420 (79.05%) |
| identidade-service | 448/468 (95.73%) | 262/362 (72.38%) |

Revisão preventiva: Consumer operacional agora usa try-with-resources; poll mantém15s, offset/chave/schema/pessoaId/material e auditoria preservados, sem commit de offsets. close() nativo admite até30s de limpeza, em vez de5s anteriores, fora de transação de negócio; encerramento pode prolongar rejeição/finalização operacional, nunca autoriza liberar partição por falha de close. Nos três consumidores de teste correlatos, CloseOptions.timeout(5s) substitui a API depreciada mantendo o limite anterior. AdminClient.close(Duration) não é a API Consumer depreciada e permanece inalterada. Clientes geridos pelo Spring continuam sob seu ciclo de vida; registries de teste conservam finally explícito conforme API. Não identificados outros defeitos concretos de recursos/laços nesta revisão.

Actionlint, bash -n dos scripts/workflow, sh -n dos wrappers, XML/YAML/JSON, equivalência dos schemas, links do roteiro e git diff --check aprovados. Nenhum Docker Build, Trivy ou Sonar executado localmente. Correção PRONTA PARA PUSH após commit/revisão final e Git limpo; M03.03 EM ANDAMENTO até CI, M03.04 não iniciada. Aprovação dos testes locais não comprova resolução remota dos achados.

### Encerramento M03.03 e início do Bloco08

Mentor confirmou d7dcda0d9079d63aabbed1abc1a05ecb18ca64ab/run49183866657 tentativa1 SUCCESS:413 testes (349 cadastrais,63 identidade,1 distribuído), zero falhas/erros/ignorados, Docker Build, Trivy e Sonar Quality Gate aprovados. Aprovação integrada, sem atribuir execução individual aos commits. M03.03 CONCLUÍDA; M03.04 EM ANDAMENTO. Provisionamento pendente não equivale a ativação/autenticação/autorização. Bloco08 autorizado nos incrementos112–122, com validações locais sequenciais, sem push/M03.05/M04.

### 2026-12-13 — Item 112: Encerramento da M03.03

Mentor confirmou d7dcda0/run49183866657 tentativa1 SUCCESS,413 testes e gates aprovados. Git inicial limpo emmain; memória disponível2874MiB/swap2609MiB, nenhum contêiner ativo. Planejados incrementos112–122 e validação final local completa com temporários em disco e monitoramento. Não executar Docker Build/Trivy/Sonar locais, push ou M03.05.

### 2026-12-13 — Item 113: Dependências e configuração segura de convites

Coordenadas confirmadas nas referências oficiais Spring Password Storage e Boot Email; árvore Maven confirmou Crypto7.1.3/Starter Mail4.1.3/Angus2.0.5. Compilação e32 unitários aprovados, configuração sem segredo versionado; integração completa após composição do fluxo. Configuração exige chaveBase64 de32bytes/versão, remetente, origem e hostSMTP. Fora de dev/test explícitos exige HTTPS e SMTP autenticado/TLS; HTTP local sóloopback. Defaults operacionais: custo12, lote20, lease60s, polling1s, backoff5s, timeoutsSMTP3s. Não confundir configuração de envio com autenticação pública.

### 2026-12-13 — Item 114: Política de senhas e BCrypt

35 unitários aprovados após corrigir fixture para uma entrada real da lista pública (a primeira não pertencia ao conjunto). Duas codificações com custo12 medidas localmente; tempo exato nos logs do incremento, sem tratar comoSLA. Fonte SecLists/MIT commit5a98e2e46bb1d30269853325e3c10e3b9f37b785,100mil entradas, somente hashes SHA-256 empacotados. Checksum/origem/licença preservados no recurso README. Nenhuma senha real ou consulta remota de senhas. Memória monitorada e temporários em disco.

### 2026-12-13 — Item 115: Persistência e ciclo de vida dos tokens

37 unitários +11 integrações PostgreSQL aprovados em verify direcionado à fundação. V6 aplicada, teste confirma unicidade de tokenativo, revogação liberando nova emissão e rejeição de contaATIVA sem credencial. Corrigida colisão entre nome da configuração Spring e método@Bean (nome explícito); fixture passou a usar Mailpit efêmero por contexto com encerramentoSpring, preservando health sem ignorar SMTP. Atualizada asserção de migrations paraV6; não removida validação. Primeiras tentativas reprovadas por esses defeitos; última execução aprovada. Custo12:duas codificações820ms na medição do incremento114, semSLA.

### 2026-12-13 — Item 116: Criptografia autenticada do material temporário

40 unitários aprovados, incluindo round-trip, nonces diferentes, adulteração, AAD incompatível, chave inválida e rotação explícita. Nenhuma chave versionada; testes geram chaves descartáveis por JVM. Chaves anteriores só para decifrar filas ainda pendentes; chave atual para novas emissões. Falhas não refletem material nem causas criptográficas brutas.

### 2026-12-13 — Item 117: Outbox de notificações e integração atômica com provisionamento

40 unitários +13 integrações da fundação aprovados; teste usa falha real de constraint na fila para demonstrar rollback integral e repetição posterior válida. Reentrega gera um token/notificação, validade24h, cifra59bytes para token43chars e nonce12bytes. Inativo/restrito sem convite. Recuperação chama emissão após estadoRESOLVIDA; RECUPERANDO continua restrição. SMTP ainda será composto no próximo incremento; nenhuma comunicação externa dentro da transação.

### 2026-12-13 — Item 118: SMTP, Mailpit, polling e retentativas

40 unitários e6 integrações SMTP/PostgreSQL aprovados. Mailpit efêmero1.34.1, API consultada sem imprimir mensagens/tokens; destinatários sintéticos. Testes: envio/remoção de cifra; pausa realSMTP+retry; falha real de confirmaçãoDB apósSMTP+mesmo token; recuperação/fencing de lease; expiração; adulteração criptográfica sem envio. Mensagem em português com fragmento/ativacao#token e validade24h. Limite20 itens/janela30s; sem transação aberta na rede. Falhas tipadas permanentes não repetem; rede recuperável/transientes por tipo; desconhecidas conservadoras com código distinto e limite de tentativas. Scheduler registra somente código fixo; retenção de metadados e controles externos detalhados no fechamento.

### 2026-12-13 — Item 119: Ativação transacional de contas

40 unitários +9 integrações de convite aprovados. Ativação usa token extraído de SMTP/Mailpit real, verifica BCrypt e credencial única, consumo/auditoria e rejeição de reutilização. Falha real de persistência da credencial provoca rollback e nova tentativa válida. Expirado/revogado/conta inativa rejeitados genericamente. Nenhuma sessão, JWT, papel, fence ou situação cadastral alterada pela ativação; nenhum endpoint criado.

### 2026-12-13 — Item 120: Reenvio, revogação e concorrência de ativação

40 unitários +15 integrações de convite aprovados. Concorrência real: um consumo bem-sucedido e uma rejeição, duas reemissões deixando um tokenativo, ativação versus reemissão com estado final coerente; restrição segurada por transação independente impede ativação, quarentena aberta também. Quatro falhasSMTP reais encerram fila e removem cifra, sem multiplicar tokens. Memória disponível mínima1122MiB, sem abort/OOM. Sem Thread.sleep ou endpoints; futura resposta202/rate limiting/autorização continuamM04.

### 2026-12-13 — Item 121: Auditoria, observabilidade e revisão de segurança transacional

Compilação,44 unitários e59 integrações completos da identidade aprovados;349 cadastrais e harness ampliado também passaram na primeira validação completa, porém revisão final ainda exige regressão específica de persistência de convite/offset no próximo incremento. V8 fortalece constraints de cifra59bytes/nonce12bytes e pares de lease, com índice parcial da conta para cancelamento. Recuperação100+1 eventos comprova PARCIAL sem token e CONCLUIDA com uma emissão idempotente. Casos reais: auditoria falhando desfaz credencial/token/conta; concorrência contra restrição/quarentena observada empg_stat_activity; consumo antes de envio cancela cifra e lease; destinatário alterado cancela envio. Ajustada asserção de métricas para aceitar label nativo estável error=none, sem permitir IDs/dados pessoais. Configuração produtiva exige credenciaisSMTP/TLS e proíbe mail.debug. ContextCustomizer estável reaproveita contexto, Mailpit fechado peloSpring. Validação final do bloco ainda pendente de revisão/regressão, sem push.

### 2026-12-13 — Item 122: Revisão de falhas, offsets e auditoria segura de rejeições

Revisão detectou que DataIntegrityViolation interna ao convite poderia seguir caminhoDLT de evento inválido. Agora somente essa falha de infraestrutura é sanitizada/tipada para isolamento sem offset; erros transitórios preservam classificação anterior. Regressão com Kafka real comprova rollback de Conta/Inbox/token/fila, offset bloqueado e retomada após correção sem reset. Destinatário inválido conhecido viaSendFailedException é permanente; desconhecidas têm código distinto/retry limitado. V9 audita rejeição sem senha/hash/token/conta presumida, após rollback; falha dessa auditoria não concede efeito e emite código seguro. Auditoria de sucesso continua obrigatória/atômica. Material binário passou de record para classe com cópias defensivas e toString protegido; portas inválidas rejeitadas. Compilação,46 unitários e61 integrações da identidade aprovados no estado final; harness também aprovado. Sem alterar critérios/gates/dependências por conveniência.

### 2026-12-13 — Item 123: Validação integrada de convites e ativação entre microsserviços

457 testes distintos aprovados localmente:349 cadastrais,107 identidade e1 distribuído; zero falhas/erros/ignorados. Preservados os413 anteriores. Harness reinicia aplicação antes de restabelecerSMTP, usa mesmo convite/chave, verifica envio, ativação real, deduplicação e offsets. Launcher copiado isoladamente, ausente do JAR/imagem e sem HTTP; segredo só em ambiente efêmero de teste, não argumentos/logs. Nenhum Docker Build/Trivy/Sonar local; CI pendente. M03.04 EM ANDAMENTO; M03.05 não iniciada; sem push.

### Consolidação do Bloco08 e retomada

Interrupção reportada pelo usuário ao abrir outro projeto no IntelliJ. Retomada confirmou diretório portal-colaborador/main, HEADdd4d931, Git limpo, commits676cf95/dd4d931 preservados, sem Java/contêineres de teste remanescentes;32 unitários já aprovados não foram repetidos sem alteração. Memória disponível2833MiB/swap2669MiB. Mantidos temporários em disco e executor de memória; validações repetidas somente por código novo/falhas/revisão.

Comandos próprios finais, JDK21:

```text
# Ambos os serviços, sequencialmente
./mvnw -B test-compile
./mvnw -B test
./mvnw -B clean verify
# colaborador-service
./mvnw -B org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -DincludeScope=test -Dmdep.outputFile=target/integration-classpath.txt
# raiz
./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify
```

Evidência cadastral preservada após a primeira suíte final aprovada, pois seu código não mudou. Identidade/harness revalidados após as correções de classificação, auditoria e revisão. Execuções finais correspondem ao manifesto SHA-256 de224 arquivos de fonte/build, conferido sem mudanças posteriores.

| Alvo | Unitários/slices | Integração | Falhas/erros/ignorados |
|---|---:|---:|---|
| colaborador-service |215|134|0/0/0|
| identidade-service |46|61|0/0/0|
| harness |—|1|0/0/0|
| Total distinto |261|196|0/0/0|

| JaCoCo local | Linhas | Branches |
|---|---:|---:|
| colaborador-service | 900/940 (95.74%) | 332/420 (79.05%) |
| identidade-service | 721/760 (94.87%) | 464/636 (72.96%) |

HTML/XML: cada serviço/target/site/jacoco/; Surefire/Failsafe nos respectivos targets; harness em integration-tests/target/failsafe-reports. Totais contados por testcases e resumoFailsafe, não somando reexecuções. Diferença histórica do atributo tests de suíte cadastral aninhada não altera134 casos e resumo concordantes.

BCrypt12: duas codificações medidas em875ms na última execução unitária, sem tratar notebook isolado comoSLA. Mínimo de RAM disponível amostrado no bloco:1122MiB; nas validações finais selecionadas:1263MiB. MavenXmx192MiB/Metaspace192MiB; JVMtestesXmx384MiB/Metaspace256MiB/2CPUs; filhos limitados a256MiB. TMPDIR/java.io.tmpdir em /var/tmp/portal-bloco08/tmp (disco), execuções sequenciais, monitor a cada3s e parada segura se RAM<650MiB ou swaplivre<450MiB por duas amostras. Nenhum abort/OOM. Recursos temporários próprios encerrados, sem tocar desenvolvimento.

Falhas corrigidas durante o bloco: fixture de senha inexistente na lista pública; colisão de nome@Bean; atualização da asserção de migrations para novas versões; asserção de labels ajustada ao label nativo error=none, preservando proibição de dados pessoais. Revisão identificou classificação inadequada de falha interna ao convite/offset e destinatárioSMTP inválido, corrigidas/testadas. Melhoria de segurança: auditoria durável de rejeições, material binário sem semântica problemática de record com arrays e portas inválidas rejeitadas.

Credenciais e notificações testadas exclusivamente com dados sintéticos, chaves descartáveis e Mailpit efêmero. Nenhuma senha, token, chave ou mensagem completa impressa nos testes; launcher de ativação comprovadamente ausente do JAR produtivo. Dependências novas runtime: Crypto7.1.3 e Mail4.1.3/Angus2.0.5 viaBOM; JacksonDatabind3.1.8 somente no harness de teste, gerenciado peloBOM. Nenhum SpringSecurityWeb.

Actionlint, XML/YAML/JSON, bash-n scripts/workflow, sh-n wrappers, schemas idênticos, links e gitdiff-check aprovados. Docker Build, Trivy e Sonar permanecem pendentes do GitHub Actions para estes commits. Sem push/deploy/provisionamento/M03.05. M03.04 EM ANDAMENTO até aprovação integrada.

### Encerramento M03.04 — evidência do mentor

a350472f66093ab578cb92c8fc86b47dc934d1b0/run49195227527 tentativa3 SUCCESS:457 testes (349 cadastrais,107 identidade,1 distribuído), zero falhas/erros/ignorados; Docker dos dois serviços, Trivy, Sonar Quality Gate e cacheMaven aprovados. Tentativas1/2 falharam exclusivamente por HTTP429 na resolução Maven Central; terceira passou sem mudança de código. M03.04 CONCLUÍDA; M03.05 EM ANDAMENTO, Bloco09 autorizado. M03/M04 não encerrados/iniciados por inferência.

### 2026-12-14 — Item 124: Encerramento da M03.04

Mentor confirmou a350472/run49195227527 tentativa3 SUCCESS; primeiras tentativas somenteHTTP429. Git inicial limpo emmain/HEADa350472, sem contêineres ativos; memória disponível2497MiB/swap2108MiB. Planejados incrementos124–134, conforme dependências, com commits lógicos e validação local sequencial; temporários em disco e limitesJDK21/Maven/JVM. Sem push/M04/DockerBuild/Trivy/Sonar locais.

### 2026-12-14 — Item 125: Controle persistente e migration do bootstrap

215 unitários cadastrais e1 integração nova aprovados no verify direcionado. V6 cria linha1/NAO_INICIALIZADO, rejeita segundaorganização e exige transação para bloquear. Corrigida inferência ambígua AssertJ/TransactionTemplate no teste usando variávelString explícita. Fingerprint persistida será HMAC, não hash simples deCPF; estados parcialmente preenchidos e reset porUPDATE/DELETE impedidos. Sem FKdoeventoOutbox. Decisão antecipada noADR024.

### 2026-12-14 — Item 126: Configuração protegida e profile exclusivo do bootstrap

219 unitários aprovados. Assinaturas verificadas no SpringBoot4.1.3 efetivo: EnvironmentPostProcessor emorg.springframework.boot e WebServerApplicationContext emweb.server.context (import corrigido após compilador detectar namespaceantigo). JSONmáximo16KiB, chave128bytesBase64/256bits, sem symlink/escrita/permissão pública; erros fixos sem causa. Somente argumentosSpring de profile/web são aceitos; dados/operação vêm do arquivo, responsabilidade é metadado não autenticação. Modo operacional completo ainda depende dos próximos incrementos.

### 2026-12-14 — Item 127: Orquestração transacional do primeiro gerente

219 unitários e6 integraçõesBootstrap aprovados. Criação, replay sem sobrescrever atualização posterior, divergência, operação diferente e gerente legado rejeitados; setor inexistente/inativo rejeitado e ativo aceito. Falhas reaisOutbox/auditoria desfazemPessoa/evento/controle. RegistroI imutável porUPDATE/DELETE. Extração bytes canônicos preserva hashHTTP anterior; unitários existentes preservados, somente injeção do novo lock foi acrescentada aos mocks. Sem consulta de aptidão remota nem credenciais no cadastro.

### 2026-12-14 — Item 128: Idempotência operacional, concorrência e auditoria do bootstrap

Execução própria bootstrap-concurrency:219 testes unitários e9 testes PostgreSQL aprovados, sem falhas/erros/ignorados. Memória disponível mínima1634MiB,45s. Controle preservado após limpeza real do Outbox publicado; replay mantém os identificadores originais. Duas operações concorrentes produziram somente um gerente/evento, com espera real de lock observada em pg_stat_activity.

### 2026-12-14 — Item 129: ApplicationRunner, códigos de saída e ciclo de vida não web

runner-verify aprovado:219 unitários e1 teste de processos reais (seis invocações),69s, RAM mínima1396MiB. Sucesso/replay saída0, divergência/arquivo ausente saída2; combinação de profiles e modo servlet rejeitados sem Tomcat. Kafka indisponível não impediu conclusão e evento permaneceu PENDENTE. Primeira compilação intermediária detectou accessor incorreto do record, corrigido antes desta validação.

### 2026-12-14 — Item 130: Execução operacional local e complemento Compose

docker compose --env-file /dev/null -f compose.yml -f compose.bootstrap.yml config --no-interpolate aprovado sem ler .env real. Não executado Compose ponta a ponta nem Docker Build. Imagem aprovada e V6 previamente aplicada são pré-condições; IAM/RBAC/Kubernetes produtivos pendentes. .bootstrap-private ignorado pelo Git.

### 2026-12-14 — Item 131: Controle persistente e guarda transacional de continuidade administrativa

continuity-verify aprovado:46 testes unitários e5 integrações PostgreSQL. RAM mínima1413MiB. Duas restrições realmente bloqueadas no PostgreSQL: exatamente uma aplicada e outra ULTIMO_GERENTE_APTO; um apto preservado. Falha real de auditoria reverte restrição. Contenção técnica e restrições pré-provisionamento preservadas. Migration, guarda e ordem de locks compõem um único incremento coerente.

### 2026-12-14 — Item 132: Ordem de locks, ativação e contenções técnicas

Validado junto ao item131 no estado integrado local; alterações de locks inseparáveis da guarda. Nenhuma API pública, sessão ou saga implementada; futura autorização deve utilizar a entrada administrativa controlada. Contenção técnica pode excepcionalmente deixar zero aptos, sem autorizar novo bootstrap.

### 2026-12-14 — Item 133: Concorrência de continuidade, restrições e observabilidade segura

continuity-extra:46 unitários e7 testes PostgreSQL aprovados;48s, RAM mínima1524MiB. continuity-unit:49 unitários aprovados, incluindo ordem de interação, proteção do último apto e gaugeNaN. Execuções próprias, sem aprovação remota dos novos commits. Validação completa final e evolução das migrations ainda em execução. Documentação normativa/estado atual atualizados; M03.05 EM ANDAMENTO e M04 não iniciada.

### 2026-12-14 — Item 134: Bootstrap distribuído, evolução de schema e validação integrada

Validação própria final:488 testes distintos aprovados, zero falhas/erros/ignorados: cadastro223 unitários+145 integração=368; identidade49+69=118; harness2. Executados test-compile, test e clean verify sequencialmente nos dois serviços, dependency:build-classpath3.10.0 e clean verify do harness. Complementos após novas asserções/testes: cadastro test+jacoco:report e identidade verify limitado aContinuidadeIT (8 integrações), preservando evidência da suíte completa no mesmo código produtivo. Relatórios Surefire/Failsafe eHTML/XML JaCoCo conferidos. Contagem usa testcases/summary: XML do teste cadastral aninhado declara115 na raiz, mas contém116 casos e summary/log confirma145 integrações, sem perda de cenário. Cobertura cadastro95,49% linhas/76,32% branches; identidade95,00%/72,84%.

Primeira suíte completa encontrou teste históricoV4→V5 aplicando tambémV6 e esperando cinco versões. Corrigido alvo paraV5 sem remover asserções; novo teste isolado cobreV5→V6. Inventário da identidade incluiV10 e testeV9→V10 preserva conta. Revisão corrigiu classificação de EmailIncompativelException comoCONFIGURACAO_INVALIDA, com teste unitário, sem alterar o schema. Testes adicionais do runner comprovam saída0 somente após retorno do serviço, erro sanitizado e rejeição de argumentos posicionais.

Harness executou bootstrap real antes do Kafka, confirmou eventoPENDENTE e encerramento sem Tomcat; worker normal publicou, identidade criou conta pendente sem credencial, Mailpit entregou e ativação interna confirmou gerente apto. Replay original após ativação manteve pessoa/evento/conta/Inbox/convite únicos; operação divergente saída2. Jornada anterior mantém replay Kafka, offsets, reinício e privacidade. Dois bancos independentes; somente launchers no classpath de teste, sem endpoint ou dependência produtiva cruzada.

Execuções comJDK21, Maven192MiB, testes384MiB, filhos256MiB, paralelismo deCPU2, temporários/logs em /var/tmp/portal-bloco09, monitor a cada3s e limites de interrupção. Memória disponível mínima1121MiB; nenhuma interrupção por memória. Nenhum contêiner/processo de teste remanescente ao fim. Sem Docker Build, Trivy, Sonar local, push ou M04. XML4/YAML15/JSON7, bash -n scripts/workflow, sh -n wrappers, actionlint1.7.12, schemas Kafka equivalentes, links do roteiro, Compose estático sem .env e git diff --check aprovados. Compose ponta a ponta não executado. M03.05 EM ANDAMENTO, aguardando aprovação integrada remota; M03 não encerrada.

### 2026-12-14 — Item 135: Encerramento da M03 — provisionamento, convite e bootstrap

Mentor confirmou c67d1b5f311abb6e589909a5be0332457183dafb/run49295505656 SUCCESS:488 testes (368 cadastro,118 identidade,2 harness), sem falhas/erros/ignorados; Docker dos serviços, Trivy e Sonar aprovados. Aprovação integrada, sem atribuir execução individual aos commits. M03/M03.05 concluídas. Limitações IAM/RBAC/Kubernetes, Compose ponta a ponta, logs PostgreSQL produtivos e recuperação administrativa excepcional preservadas. Bloco10A autorizado em dois commits: fechamento documental e persistência/testes de sessões. Git inicial limpo emmain/c67d1b5, RAM disponível2078MiB, swap livre1916MiB, nenhum contêiner ativo. Sem login, JWT, rotação, endpoints ou Bloco10B; validação integrada completa reservada ao final da M04.01.

### 2026-12-14 — Item 136: Fundação da persistência de sessões e histórico de refresh tokens

Bloco10A implementado e validado localmente. Execução própria no identidade-service: ./mvnw -B -Dit.test=SessoesPersistenciaIT,IdentidadeServiceApplicationIT verify, JDK21, compilação produtiva/de testes, 49 testes unitários e22 de integração aprovados (9 novos e13 existentes), sem falhas/erros/ignorados. PostgreSQL18.7 real via Testcontainers: banco vazio/V11, evoluçãoV10→V11 preservando conta/controle, FKs sem cascata, unicidade/formato de hash, múltiplas sessões por conta, limites de tempo, janela deslizante limitada pelo prazo absoluto, estados consumido/revogado, histórico e rollback atômico. Inventário existente de migrations atualizado paraV11 sem alterarV1–V10. Relatórios Surefire/Failsafe/JaCoCo gerados; cobertura desta execução é parcial, não substitui a suíte integrada final.

Persistência JDBC segue o padrão de credenciais/tokens já adotado. Não gera tokens nem calcula prazos de login; recebe somente hash canônico e datas. Índices de FKs não duplicam PK/UNIQUE. Prazo absoluto e metadados emitidos não são prorrogáveis; marcas terminais não são apagadas por atualização. Nenhuma limpeza implementada: histórico permanece pelo menos até a duração absoluta, conforme contrato. Notas de desenho registradas na seção4 de segurança para o futuro ADR, sem decidir antecipadamente fluxos de autenticação.

Validação sequencial com Maven192MiB/testes384MiB/CPU2, temporários/logs em /var/tmp/portal-bloco10a, monitor RAM/swap a cada3s;51s, mínimo disponível1157MiB e nenhuma interrupção por memória. Nenhum contêiner de teste remanescente. Revisão de SQL/Java/documentação e git diff --check aprovados. Nenhuma dependência, migration anterior, pipeline ou gate alterado. Não executados Docker Build/Trivy/Sonar nem suíte completa dos dois serviços/harness; estes testes integrados são obrigatórios no fechamento da M04.01. M04.01 EM ANDAMENTO. Bloco10A encerrado aqui, sem autorização de avanço10B nesta execução e sem liberação para push.

### 2026-12-14 — Item 137: Spring Security Core, carregamento da identidade e authorities

Bloco10B autorizado exclusivamente; Git inicial limpo/c3edcbf. Saldo da janela Codex não é acessível. Core7.1.3 confirmado no BOM e APIs locais javap/código oficial. identity-details-fixed:51 unitários e17 integrações PostgreSQL aprovados (4 novos+13 existentes), sem falhas/erros/ignorados; compilação produtiva/testes,54s, RAM mínima1505MiB. Credenciais versionadas sem devolver hash; PII/serialização protegidas e falta de infraestrutura sanitizada. Primeira compilação detectou dependência colocada somente em dependencyManagement; corrigida para dependência efetiva, preservando BOM. Sem segurança web no classpath. Não há login, sessão ou token emitido. CI dos novos commits pendente; baseline remoto permanece c67d1b5/run49295505656,488 testes conforme mentor.

### 2026-12-14 — Item 138: AuthenticationManager, DaoAuthenticationProvider e credenciais seguras

Bloco10B CONCLUÍDO localmente; M04.01 EM ANDAMENTO. Execução própria authentication-final no identidade-service: ./mvnw -B -Dit.test=AutenticacaoCredenciaisIT,IdentidadeServiceApplicationIT,SessoesPersistenciaIT verify e dependency-plugin3.10.0:tree. Compilação produtiva/de testes,56 unitários e31 integrações aprovados (9 autenticação,9 sessões,13 existentes), zero falhas/erros/ignorados. PostgreSQL18.7 via Testcontainers; migraçãoV11→V12 preserva hash existente, mudança posterior altera revisão; teste históricoV10→V11 limitado ao alvo11 e aplicaçãoV11 verificada entre migrations aplicadas. V1–V11 preservadas.

Core/Crypto7.1.3 confirmados na árvore efetiva, sem security-web/config ou starter-security. PasswordEncoder é exatamente a instância existente de Senhas. Nenhuma configuração HTTP produtiva, login padrão ou credencial gerada. NativeDao mantém hash substituto BCrypt para usuário inexistente, comparação adicional em estado inválido e NullUserCache. Testes unitários verificam chamada real ao mecanismo de comparação nesses caminhos, sem medir tempo constante. Integração usa BCrypt real para ambos os papéis, senha incorreta, desconhecido, pendente/sem credencial, inativo, restrito e quarentenaABERTA/RECUPERANDO; falha real de consulta é sanitizada e fail-closed.

Testados normalização somente do e-mail, preservação de espaços/Unicode, limites antes do encoder, entrada UTF-8 inválida, descarte da cópia da senha, principal/hash protegido em toString/Jackson/serialização, Request não serializável, identidade sem senha/hash e ausência de sessões/refresh/contexto persistente. Categorias nativas DaoAuthenticationProvider/ProviderManager mantidas emINFO para impedir diagnóstico com identificadores. Não há rehash: futura mutação deve usar versão e escrita condicional. Snapshot exige releitura de conta/credencial/proteções sob transação antes de qualquer emissão.

Execução sequencial JDK21, Maven192MiB/testes384MiB/CPU2, temporários/logs em /var/tmp/portal-bloco10b e monitor RAM/swap:84s, mínimo disponível831MiB, sem atingir limiares de interrupção. Contêineres de teste encerrados. Revisão preventiva, XML/YAML/JSON, scripts, actionlint, equivalência de schemas, links e git diff --check aprovados. Nenhum Docker Build/Trivy/Sonar local. CI novo e suíte completa dos dois serviços/harness permanecem pendentes e obrigatórios no fechamento da M04.01; não há liberação para push. Não iniciar10C/M04.02.

### 2026-12-14 — Item 139: Dependências JOSE e política criptográfica externa

Bloco10C–F autorizado. Git inicial limpo/8595ff7; quatro commits anteriores preservados. Dependências/APIs verificadas nos JARs e documentação Spring7.1.3. jose-compile aprovado com JDK21; rsa-unit-fixed:60 unitários aprovados, RAM mínima796MiB. Ambiguidade de importRSAKey no utilitário de teste corrigida antes da aprovação. Configuração falha sem emissor/audiência/chaves; sem geração produtiva automática. Validação de startup foi interrompida pelo monitor de swap<450MiB antes dos testes; não aprovada. Recursos de outros projetos preservados, nenhuma infraestrutura reiniciada. Continuação de código/revisão leve enquanto aguardamos recursos; validação integrada permanece obrigatória.

### 2026-12-14 — Item 140: Chaves RSA, kid e JWKS exclusivamente público

Testes criptográficos reais aprovados: pública anterior+privada ativa, JWKS sem parâmetros privados, kid ausente/duplicado, RSA1024, algoritmo incompatível, par divergente, arquivo ausente ou permissões inseguras. Chaves de teste são descartáveis em disco, por contexto; sem chave real versionada. Itens139/140 compõem um único incremento coerente de configuração/chaves; startup e suíte final seguem pendentes por limite de recursos.

### 2026-12-14 — Item 141: Emissão RS256 de Access Token com claims mínimas

tokens-unit aprovado:10 testes criptográficos/estruturais (4 chaves,4 JWT,2 refresh), JDK21,18s, RAM mínima993MiB. RSA e NimbusJwtDecoder reais comprovaram claims/header/5min, limitação por inatividade/absoluta, jti distinto, assinatura adulterada/chave incorreta/HS256 rejeitados e coexistência de assinaturas antigas/novas na rotação. Não há validaçãoHTTP produtiva. Swap recuperou folga suficiente para teste unitário limitado; startup PostgreSQL ainda não revalidado.

### 2026-12-14 — Item 142: Refresh opaco, entropia e proteção de material

Dois testes de geração/estrutura passaram na execução tokens-unit:32bytes/43caracteres, valores independentes, digest conferido por MessageDigest, entrada ausente/tamanho incorreto/caracteres inválidos e Base64 não canônico rejeitados. Material original não é logado/serializado por DTO HTTP, não é gravado no banco. Rotação e sessões serão integradas nos próximos itens do mesmo bloco autorizado.

### 2026-12-14 — Ponto de continuidade do Bloco10: validação bloqueada por memória/swap

**Não há liberação para push. M04.01 EM ANDAMENTO.** Quatro commits10A/10B preservados; incrementos novos commitados:0f53994 (JOSE/configuração/chaves),40847cf (emissãoRS256) e83b3032 (geração de refresh). Itens139–142 registrados. Validações próprias concluídas antes do bloqueio: compilaçãoJOSE,60 unitários na execução rsa-unit-fixed e10 testes focados em chaves/JWT/refresh em tokens-unit (sobrepostos; não somar como70 distintos). Nimbus10.9.1 transitivo confirmado no POM oficial de JOSE7.1.3; APIs conferidas por javap. Não há evidência de CI novo.

O monitor encerrou preventivamente rsa-startup (3s), sessions-create (18s) e sessions-small (12s) por **swap livre abaixo450MiB**; RAM permaneceu acima do limiar650MiB (mínimo observado739MiB nessas execuções). Não afirmar OOM, falha funcional ou aprovação dos testes interrompidos. Nenhum cenário novo de integração de sessões foi concluído. Testcontainers chegou a iniciar PostgreSQL, mas não há prova de validaçãoV13 ou dos cenários. Os contêineres das execuções foram encerrados; processos/dados de outros projetos e infraestrutura de desenvolvimento foram preservados. A máquina tem processos de outros projetos consumindo memória. Solicitação assíncrona de liberação de recursos enviada ao usuário, sem autorização adicional necessária para o escopo já aprovado.

Adaptação segura tentada sem alterar os limiares: Maven128MiB/Metaspace160MiB e teste256MiB/Metaspace192MiB/cache1, temporários em /var/tmp/portal-bloco10. A compilação cycle-compile com128MiB passou (9s, mínimo1058MiB). A execução reduzida de uma única classe PostgreSQL também foi interrompida por swap. Não repetir cargas até haver folga de recursos; não reduzir limiares ou encerrar aplicativos do usuário. Última observação:RAM disponível1413MiB/swap436MiB. Espaço em disco livre166GiB; temporários não estão emtmpfs.

**Trabalho não commitado preservado, ainda sem aceite:**

- V13 aditiva: revisão de credencial por sessão, refresh utilizável único, histórico legado revogado sem exclusão, auditoria e sequência monotônica para impedir reinício da revisão após exclusão/reinserção. V1–V12 intactas.
- EstadoSessoes, TransacaoSessoes e FluxoSessoes: revalidação pós-BCrypt, criação, rotação, reuse por resultado pós-commit, revogação individual/global, fence da conta e consulta autoritativa.
- RevogacaoPersistente e integração em ProtecaoPessoa.restringir/QuarentenaStore.registrar, sem revogar ao simples adquirir a âncora. Recuperação não restaura sessões.
- AuditoriaSessoes/MetricasSessoes com callbacks pós-commit e proteção contra exceção de métrica após commit. Proteções adicionais de serialização e validação de key_ops RSA estão escritas, ainda precisam revalidação.
- SessoesSegurancaIT e ConfiguracaoTesteSessoes: cenários escritos de transação, assinatura, rollback, clocks, histórico, reuse durável, recuperação, limites, credencial substituída, concorrência real por latches/pg_stat_activity e migraçãoV12→V13. **Não executados/aprovados.**
- Harness: chave descartável fornecida somente à identidade, AtivacaoFixture amplia jornada real para duas inicializações da identidade, autenticação/sessão/JWT/refresh/reuse/revogação. Preparação e fonte alteradas; harness novo ainda não compilado/executado. Não substituir pelo resultado remoto anterior.

Algumas revisões de fonte/testes foram feitas **depois** de cycle-compile (key_ops, callback de métrica e último teste de migração); repetir compilação do estado final. Revisão estática XML/YAML/JSON, actionlint, shell, schemas Kafka, links e git diff --check aprovados. ProcedimentoRSA local e limites operacionais documentados, mas não executado para gerar chave de uso produtivo. Nenhuma chave privada foi versionada.

**Retomada exata:** verificar recursos e Git; compilar estado atual; executar primeiro SessoesSegurancaIT, corrigir autonomamente falhas reais e validar os cenários. Organizar commits lógicos restantes (143–148) somente com verificações pertinentes, preservando o código atual. Não restaurar cegamente backups auxiliares em /var/tmp: repositório/workingtree são fonte oficial. Depois executar test-compile/test/clean verify sequencialmente no colaborador-service e identidade-service, preparar classpath e executar harness completo; conferir relatórios/cobertura/estáticas/limpeza. Não executar Docker Build/Trivy/Sonar locais. Apenas então avaliar PRONTO PARA PUSH; não iniciarM04.02 e não realizar push. Autorização integral do usuário permanece válida; bloqueio é exclusivamente de recursos para validação, não de permissão.

### 2026-12-14 — Item 143: Revisão de key_ops e proteção da serialização de segredos

Retomada autorizada após o usuário adicionar segunda swap4GiB, preservando a anterior. Conferência própria inicial:RAM disponível2947MiB, swap livre5301MiB/total8191MiB; nenhum contêiner ativo. Limiares650MiB RAM/450MiB swap preservados. Primeiro teste revelou que Nimbus rejeitava key_ops incompatível já no builder do dado sintético; cenário corrigido para JSON externo inválido, sem remover a validação. sessions-resumed-fixed aprovou66 unitários e22 integrações PostgreSQL, zero falhas/erros/ignorados,66s, RAM mínima1716MiB. Esses resultados superam o bloqueio anterior, preservado no histórico. Código transacional e harness permanecem preservados para separação em commits; suíte final completa e CI pendentes.

### 2026-12-14 — Item 144: Criação transacional de sessões e revalidação da credencial

M04.01: criação e assinatura dentro da mesma transação; fachada NEVER entrega o resultado somente depois do commit do colaborador transacional. V13 preserva histórico e desautoriza sessões legadas. Validação própria:66 unitários e22 integrações PostgreSQL aprovados em sessions-resumed-fixed, RAM disponível mínima1716MiB.

### 2026-12-14 — Item 145: Rotação atômica e expiração deslizante dos refresh tokens

Rotação, expiração5min/7dias/30dias, histórico e rollback aprovados nos22 testes PostgreSQL do ciclo de sessões; não há tolerância silenciosa ou retry automático de refresh.

### 2026-12-14 — Item 146: Reuse detection e revogação confirmada antes da rejeição

Reuse detection confirmado em nova conexão, inclusive token consumido além da própria expiração com sessão ainda válida; disputa real resulta em uma rotação original e uma rejeição com revogação durável.

### 2026-12-14 — Item 147: Revogação, consulta autoritativa e contenções de segurança

Revogação, isolamento, indisponibilidade real e concorrências com criação, restrição e quarentena aprovados. Ordem: organização quando já exigida pelo chamador → pessoa → conta → credencial → sessão → refresh → auditoria; nunca adquirir organização depois de pessoa. M04.01 permanece EM ANDAMENTO.

### 2026-12-14 — Item 148: Auditoria transacional e métricas pós-commit do ciclo de sessões

Revisão do ciclo de sessões: correção da classificação de auditoria de falhas de renovação/revogação, testes de métrica pós-commit e rollback de revogação/fence por falha real de auditoria. A nova classificação revelou fixture que proibia inclusive rejeições já auditadas; CHECK de falha ajustado para atingir somente conclusão de renovação/revogação, preservando todas as asserções de rollback. Revalidação própria sessions-audit-fixed aprovada:68 unitários e24 integrações PostgreSQL, zero falhas/erros/ignorados, RAM disponível mínima1676MiB.

### 2026-12-14 — Item 149: Configuração criptográfica nos processos operacionais de teste

Primeiro clean verify final: colaborador aprovado223 unitários+145 integrações; identidade68 unitários aprovados,111 integrações com1 falha e1 erro em QuarentenaIT. Os processos de recuperação não recebiam a configuração RSA externa obrigatória; adicionadas somente variáveis sintéticas do contexto aos processos filhos. Revisadas as outras inicializações de JVM: harness recebe chave própria descartável. Sem alteração de segurança produtiva ou remoção de asserções. Revalidação própria recovery-rsa-fixed aprovada:68 unitários+12 integrações QuarentenaIT, sem falhas/erros/ignorados; mínimo disponível1797MiB. Execução completa da identidade e harness serão repetidas/continuadas.

### 2026-12-14 — Item 150: Jornada distribuída com autenticação, JWT e sessões duráveis

Fixture distribuída ampliada com serviços reais da identidade, assinatura/verificação criptográfica, persistência após reinício, rotação/reuse, revogação individual/global e manutenção de gerente apto. Não cria endpoint e usa JARs/processos/bancos independentes. Execução final ainda em curso; não declarar harness aprovado antes de conferir seu relatório.

### 2026-12-14 — Item 151: Validação explícita do tipo de Access Token nas fixtures

Suítes completas aprovadas: cadastro223 unitários+145 integrações, identidade68 unitários+111 integrações; primeiro harness apresentou2 falhas na verificação JWT da fixture. Diagnóstico restrito à etapa/categoria identificou JWT:JwtValidationException. Configurado validador nativo explícito para at+jwt e preservados prazo/emissor/audiência; adicionadas rejeições criptográficas reais para tipo JWT/ausente. APIs confirmadas por javap e Javadoc oficial7.1.3. Código produtivo não mudou; harness será reexecutado integralmente.

### 2026-12-14 — Item 152: Validação integrada da autenticação e segurança de sessões

Validação final própria aprovada:368 testes cadastrais (223 unitários/slices+145 integrações),179 identidade (68 unitários+111 integrações),2 distribuídos; total549, zero falhas/erros/ignorados. Baseline remoto488 preservado e61 novos casos. Colaborador: ./mvnw -B test-compile, test, clean verify; identidade: mesmos comandos, repetição após correção das JVMs de recuperação; dependency-plugin3.10.0:build-classpath e harness ./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify. Último harness final2-distributed aprovado177s; chave opaca/JWT não impressos. A correção posterior foi exclusivamente de validação nas fixtures; quatro testes criptográficos reexecutados, sem alteração produtiva depois do clean verify aprovado. Unidade/JaCoCo da identidade novamente executados no estado final.


### Resultado consolidado do Bloco10 — validação local da M04.01

**Implementado e aprovado localmente; M04.01 EM ANDAMENTO até CI. PRONTO PARA PUSH pelo usuário após o commit final e Git limpo. Nenhum push executado.** Baseline remoto continua c67d1b5/run49295505656, origem mentor; não atribuir ao CI os testes próprios abaixo.

| Suíte final | Unitários/slices | Integrações reais | Falhas/erros/ignorados |
|---|---:|---:|---|
| colaborador-service |223|145|0/0/0|
| identidade-service |68|111|0/0/0|
| harness independente |—|2|0/0/0|
| Total |291|258|549 aprovados|

Contagem pelo Failsafe summary e casos efetivos de XML; a soma do atributo tests de suites aninhadas do cadastro é144, mas há145 casos executados, confirmados pelo summary. Não somar execuções repetidas como novos cenários. JaCoCo: cadastro995/1042 linhas (95,49%),406/532 branches (76,32%); identidade1067/1111 linhas (96,04%),659/892 branches (73,88%). HTML/XML em cada target/site/jacoco. Relatórios Surefire/Failsafe em cada target, logs/monitoramento em /var/tmp/portal-bloco10; não versionados.

Evidências próprias: final-colaborador-service-{compile,unit,verify}, final2-identidade-service-{compile,unit,verify}, final-classpath, final2-distributed e final-identity-unit-report. JDBC/PostgreSQL18.7, Kafka4.2.2 e Mailpit1.34.1 reais, JDK21; Maven192MiB, testes320MiB e processos filhos256MiB, com limites de metaspace/CPU e temporários em disco. Mínimo disponível no ciclo final aprovado1038MiB RAM e4820MiB swap livre; nenhuma interrupção por recursos nesta rodada. Limiares650MiB RAM e450MiB swap mantidos. Segunda swap foi configurada pelo usuário, não pelo agente. Processos externos/desenvolvimento preservados. Conferência final:zero processos Java do projeto e zero contêineres em execução; nenhuma chave descartável remanescente no temporário dedicado.

A jornada distribuída verifica serviços/bancos independentes, bootstrap real, Outbox/Inbox e offsets, entrega SMTP e ativação reais, assinatura RS256 com chaves descartáveis externas, persistência da sessão após reinício do contexto, rotação/reuse e revogação individual/global; gerente permanece apto sem sessão aberta. Somente fixtures de teste, sem endpoint de bypass ou dependência Maven produtiva entre serviços.

Revisão corretiva: dependência efetiva Core no10B; builder Nimbus rejeitando dado inválido antes da aplicação (JSON sintético corrigido); validação key_ops e campos ignorados na serialização; sequência global de revisão para evitar reinício após substituição de credencial; classificação de auditoria e fixture de falha limitada a sucesso; RSA ausente nas JVMs de recuperação; tipo JWT genérico incompatível com at+jwt na verificação do harness. Falhas e tentativas anteriores permanecem no histórico e foram superadas por execuções aprovadas; nenhum teste removido ou gate alterado.

Validações leves: actionlint1.7.12;4 XML,15 YAML sem chaves duplicadas,7 JSON; scripts bash/sh, passos shell do workflow e3 blocos shell do runbook; schemas Kafka idênticos; links/numeração do roteiro; Compose com --no-interpolate e git diff --check. Migrations V1–V10 preservadas; V11/V12/V13 aditivas somente na identidade. Nenhuma chave privada ou configuração protegida foi versionada.

Commits locais anteriores preservados: ea81011, c3edcbf,6ff4d55,8595ff7,0f53994,40847cf,83b3032,5e910d7; novos bf6a11c,dad4e23,378e3cf,c39d872. Commit integrado de testes/documentação deste incremento será identificado pelo Git, sem commit artificial de autorreferência. Roteiro135–152, ADR-025 e documentos normativos atualizados. Dependências novas da M04.01: Core7.1.3 e OAuth2 JOSE7.1.3, com Crypto7.1.3 e Nimbus10.9.1 efetivos via BOM. Nenhuma biblioteca JWT paralela ou segurança Web adicionada.

**Limites preservados:** sem filtros/Controllers de autenticação, endpoints JWKS/sessão, Authorization Server, Resource Server, OAuth2 interno, cookies, Gateway ou M04.02. Validação autoritativa HTTP e rejeição imediata de access token revogado nos recursos dependem dos próximos marcos. Não há limpeza de histórico de refresh; retenção até o absoluto deve ser preservada. Gestão produtiva de chaves/rotação autorizada, IAM/secrets, proteção de logs PostgreSQL, publicação e demais pendências anteriores continuam externas a esta entrega. Procedimento local de geração de chaves foi documentado e validado estaticamente; não foi executado com material real. Docker Build, Trivy e SonarQube não executados localmente: aguardam GitHub Actions. Não iniciar M04.02 neste bloco.

### 2026-12-14 — Item 153: Reutilização de SecureRandom na validação do par RSA

Evidência reportada pelo mentor: remoto a4e91e05f0dffbbf08083b3a1ae86949337abae0, run49420964603,549 testes aprovados sem falhas/erros/ignorados; Docker Build dos dois serviços e Trivy aprovados; SonarQube Quality Gate FAILED por java:S2119 em ChavesAssinatura.conferirPar. Não é aprovação integrada da M04.01. Causa: SecureRandom criado e descartado a cada validação de par. Correção mínima: atributo private static final e nextBytes reutilizado; restante da validação criptográfica preservado. Revisão correlata jwt/sessao/autenticacao:TokensRefresh já reutiliza o gerador. Execução própria residual-focused:8 testes reais de chaves/JWT aprovados, zero falhas/erros/ignorados, mínimo disponível988MiB; início das suítes completas sequenciais. Sem builds Docker, Trivy ou Sonar locais, push ou M04.02. Um único commit lógico planejado para código/progresso/roteiro após validação completa.


**Encerramento local do item153:** todos os comandos obrigatórios aprovados nesta rodada, sem retentativa/falha local: `./mvnw -B test-compile`, `./mvnw -B test` e `./mvnw -B clean verify` sequenciais em ambos os serviços; classpath pelo dependency-plugin3.10.0 e `./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify`. Focados:8 testes de chaves/JWT. Suítes completas:cadastro223 unitários/slices+145 integrações; identidade68 unitários+111 integrações; harness2 jornadas. Total549 casos, zero falhas/erros/ignorados. Surefire/Failsafe e JaCoCo HTML/XML conferidos;145 integrações cadastrais confirmadas pelo Failsafe summary e casos efetivos, apesar do atributo agregado144 em XML de suites aninhadas.

JaCoCo final:cadastro995/1042 linhas (95,49%) e406/532 branches (76,32%); identidade1068/1112 linhas (96,04%) e659/892 branches (73,88%). Logs e monitoramento próprios `residual-*-result.json`, `residual-*-memory.jsonl` e `residual-*.log` em `/var/tmp/portal-bloco10`, sem material criptográfico impresso. JDK21, Maven192MiB, testes320MiB e filhos256MiB, execução sequencial/temporários em disco. RAM disponível mínima781MiB; swap livre mínima3967MiB. Limiares650MiB/450MiB preservados; nenhuma interrupção por recursos. Sem processos Java do projeto ou contêineres remanescentes, sem limpeza de recursos de desenvolvimento.

Actionlint, XML/YAML/JSON, bash/sh, scripts do workflow/runbook, Compose estático, equivalência dos schemas Kafka, links/numeração1–153 e git diff --check aprovados. Nenhum teste, contrato, dependência, migration, workflow ou gate alterado. Somente ChavesAssinatura, progresso e roteiro. Commit convencional desta correção realizado após as verificações, hash a confirmar posteriormente pelo histórico Git, sem commit artificial de autorreferência. **PRONTO PARA PUSH após commit/Git limpo; M04.01 EM ANDAMENTO até CI.** Não executados Docker Build/Trivy/Sonar localmente, push ou M04.02. O FAILED remoto de a4e91e0 é preservado como evidência histórica; não declarar Quality Gate corrigido remotamente antes da reanálise.

### 2026-12-14 — Item 154: Encerramento da M04.01 após aprovação integrada

Mentor confirmou remotamente main/e8feff8f3e1eb8188acc2d4a6953e1f9fa315be4, workflow49433447509/job152164173100 SUCCESS,549 testes e todos os gates, incluindo S2119 resolvido. M04.01 CONCLUÍDA; M04.02 inicia somente Bloco11A (dependência oficial, registro persistente e testes focados). Git inicial limpo; RAM disponível2713MiB, swap livre5123MiB, nenhum contêiner ativo. Planejados commit documental e incremento coerente de persistência/testes; sem endpoints,11B,push ou varredura ampla. Limite de utilização Codex não é consultável pela ferramenta.

### 2026-12-14 — Item 155: Fundação oficial do Authorization Server e limites de autoconfiguração

Bloco11A: compilação inicial confirmou Authorization Server/Web/OAuth2 Resource Server7.1.3 e Nimbus10.9.1 transitivos, sem security-config ou módulos Boot Security. O POM oficial exclui commons-logging no caminho spring-core mais próximo; primeira execução falhou por LogFactory ausente. Dependência direta gerenciada restaura1.3.6 já presente no JAR aprovado, sem atualização de versões. Novo teste confirma ausência real de SecurityFilterChain e rotas/login/descoberta; teste legado de ausência de biblioteca Web foi atualizado para ausência efetiva de beans SecurityFilterChain/FilterChainProxy, mantendo a sanitização de falha de infraestrutura. Sem configuração HTTP produtiva, endpoints ou11B.

### 2026-12-14 — Item 156: Persistência JDBC oficial e bloqueio de clientes de serviço

Registro interno aceita somente UUID, client ID por aplicação, secret já codificado BCrypt, client_secret_basic/client_credentials e subconjunto dos scopes contratuais. TTL inicial5min/máximo5min; leitura não usa cache e bloqueados retornam null. Atualização de secret/settings não habilita automaticamente; expiração/rotação utilizam colunas oficiais. Invalidação de tokens, provisionamento produtivo e auditoria operacional completa são pendências11B/M04.02. Teste de unicidade foi corrigido para usar hashes distintos entre aplicações, preservando a rejeição nativa de hashes compartilhados. V1–V13 preservadas; apenas inventário esperado de migrations do teste foi atualizado para14.

### 2026-12-14 — Item 157: Validação PostgreSQL da fundação OAuth2 sem exposição HTTP

Execução própria oauth-clients-final: ./mvnw -B -Dit.test=ClientesServicoIT,IdentidadeServiceApplicationIT,AutenticacaoCredenciaisIT,SessoesSegurancaIT clean verify, JDK21/PostgreSQL18.7 reais.69 unitários+52 integrações (6 novas de clientes,13 contexto/provisionamento,9 autenticação,24 sessões), zero falhas/erros/ignorados. Novo unitário exercita12 configurações incompatíveis antes de qualquer acesso JDBC. Upgrade13→14 preserva conta existente; hashBCrypt/Basic/Client Credentials e settings oficiais recuperados; cliente bloqueado permanece bloqueado após atualização de credencial; componentes recriados em conexão independente recuperam estado. Nenhum endpoint/token/JWKS/login/descoberta ou SecurityFilterChain habilitado. Relatórios Surefire/Failsafe/JaCoCo gerados; cobertura desta rodada é parcial por seleção de integrações, não cobertura integrada do projeto. Não foram executados a suíte cadastral, o harness, Docker Build, Trivy ou Sonar. Validação integrada completa permanece obrigatória ao encerrar M04.02; CI deste incremento pendente.


**Encerramento do Bloco11A:** fundação+persistência+testes constituem um único incremento lógico após o commit documental ecbc4b2, sem commits artificiais de dependência desacoplada. APIs/schema oficial7.1.3 e licença Apache-2.0 conferidos no artefato resolvido e documentação oficial. Commons Logging direto1.3.6 restaura a dependência já presente antes, sem mudar BOM, stack ou pipeline. Primeiro teste falhou por LogFactory ausente (69 casos unitários:5 falhas/22 erros; integrações não executadas); segunda rodada teve69 unitários aprovados e52 integrações com1 falha de asserção antiga de classpath e1 erro por hash compartilhado na fixture. Causas corrigidas, sem supressão/remoção de cenário. Rodada final limpa aprovou121 casos.

Mínimos observados em todas as execuções:RAM disponível1403MiB; swap livre5125MiB. Na rodada final aprovada:1547MiB RAM/111s. Maven192MiB/testes320MiB, CPU2, cache de contexto1, temporários/logs em /var/tmp/portal-bloco10, limiares650MiB RAM/450MiB swap preservados e nenhuma interrupção por recursos. Processos de desenvolvimento preservados. Testes verificam ausência de secret/hash em logs; somente dados/chaves descartáveis. O teste de persistência recria repository/conexão, não declara reinício completo de JVM ou execução distribuída.

M04.02 EM ANDAMENTO. ADR-026 em implementação. Bloco11B não iniciado. Dependências/configuração de filtros, autenticação de aplicação, emissão JWT interno/audiência/scopes, bloqueio com invalidação efetiva de tokens, procedimentos/auditoria de provisionamento e endpoint interno de sessão continuam pendentes. Não há token ou JWKS HTTP, configuração HTTP produtiva ou cliente padrão. Sem push.


Revisão final: actionlint,4 XML/15 YAML/7 JSON, scripts shell/workflow, equivalência dos schemas Kafka, links e sequência do roteiro1–157 e git diff --check aprovados. V1–V13 não alteradas. Perfil de teste desabilita apenas listeners/SMTP externo, sem excluir autoconfiguração de segurança; ausência efetiva de filtros/rotas foi verificada sem bypass. JAR conferido com Authorization Server7.1.3 e Commons Logging1.3.6, sem security-config ou módulo Boot Security. Nenhum processo Java do projeto ou contêiner remanescente. BLOCO11A CONCLUÍDO localmente, CI novo pendente; encerrar avanço aqui.

### 2026-12-14 — Item 158: Metadados oficiais do Authorization Server sem exposição HTTP

Bloco11B.1 autorizado exclusivamente, Git inicial limpo emadd5165/ahead2 comecbc4b2 preservado; baseline remotoe8feff8/run49433447509 mantém549 testes/gates aprovados pelo mentor. APIs oficiais7.1.3 confirmadas por javap e Javadoc. Configuração usa portal.autenticacao.emissor já validado (não há parâmetro novo ou fallback para Host); apenas metadados, sem SecurityFilterChain, generator ou roteamento. Planejado um commit coerente de componentes/configuração+testes/docs; sem novas dependências, migrações,11B.2,push ou suíte distribuída.

### 2026-12-14 — Item 159: Autenticação nativa de aplicações e validação de grant/scopes

Método interno valida Basic/Client Credentials, limitesUTF8 da credencial e scopes registrados; comparaçãoBCrypt nativa, secret sem trim, cópia apagada ao concluir. Desconhecido/bloqueado/credencial errada/expirada retornam invalid_client sanitizado, escopo inválido invalid_scope e falha de banco server_error sem causa/mensagem original. DTO contém só ID/clientId/scopes, sem secret/hash. Não registra manager/provider de clientes como beans para não substituir o AuthenticationManager de usuários. Rehash automático do provider é desativado: verificação delega ao encoder existente e não grava credenciais. Nenhuma sessão/token é criada.

### 2026-12-14 — Item 160: Validação focada de configuração, clientes e não emissão

Execução própria oauth-auth-first aprovada na primeira rodada: ./mvnw -B -Dit.test=AutenticacaoClientesIT,ClientesServicoIT,AutenticacaoCredenciaisIT,IdentidadeServiceApplicationIT clean verify, JDK21/PostgreSQL18.7 reais.71 unitários+36 integrações, zero falhas/erros/ignorados; compilação produtiva/testes e relatórios Surefire/Failsafe/JaCoCo. Testes de secret incorreto, inexistente, bloqueioV14, métodos/grants proibidos, scopes não registrados, expiração, BCrypt10 sem rehash, espaços/Unicode e tamanhoUTF8, banco indisponível e recuperação, ausência de contexto/sessão de usuário/emissão e privacidade. Não executados suíte cadastral, harness, Docker Build, Trivy ou Sonar. Validação integrada completa permanece obrigatória ao encerrar M04.02.


**Encerramento local11B.1:** uma unidade coerente de configuração/componentes nativos e respectivas validações, sem commits artificiais. Recursos na rodada aprovada:87s, RAM disponível mínima918MiB/swap livre5071MiB; Maven192MiB/testes320MiB, CPU2, cache1 e temporários/logs em /var/tmp/portal-bloco10. Limiares650MiB/450MiB preservados, sem interrupção ou alteração de aplicações do usuário. Novos testes de configuração e autenticação não mudam testes anteriores. Sem novas dependências, migrations, alterações de filtros, pipeline ou gates.

O OAuth2AuthorizationService nativo vazio exigido pelo construtor do provider fica somente como dependência estrutural privada de PKCE inalcançável (sem parâmetros extras/grant authorization_code). Nenhum estado de autorização/token é gravado em memória ou publicado como bean. Não substitui a futura decisão de persistência/fluxo HTTP. Auth de cliente é leitura PostgreSQL e BCrypt reais; saída é snapshot preliminar e não autoriza emissão sem revalidação. Claims/audiência/JWT de serviço, HTTP/JWKS, invalidação efetiva e integração distribuída ficam para autorização11B.2/posteriores. M04.02 EM ANDAMENTO. Sem push.


Revisão final11B.1: actionlint, XML/YAML/JSON, scripts shell/workflow, schemas Kafka equivalentes, links/numeração1–160 e git diff --check aprovados. Nenhum processo Java do projeto ou contêiner remanescente. BLOCO11B.1 CONCLUÍDO localmente; M04.02 e ADR-026 EM ANDAMENTO, novo CI pendente. Os dois commits anteriores ecbc4b2/add5165 foram preservados. Encerrar aqui, sem11B.2 ou push.

### 2026-12-15 — Item 161: Revalidação transacional do cliente antes da emissão

Bloco11 restante integral autorizado; Git inicial f02a4a8/ahead3 limpo, commits anteriores preservados. RAM inicial3225MiB/swap8087MiB livre, disco161GiB, nenhum contêiner ativo. Emissão nativa sob lock curto da linha do cliente; prova de revisão anexada somente em memória ao RegisteredClient, removida antes de persistir settings. Nenhum rehash automático, endpoint administrativo ou segredo produtivo criado.

### 2026-12-15 — Item 162: JWT de serviço com JwtGenerator e perfil distinto

JwtGenerator e provider Client Credentials oficiais preservam semântica OAuth2. Defaults públicos configuráveis portal.oauth2.audiencia-interna=portal-internal e cliente-validacao=colaborador-service; audiência não pode coincidir com a dos usuários. Tempo/skew30s e claims obrigatórias verificados. Emissor de usuário M04.01 não foi alterado.

### 2026-12-15 — Item 163: JWKSource público e compartilhamento seguro da assinatura

GET/oauth2/jwks publica somente material público, com seleção determinística do kid de assinatura no encoder existente. Chaves externas regulares/protegidas, mínimoRSA2048 e SecureRandom reutilizável mantidos. Teste HTTP lê JWKSet público e verifica assinatura com biblioteca real independente.

### 2026-12-15 — Item 164: Revisão monotônica e invalidação autoritativa de tokens

Avaliado OAuth2AuthorizationService: JDBC oficial persiste Bearer e InMemory retém tokens sem autoridade entre réplicas. Para perfil exclusivamente JWT/CC sem introspecção/revogação por token, serviço sem armazenamento valida o tipo em save e não retém Bearers; leituras retornam ausente e remove recusa (revogação exige revisão do cliente). Autoridade PostgreSQL por revisão, não lista positiva de tokens; endpoints que dependeriam do store não são expostos. Nenhuma migration anterior alterada.

### 2026-12-15 — Item 165: SecurityFilterChain restrita do Authorization Server

Spring Security Config7.1.3 adicionado sem starter/upgrade. Sem permitAll genérico; somente JWKS público. Contextos não web não registram chains. Produção/staging recusam transporte não seguro antes de processar credenciais, sem confiar em headerForwarded arbitrário ou redirecionar secret. TLS/rede confiável de infraestrutura continuam obrigatórios. Endpoints não autorizados continuam404 pelo inventário/ausência de mapeamentos. Testes legados de não exposição adaptados à habilitação contratual, preservando restrição dos demais caminhos.

### 2026-12-15 — Item 166: Testes reais do Authorization Server e disputa de emissão

Primeira compilação detectou import LocalServerPort de pacote inexistente; corrigido pelo JAR efetivo Boot4.1.3. Rodadas seguintes aprovam emissor/framework, HashBasic real,400/401/503 conforme etapas e estados, scopes/grants, estado bloqueado/rotacionado, revisão e falha PostgreSQL. Disputa usa conexão/transação independentes, espera observável em pg_stat_activity, timeouts e encerramento de executor; nenhum Thread.sleep. Testes adicionais rejeitam JWT de usuário e serviço assinado com perfil inválido; relatório final do incremento será conferido antes do commit. Não são aprovação remota.


Incremento161–166 validado: oauth-emission-final aprovou71 unitários+42 integrações focadas; após ampliar perfil/TLS/headers, oauth-core-reviewed aprovou73 unitários+7 integrações HTTP reais, sem falhas/erros/ignorados (sobrepostos, não somar). Mínimo disponível2333MiB nas rodadas bem-sucedidas, sem interrupção. Actionlint/estruturas/shell/schema/links/diffcheck aprovados. Commit agrupa emissão+invalidação+HTTP inseparáveis para não expor estado intermediário inseguro. Endpoint interno, cliente/resiliência e validação integrada final ainda pendentes.

### 2026-12-15 — Item 167: Segurança do endpoint interno

Cadeia interna stateless implementada; falhas transacionais na leitura do cliente também são sanitizadas. Sem expansão da segurança geral de negócio.

### 2026-12-15 — Item 168: Contrato de validação autoritativa de sessão

Jti estrutural obrigatório, sem inventário de Access Tokens. A futura camada M04.03 deverá verificar o JWT de usuário antes de consultar as claims autoritativamente.

### 2026-12-15 — Item 169: Testes HTTP de segurança e validação interna

Compilação e 73 unitários aprovados; 10 cenários HTTP PostgreSQL aprovados na execução internal-http-pass; ampliação final de restrição/inatividade revalidada em internal-http-final. Corrigidos tipo explícito do ProblemDetail, tratamento nativo de AuthenticationServiceException e fixture transacional compatível com constraint diferida de credencial/ativação. CI integrado pendente.

### 2026-12-15 — Item 170: OAuth2 Client e configuração de destino interno

OAuth2 Client 7.1.3 pelo BOM; WireMock standalone3.13.2 Apache-2.0 somente teste. Não há configuração HTTP produtiva das APIs cadastrais; profile bootstrap não cria cliente remoto.

### 2026-12-15 — Item 171: Gerenciamento e reutilização de tokens de aplicação

Requisição OAuth2 real pelo cliente oficial, scopes mínimos e secret externo; resposta OAuth2 exige token Bearer, validade positiva de até300s e ausência de refresh. Cache não representa autorização de usuário.

### 2026-12-15 — Item 172: HTTP Service Client e interpretação estrita da resposta

10 testes WireMock aprovados, compilação e suíte unitária cadastral aprovadas em identity-client-context, contexto PostgreSQL real aprovado; rodada identity-client-final revalida scope externo restrito e privacidade. Sem executar suíte integrada completa nesta etapa intermediária.

### 2026-12-15 — Item 173: Timeouts, orçamento total e propagação de contexto

Resilience4j2.4.0 direto, Apache-2.0, e starter RestClient4.1.3 pelo BOM. Compilação, 20 testes focados aprovados em resilience-final, zero falhas/erros/ignorados; contexto PostgreSQL116 cenários aprovados em resilience-context. RAM mínima desta rodada2909MiB, sem abortar por memória. Integração final dos dois serviços/harness ainda pendente.

### 2026-12-15 — Item 174: Circuit Breaker da consulta de identidade

Resilience4j2.4.0 direto, Apache-2.0, e starter RestClient4.1.3 pelo BOM. Compilação, 20 testes focados aprovados em resilience-final, zero falhas/erros/ignorados; contexto PostgreSQL116 cenários aprovados em resilience-context. RAM mínima desta rodada2909MiB, sem abortar por memória. Integração final dos dois serviços/harness ainda pendente.

### 2026-12-15 — Item 175: Bulkhead e isolamento de recursos

Resilience4j2.4.0 direto, Apache-2.0, e starter RestClient4.1.3 pelo BOM. Compilação, 20 testes focados aprovados em resilience-final, zero falhas/erros/ignorados; contexto PostgreSQL116 cenários aprovados em resilience-context. RAM mínima desta rodada2909MiB, sem abortar por memória. Integração final dos dois serviços/harness ainda pendente.

### 2026-12-15 — Item 176: Retry restrito à consulta de leitura

Resilience4j2.4.0 direto, Apache-2.0, e starter RestClient4.1.3 pelo BOM. Compilação, 20 testes focados aprovados em resilience-final, zero falhas/erros/ignorados; contexto PostgreSQL116 cenários aprovados em resilience-context. RAM mínima desta rodada2909MiB, sem abortar por memória. Integração final dos dois serviços/harness ainda pendente.

### 2026-12-15 — Item 177: Métricas e testes de resiliência

Resilience4j2.4.0 direto, Apache-2.0, e starter RestClient4.1.3 pelo BOM. Compilação, 20 testes focados aprovados em resilience-final, zero falhas/erros/ignorados; contexto PostgreSQL116 cenários aprovados em resilience-context. RAM mínima desta rodada2909MiB, sem abortar por memória. Integração final dos dois serviços/harness ainda pendente.

### 2026-12-15 — Item 178: Harness distribuído de comunicação OAuth2 e sessão

As duas jornadas passaram no harness real m04-02-final-distributed (180s). Troca de sinais contém apenas identificadores/booleans em diretório temporário restrito; secret descartável via ambiente, nenhum endpoint produtivo adicional. Métrica de emissão comprova reutilização. Adotada API configureMessageConverters disponível no Framework7.0.11, removendo uso depreciado. Primeira validação final:598 testes (243+145 cadastro,73+135 identidade,2 distribuídos), zero falhas/erros/ignorados. Revisão adicional de limite NaN e revalidação final subsequente registradas separadamente; CI remoto pendente.

### 2026-12-15 — Item 179: Revisão integrada de segurança e limites de configuração

22 testes focados aprovados, compilação real JDK21. Correção concreta: Float.isFinite no limiar de falhas; novos casos rejeitam destinos, secrets, scopes, tempos e limites incorretos. Sem suppressions, exclusões, alteração de migrations anteriores ou quality gates. Revalidação completa cadastral e harness iniciada após a correção; identidade já validada no mesmo estado fonte, sem alteração subsequente.

### 2026-12-15 — Item 180: Consolidação documental e validação final da M04.02

Validação local final: **600 testes**, zero falhas, erros ou ignorados: cadastro 245 unitários + 145 integrações; identidade 73 unitários + 135 integrações; harness2. Não somados testes focados/repetidos. JaCoCo cadastro 95.79% linhas/78.33% branches; identidade 96.07%/72.46%. RAM disponível mínima 1678MiB; swap livre mínima 7202MiB; nenhuma interrupção por recursos. Confirmação remota do novo estado ainda pendente. Sem push. M04.02 EM ANDAMENTO até CI integral; M04.03 não iniciada.

#### Comandos e evidências finais

JDK21, Maven sequencial e temporários em /var/tmp/portal-bloco10/tmp. Em ambos os serviços: ./mvnw -B test-compile; ./mvnw -B test; ./mvnw -B clean verify. No cadastro: ./mvnw -B org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -DincludeScope=test -Dmdep.outputFile=target/integration-classpath.txt. Raiz: ./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify. Sem flags de skip. Identidade manteve exatamente o estado fonte aprovado na primeira suíte completa; após NaN revalidaram-se cadastro/classpath/harness. Evidências locais em /var/tmp/portal-bloco10/m04-02-final-* e m04-02-reviewed-*; relatórios nos targets dos três projetos. Logs brutos não versionados.

Defeitos reais resolvidos: uso de API de localização de porta incompatível; conversor Basic nativo não repete parâmetros CC no objeto autenticado; ProblemDetail sem tipo explícito causava500; failure handler nativo repropagava indisponibilidade em vez de responder503; fixture de credencial/ativação precisava de transação única pela constraint diferida; API messageConverters depreciada substituída; limiar NaN/infinito rejeitado. Preservados critérios, migrations anteriores, 549 cenários de referência e os testes novos.

Commits anteriores preservados: ecbc4b2, add5165, f02a4a8. Incrementos locais:3141e2c (emissão/revisão/HTTP),863c714 (validação interna),24861e8 (cliente),c17a868 (resiliência),fb056a1 (harness),b3f35e1 (limites não finitos). Commit documental final será informado no relatório do agente; confirmação do próprio hash fica para o próximo incremento, sem commit artificial de autorreferência.

Parecer local: PRONTO PARA PUSH, condicionado somente à decisão do usuário de publicar. Nenhum push realizado. Docker Build/Trivy/SonarQube e CI do novo estado ainda não executados remotamente; aprovação e8feff8 aplica-se somente ao baseline. M04.02 permanece EM ANDAMENTO, M04.03 não iniciada. Pendências produtivas: TLS, secrets, IAM/RBAC, isolamento de rede, logs PostgreSQL, deployment e futura segurança geral de APIs. Não há bloqueador local remanescente.

### 2026-12-15 — Correção residual CSRF da M04.02 em validação

Escopo restrito ao run49544899620/efce412: duas issues java:S4502 confirmadas na API pública do Sonar. Removidas exceções CSRF explícitas redundantes; mecanismos nativos7.1.3 preservados. Basic protegido adicionalmente por marcador não simples e recusa de evidências de navegador; Bearer somente no header, guarda de presença/sintaxe anterior ao CSRF mantém401 sem sessão. RestClient cadastral adaptado ao marcador. Nenhuma dependência, migration, gate ou endpoint novo.

Foco aprovado em csrf-focused-approved:3 unitários de transporte e27 integrações PostgreSQL/HTTP (13 AuthorizationServerIT,8 autenticação de clientes,6 persistência). Verificam CsrfFilter nas duas cadeias, emissão sem token CSRF, Origin/null/Fetch Metadata/Referer, cookies/query/form sem autenticação, status, ausência de sessões/CORS e cenários anteriores de invalidação/fail-closed. Revisão corrigiu uso inicial de HeaderBearerTokenResolver, que lê header bruto sem remover o esquema: adotado DefaultBearerTokenResolver nativo. Teste de preflight foi alinhado ao comportamento real OPTIONS200 sem permissões CORS, em vez de presumir4xx; nenhuma permissão foi relaxada.

Validação focada do cliente seguida de test-compile/test/clean verify sequenciais nos dois serviços, classpath e harness em execução sob monitoramento650MiB RAM/450MiB swap, JDK21, JVMs limitadas e temporários em disco. Nenhum push, Docker Build, Trivy ou Sonar local. M04.02 EM ANDAMENTO. Resultado final será registrado após execução.

### 2026-12-15 — Item 181: CSRF nativo, HTTP Basic e admissão servidor-servidor

Validação final própria: **604 testes**, zero falhas, erros ou ignorados. Cadastro:245 unitários+145 integrações; identidade:74 unitários+138 integrações; harness:2. Não somadas execuções focadas ou repetidas. JaCoCo cadastro:95.79% linhas/78.33% branches; identidade:96.11%/72.84%. RAM disponível mínima:1325MiB; swap livre mínima:6301MiB. Nenhuma interrupção por memória. Run49544899620/efce412 aprovou testes/Docker/Trivy e reprovou Sonar java:S4502; essa evidência foi reportada pelo mentor e a regra confirmada na API pública. Correção local não equivale à aprovação remota. M04.02 EM ANDAMENTO; sem push/M04.03.

#### Encerramento local da correção residual

Executados ./mvnw -B test-compile, ./mvnw -B test e ./mvnw -B clean verify sequencialmente em colaborador-service e identidade-service; classpath pelo maven-dependency-plugin3.10.0 e ./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify. Surefire/Failsafe e JaCoCo HTML/XML conferidos. Mantidos600 cenários anteriores, com quatro novos testes; contagem cadastral considera145 casos reais e summary Failsafe, não a declaração144 do XML agregado aninhado.

Actionlint, XML/YAML/JSON, bash -n/sh -n, Compose --no-interpolate, equivalência byte a byte dos schemas, links e sequência1–181 do roteiro e git diff --check aprovados. Sem alterações de dependências, migrations ou quality gates. Testes sob JDK21, JVMs limitadas, CPU2 e temporários em disco, com limiares650MiB RAM/450MiB swap. Recursos próprios encerrados, dados/processos de desenvolvimento preservados. Logs/evidências locais: /var/tmp/portal-bloco10/csrf-*.

PRONTO PARA PUSH após validação local. Nova análise Sonar, Docker Build, Trivy e aprovação remota ainda pendentes; não executados localmente. M04.02 EM ANDAMENTO, M04.03 não iniciada, nenhum push. Commit será informado no relatório final; confirmação do próprio hash no roteiro fica para o próximo incremento.

### 2026-12-15 — Item 182: Encerramento da comunicação autenticada entre serviços

Mentor confirmou604 testes:245+145 cadastro,74+138 identidade,2 distribuídos, zero falhas/erros/ignorados. M04.02 CONCLUÍDA; M04.03 EM ANDAMENTO, autorização restrita ao12A. Não equivale a execução individual dos commits anteriores. Persistem TLS, secrets, IAM/RBAC, rede, logs PostgreSQL, deployment e segurança geral das APIs. Sem push ou12B.

### 2026-12-15 — Item 183: Fundação do Resource Server e configuração JWKS

Implementado no12A; sem SecurityFilterChain de negócio, consulta de sessão nos filtros ou novas rotas. Validação focada no item186; CI deste incremento pendente.

### 2026-12-15 — Item 184: Validação criptográfica e claims de usuário

Implementado no12A; sem SecurityFilterChain de negócio, consulta de sessão nos filtros ou novas rotas. Validação focada no item186; CI deste incremento pendente.

### 2026-12-15 — Item 185: Roles, authorities e isolamento de tokens

Implementado no12A; sem SecurityFilterChain de negócio, consulta de sessão nos filtros ou novas rotas. Validação focada no item186; CI deste incremento pendente.

### 2026-12-15 — Item 186: Validação focada da fundação de segurança

Validação focada própria:50 testes distintos aprovados, zero falhas/erros/ignorados. Cadastro22 unitários (5 perfil JWT,4 JWKS,13 clienteHTTP) e2 integrações de contexto/ausência de rotas; identidade13 unitários (5 perfil,4 chaves,4 emissor) e13 integrações HTTP do Authorization Server. RAM disponível mínima2075MiB; swap livre mínima6900MiB. Compilação produtiva/testes dos dois serviços e compilação do harness aprovadas. Não executadas suítes completas nem harness distribuído, conforme limite do12A; obrigatórios ao encerrar M04.03.

### Bloco12A — ponto final e retomada

BLOCO12A CONCLUÍDO localmente. M04.03 EM ANDAMENTO. Próximo incremento planejado12B: integrar consulta autoritativa antes de disponibilizar qualquer API; não autorizado nesta execução. Nenhum push. A aprovação remota57538b2/604 testes refere-se ao baseline, não ao código novo.

No cadastro foram necessárias dependências diretas spring-security-oauth2-resource-server e spring-security-oauth2-jose7.1.3 gerenciadas pelo BOM; JOSE/Nimbus antes apareciam somente no classpath de teste/opcional, confirmado pela compilação. Nimbus efetivo10.9.1. Identidade já possuía dependências necessárias; sem atualização geral, starters de segurança HTTP ou biblioteca paralela.

Revisão detectou seleção automática de JwtAuthenticationConverter por tipo no configurer7.1.3: cadeia de serviço passou a fixar seu conversor de scopes, e o decoder recebe Qualifier explícito. Testes HTTP reais preservaram token/JWKS/validação interna, CSRF/marcador, scopes e invalidação; user JWT emitido realmente validou no novo bean e foi rejeitado pelo decoder de serviço, e vice-versa.

JWKS usa RestOperations/RestTemplate somente porque é a API exposta pelo Nimbus builder7.1.3; HTTP de aplicação continua RestClient/@HttpExchange. URI externa validada na mesma origem autorizada, TLS produtivo, conexão/leitura limitadas, redirects NEVER, nenhuma descoberta por claims. Código diagnóstico temporário foi removido. Uma falha inicial do teste de kid desconhecido foi confirmada como HttpTimeoutException na primeira resposta do WireMock (300ms): fixture usa margem2s e teste separado continua comprovando timeout200ms. Não houve ampliação de validade dos tokens ou timeouts produtivos.

Variáveis públicas JWT_USUARIO_EMISSOR/AUDIENCIA/JWKS_URI são obrigatórias no cadastro normal; profile bootstrap exclui configuração. application-test tem fixtures públicas; harness recebeu apenas as mesmas configurações públicas e foi compilado, sem execução distribuída. Após12B, conferir a jornada completa no encerramento da M04.03. Nenhuma configuração da chave privada foi transferida ao cadastro.

Relatórios/evidências próprias em /var/tmp/portal-bloco10/jwt12a-*. Comandos focados: test-compile test -Dtest=JwtUsuarioTest,JwtUsuarioJwksTest,ClienteIdentidadeTest no cadastro; test-compile test -Dtest=JwtUsuarioTest,ChavesAssinaturaTest,EmissorAccessTokenTest na identidade; test-compile failsafe:integration-test failsafe:verify -Dit.test=AuthorizationServerIT na identidade; duas seleções de métodos do ColaboradorServiceApplicationIT para contexto/rotas; test-compile do harness. Sem execução de suíte completa, Docker Build, Trivy ou Sonar locais.
Validação focada própria:50 testes distintos aprovados, zero falhas/erros/ignorados. Cadastro22 unitários (5 perfil JWT,4 JWKS,13 clienteHTTP) e2 integrações de contexto/ausência de rotas; identidade13 unitários (5 perfil,4 chaves,4 emissor) e13 integrações HTTP do Authorization Server. RAM disponível mínima2075MiB; swap livre mínima6900MiB. Compilação produtiva/testes dos dois serviços e compilação do harness aprovadas. Não executadas suítes completas nem harness distribuído, conforme limite do12A; obrigatórios ao encerrar M04.03.

### 2026-12-15 — Item 187: Composição da autenticação JWT e sessão autoritativa

Bloco12B autorizado: composição nativa implementada na identidade, sem novas rotas. Manager privado não participa da descoberta global de providers. Converter authoritiesUsuario também exige consulta. Testes próprios: test-compile e14 unitários focados aprovados; PostgreSQL real e HTTP OAuth2 existente:18 integrações aprovadas. Sem suíte completa nesta rodada; CI pendente. Limites de commits: composição local; composição remota e classificação após validação. Nenhuma dependência ou migration adicionada.

### 2026-12-15 — Item 188: Consulta local compartilhada e revogação confirmada

Cinco novas integrações compõem RSA/JWT reais e PostgreSQL: sessão/pessoa/papel, inatividade, restrição, quarentena, revisão de credencial, expiração e indisponibilidade real da tabela. Revogação em transação independente, com latches e confirmação por outra conexão, é rejeitada na consulta seguinte. Treze AuthorizationServerIT preservados, sem alteração de cadeias/CSRF. Autenticação não cria sessões nem renova prazos. M04.03 EM ANDAMENTO;12C não autorizado.

### 2026-12-15 — Item 189: Consulta remota autenticada no processo de autenticação

Composição remota implementada com os componentes existentes. Dois requests positivos reutilizam credencial OAuth2, mas consultam sessão duas vezes; mudança posterior para negativa rejeita a terceira autenticação. Claims verificadas são conferidas no HTTP; JWT inválido/expirado/de serviço não solicita token OAuth2 nem consulta sessão. Bean excluído do profile bootstrap; nenhum endpoint novo.

### 2026-12-15 — Item 190: Classificação segura das falhas de autenticação

Teste revelou que OAuth2ErrorResponseErrorHandler7.1.3 encaminha HTTP401 ao handler genérico e o client o encapsula como invalid_token_response. Correção usa códigos OAuth2 e tipos/status na cadeia de causas, descartando causas antes da fronteira de autenticação. Não lê body/mensagem nem altera transporte, retry ou protocolo. Quarenta unitários focados do cadastro aprovados após correção (primeira rodada:39 aprovados/1 falha; reexecução40/40). Mapeamento HTTP definitivo401/503 pertence ao12C.

### 2026-12-15 — Item 191: Validação da composição autoritativa e regressões

Bloco12B concluído localmente:83 testes distintos aprovados (cadastro40 unitários+2 integrações; identidade14 unitários+27 integrações), zero falhas/erros/ignorados nos relatórios finais. Inclui21 novos cenários e regressões; não somar ao baseline integrado604. Compilação produtiva/testes dos dois serviços e test-compile do harness aprovadas. Actionlint, XML/YAML/JSON, shell/workflow, Compose estático, equivalência dos schemas, links/numeração e diff-check aprovados. RAM disponível mínima1754MiB e swap livre mínima5616MiB; nenhum limiar violado. Sem novas dependências, migrations ou rotas. Suítes completas, execução distribuída e cobertura global atualizada não executadas nesta rodada, conforme autorização; obrigatórias no encerramento da M04.03. CI deste incremento pendente.12C não iniciado, sem push.

**Ponto de encerramento12B:** commit local da composição na identidade: `d6c7cf3`; `341cccd` — composição remota, classificação e consolidação. Nenhum trabalho pendente de12B. Próximo12C fora da autorização atual. ADR-027 permanece em implementação e M04.03 EM ANDAMENTO, sem aprovação remota deste incremento. Nenhum recurso de teste deve permanecer após encerramento; logs/relatórios locais em /var/tmp/portal-bloco10/jwt12b-* e target/{surefire,failsafe}-reports. Limite de utilização exato não acessível ao agente.

### 2026-12-15 — Item 192: Inventário das rotas e fechamento das cadeias HTTP

Bloco12C autorizado, limitado às cadeias HTTP, erros e validações focadas. Git inicial limpo em341cccd, quatro commits anteriores preservados. Inventário: somente POST/oauth2/token, GET/oauth2/jwks e POST/internal/v1/sessoes/validacao são rotas funcionais da identidade; health/probes GET existentes preservados nos dois serviços. Controllers cadastrais seguem fora do scan; autenticação pública, consulta própria e operações administrativas não habilitadas. Limites de commits: identidade; cadastro com Problem Details compartilhado; consolidação após validação.12D não autorizado.

### 2026-12-15 — Item 193: Resource Server HTTP e autenticação autoritativa na identidade

Cadeias da identidade implementadas com NullSecurityContextRepository/NullRequestCache/STATELESS; permissoesUsuario nega todos os negócios. Fixture@TestBean/TestComponent exclusivamente em testes permite exercitar o filtro real sem publicar controllers. Revisão detectou LogoutFilter e metadados protegidos nativos: login/Basic/logout desabilitados nas novas cadeias; GET/.well-known/** bloqueado antes do Resource Server. Testes iniciais:6 novos HTTP aprovados; duas expectativas históricas de AuthorizationServerIT (quantidade de cadeias e preflight) foram reforçadas para o novo fechamento. Revalidação ampliada em execução; resultado final será registrado no fechamento. Compilação inicial de fixture foi corrigida (imports/overload), sem alterar requisitos.

**Validação da identidade12C concluída:**14 unitários e37 integrações distintas aprovados (7 novos HTTP,13 Authorization Server,5 composição,9 credenciais e3 verificações de fundação/clientes), zero falhas/erros/ignorados no estado final. Uma seleção inicial usou nome inexistente de método; o cenário correto foi executado separadamente e aprovado, sem contabilizar teste não executado. Cadastro em validação.

### 2026-12-15 — Item 194: Resource Server HTTP no cadastro e reaproveitamento da integração

Cadastro validado com8 novas integrações HTTP e3 verificações de contexto. Apenas spring-security-config/web existentes foram promovidos de test para compilação/runtime, versões7.1.3 pelo BOM4.1.3; nenhuma biblioteca paralela ou migration. Sem novos endpoints produtivos; consulta própria e operações administrativas continuam bloqueadas. Erros de compilação de fixture (imports get/post de WireMock versus MockMvc) corrigidos antes da validação.

### 2026-12-15 — Item 195: SecurityContext stateless e isolamento de credenciais

Requisições concorrentes com identidades distintas não se misturam; chamadas consecutivas consultam novamente e rejeitam após revogação confirmada. Principal/roles não são sobrescritos por headers. Não há persistência em HttpSession ou criação indevida de cookies; sessão HTTP forjada não autentica. Garantia não cancela retroativamente operações já autorizadas.

### 2026-12-15 — Item 196: Erros de segurança HTTP e representação Problem Details

Problem Details com type/title/status/detail/instance/codigo e trace válido quando disponível; no-store e mensagens genéricas sem JWT, secrets, SQL ou detalhes de bloqueio.503 comprovado com falha real da tabela local, erros HTTP internos, contrato malformado, timeout, obtenção de token e circuito real aberto.46 slices cadastrais,18 testes do advice e2 de infraestrutura MVC preservados.

### 2026-12-15 — Item 197: CSRF nativo e testes das fronteiras HTTP

Quinze novos casos HTTP (7 identidade,8 cadastro), com RSA real, PostgreSQL/Testcontainers e WireMock para integração remota. Nova cadeia fecha endpoints desconhecidos com401/403 em lugar do404 anterior; expectativas históricas foram reforçadas sem remover cenários. Primeiro teste remoto revelou circuito aberto por falhas de método anterior: fixture reinicia estado real entre métodos, mantendo parâmetros produtivos. Caso dedicado comprova circuito aberto retornando503 sem chamada remota; nenhum limiar de segurança/resiliência foi reduzido.

### 2026-12-15 — Item 198: Consolidação e validação focada do Bloco12C

Bloco12C CONCLUÍDO localmente.168 testes distintos aprovados, zero falhas/erros/ignorados: cadastro106 unitários/slices+11 integrações; identidade14 unitários+37 integrações. Não somar focados/repetidos ao baseline integrado604. Compilação dos dois serviços e do harness aprovadas. RAM disponível mínima1312MiB, swap livre mínima5356MiB, sem violação dos limiares. Actionlint, XML/YAML/JSON, shell, Compose estático, schemas Kafka, links/numeração e diff-check aprovados. Suítes completas/harness distribuído não executados nesta rodada, conforme autorização; obrigatórios no encerramento da M04.03. Nenhum Docker Build/Trivy/Sonar local, push ou avanço para12D.

**Encerramento12C:** identidade em23d1e7d, cadastro/erros/documentação no commit do incremento corrente (hash a confirmar no próximo). Zero pendência técnica identificada dentro do12C; nenhum processo/container de teste remanescente na conferência final. Limite de utilização exato não acessível. M04.03 EM ANDAMENTO, ADR-027 em implementação, CI destes commits pendente. Não executar12D sem nova autorização e não realizar push.


### 2026-12-16 — Item 199: correção residual de correlação HTTP após Resource Server

PR#1, branch develop/m04-03 sincronizada com20b67d1 (seis commits acima de main). Run49804136347/job153443656435:265 unitários e154 integrações executados,416 aprovados e3 falhas na CorrelatedLoggingIT;401 em vez de500 porque o Bearer fictício era barrado antes das fixtures MVC. Identidade, harness, Docker, Trivy e Sonar não executados. Corrigida somente a fixture em src/test: JWT RS256 descartável, JWKS e contrato OAuth2/sessão via WireMock e política de autorização de teste restrita às rotas/métodos das fixtures, exigindo JwtAuthenticationToken autenticado. Preservadas as assertions originais de trace, W3C, erros e resposta comprometida; ampliada privacidade para credenciais efetivas e acrescentado cenário401/403 de isolamento. Sem alterações produtivas, dependências, migrations ou gates. Implementação remota autorizada; compilação e execução dependem do CI, não executadas localmente. M04.03 em andamento; não fazer merge antes de12D/12E/12F e validação integral.


### 2026-12-16 — Itens 200–201: refatoração 12C.1 e builds

CI do commit ca7a567 confirmou a correção do item199:656 testes, zero falhas/erros/ignorados; CorrelatedLoggingIT4/4. Run49810145824 tentativa1 falhou no download do Maven em Docker; reexecução sem mudanças passou ambas as imagens e Trivy, mas Sonar FAILED (job153475584986, SCM ca7a567). Usuário apresentou medida17,0% de duplicação nova,228 linhas,11 blocos. Autorizou correção arquitetural. Biblioteca `portal-security-common` centraliza classes técnicas, adaptadores e contratos de erro locais mantidos. Builds Maven, Docker, agregador e cobertura ajustados. Sem novo serviço, mudança de banco, remoção de testes, alteração do gate ou liberação de negócios. Revisão estática remota; compilação/CI da refatoração pendentes. Merge bloqueado até critérios M04.03; 12D/12E/12F pendentes. Ver ADR-027 revisado.


### 2026-12-16 — Aprovação 12C.1 e implementação 12D

413699b5e02226d9f2131a94f86b7c3686ee3197/run49821197051/job153503737611:656 testes (265+155 cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; biblioteca comum compilada, JaCoCo consolidou nove classes, Docker dos dois serviços, Trivy e Sonar Quality Gate PASSED. Evidência conferida diretamente pelo mentor nos logs. Percentual exato de duplicação após refatoração não consultado.

12D implementa `@EnableMethodSecurity` e `@PreAuthorize` na fronteira `AdministracaoCadastral`, única entrada usada pelos três controllers administrativos preparados. A fachada exige GERENTE autenticado; os comandos de cadastro conferem ator do contexto idempotente com a identidade do SecurityContext. Serviços transacionais internos, bootstrap e Outbox continuam sem dependência de usuário HTTP. A política candidata `PoliticaAdministrativa` usa matchers de método/path e autorização nativa por role, limitando-se aos onze handlers existentes (cinco de setor, três de colaborador e três de gerente). Não liberar mutações de pessoa, consulta própria ou saga. Em conformidade com M05.01/M05.02, controllers permanecem fora do scan produtivo e a política produtiva continua deny-all. A política candidata e os handlers são exercitados por importação explícita/TestBean exclusivamente em testes, com autenticação real e PostgreSQL; a ativação será controlada na M05. Não há flag produtiva de bypass. AccessDeniedException na fronteira MVC mapeia403 sanitizado. Sem alteração de contrato, dependências, migrations ou gates.

Novos quatro métodos de integração em AdministracaoCadastralIT, incluindo matriz completa, persistência/idempotência/Outbox, segregação de papel, revogação sem mutação e chamada direta ao proxy. Acrescentado caso403 ao teste de erros MVC. Testes existentes preservados. Autorização remota do usuário recebida; commit lógico com código, testes e docs. Revisão de fonte realizada; Maven/CI do novo estado não executados pelo mentor localmente. M04.03 permanece EM ANDAMENTO;12E/12F pendentes. Sem merge.


### 2026-12-16 — Item 204: correção de compilação 12D

Run49869624119/job153676020067 do commit1f244be: biblioteca comum e schemas aprovados; compilação do colaborador interrompida em PoliticaAdministrativa.java:26 por acesso privado a Builder.AuthorizedUrl.access. Testes do novo commit e gates seguintes não executados. Conferido o fonte oficial da versão efetiva Spring Security7.1.3 (https://github.com/spring-projects/spring-security/blob/7.1.3/web/src/main/java/org/springframework/security/web/access/intercept/RequestMatcherDelegatingAuthorizationManager.java): denyAll() é público e delega à mesma decisão negativa. Corrigida chamada para builder.anyRequest().denyAll() e removido import não utilizado. Sem alteração de política, testes, dependências ou gates. Revisão estática realizada; compilação prévia local indisponível (Maven/dependências ausentes e sem acesso ao Maven Central neste ambiente). Validação integral pendente no novo CI.


### 2026-12-16 — Aprovação 12D e implementação 12E

0535c9b5aecf5dd59f2292dfa894035b085fd96c/run49871522096/job153682718783:661 testes (266 unitários+159 integrações cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; quatro casos AdministracaoCadastralIT aprovados; biblioteca comum, JaCoCo consolidado, ambos Docker, Trivy e Sonar Quality Gate PASSED. Logs conferidos pelo mentor.

12E prepara GET /api/v1/pessoas/me exclusivamente para os papéis GERENTE e COLABORADOR. ConsultaPropria.consultar() não recebe identificador e exige JWT Authentication no SecurityContext via Method Security; usa sub canônico validado pelo provider e authority de papel, com busca existente por UUID e papel. Ausência ou divergência de papel local404; cadastro local inativo403 mesmo se resposta remota positiva. A consulta não muda estado nem guarda cache; Bearer inválido/sessão negativa401, indisponibilidade503 pela cadeia existente. MeusDadosResponse contém somente os campos funcionais de PessoaResponse, sem entidade/credenciais. Controller rejeita parâmetros, ignora headers de ator/papel, retorna no-store e ETag forte. Allowlist candidata inclui somente GET exato, mantém denyAll para operações futuras. Controller e política candidata continuam ativados apenas nos testes, sem publicação produtiva até M05.02. OpenAPI normativo e geração independente agora verificam doze operações, sem parâmetros na consulta própria. Sem mudanças de dependências, banco, CI ou gates.

Três novos métodos em AdministracaoCadastralIT: dois colaboradores distintos e um gerente, spoof de headers e query, acesso alheio/existente ou inexistente, token ausente/inválido, papel divergente, sessão revogada, cadastro inativo e chamada direta sem JWT. Mantidos testes anteriores; regressão de /me do12D evolui de403 para404 na política candidata quando o titular não existe. Contexto normal continua negando e não registra handlers. Revisão estática e assinatura pública hasAnyRole conferidas na fonte7.1.3; não houve compilação local. CI pendente, M04.03 EM ANDAMENTO, 12F pendente, sem merge.


### 2026-12-16 — Aprovação 12E e implementação 12F

fa8ffe8104113614d11e0fd33778855ca97941f6/run49875682756/job153697535801:664 testes (266 unitários+162 integrações cadastro,84+150 identidade,2 distribuídos), zero falhas/erros/ignorados; biblioteca comum, JaCoCo consolidado, Docker dos dois serviços, Trivy e Sonar Quality Gate PASSED. Logs conferidos diretamente pelo mentor.

12F amplia a jornada distribuída de bootstrap existente, preservando as duas execuções do harness e todas as assertions anteriores. AtivacaoFixture entrega access JWT emitido pelo núcleo real após ativação, autenticação e registro do cliente OAuth2, por arquivo efêmero 0600 em diretório 0700 do harness, sem imprimir token. ComunicacaoInternaFixture inicializa o cadastro em modo servlet, loopback e porta aleatória, sem registrar handlers de negócio; usa o provider real com JWKS da identidade, Client Credentials e sessão PostgreSQL autoritativa. Confere principal e titularidade pelo proxy real ConsultaPropria sob contexto de segurança de teste explicitamente limpo. Requisições HTTP reais nos dois serviços comprovam401 para Bearer ausente/inválido,403 para JWT válido enquanto negócios estão fechados e401 para o mesmo JWT após revogação commitada. Cadastro retorna503 quando cliente de serviço está bloqueado; verificações diretas existentes de indisponibilidade, reinício e recuperação permanecem. O harness confere marcador de sucesso, permissões do arquivo e ausência do JWT nos logs, e remove diretório temporário no finally. Sem novos endpoints, dependências, migrations, mudanças de gates ou aumento de processos concorrentes. A jornada HTTP completa de APIs publicadas permanece para M04.05/M04.06/M05. A compilação e execução deste incremento ainda dependem do CI; não houve compilação local.

Critérios revisados: perfil JWT e separação usuário/serviço (12A), consulta autoritativa local/remota (12B), cadeias stateless e erros fail closed (12C), biblioteca e cobertura (12C.1), RBAC e Method Security (12D), titularidade e OpenAPI de doze operações preparadas (12E); todos aprovados no baseline acima. A nova jornada12F deve passar no CI integral antes de declarar M04.03 concluída. PR#1 continua draft, main preservada; autorização de merge registrada na conversa. Não iniciar Gateway ainda.


### 2026-12-16 — Aprovação integral da M04.03

e88d07677b9661527a2cf476b9b9b7aadcdaeda4, run49880884056/job153715848594 SUCCESS: 664 testes (266+162 cadastro,84+150 identidade,2 harness), zero falhas/erros/ignorados; biblioteca comum, JaCoCo, Docker Build, Trivy e Sonar PASSED; Sonar PR#1:89,6% cobertura e 0% duplicação em código novo. Critérios 12A–12F aprovados; rotas de negócio permanecem fechadas. Revisão remota de escopo e evidências; sem nova execução local. Merge ainda pendente. Usuário autorizou o restante da M04 com commits por responsabilidade, sem flexibilização de gates.


### 2026-12-16 — M04.03 integrada e início da M04.04/13A

PR#1 integrado por merge commit 6b36d199df600707de0325dd1d93a913f3049105; CI pós-merge run49938452533 SUCCESS. Histórico individual preservado. Criado api-gateway independente, Java21/Boot4.1.3/Cloud2025.1.5, Gateway WebFlux5.0.5. Sem rotas ou discovery automático; Actuator somente health, loopback por padrão; sem confiar em forwarded headers. Testes de contexto reativo, health e ausência de endpoints, Docker não root e inclusão obrigatória no CI/JaCoCo/Sonar/Trivy. Wrapper existente reutilizado sem duplicação. Sem integração Compose nesta etapa; sem endpoints públicos ou segurança completa. Revisão estática; compilação e gates pendentes. Autorização para todo restante M04 preservada, commits por responsabilidade.


### 2026-12-16 — 13A: correção da cobertura do ponto de entrada

Run49942638797/job153934326228:667 testes (428 cadastro,234 identidade,3 gateway,2 harness), zero falhas/erros/ignorados; Docker das três aplicações, Trivy e relatórios JaCoCo aprovados. Sonar FAILED exclusivamente por 33,3% de cobertura no código novo (mínimo80%). Única classe produtiva nova GatewayApplication: teste de contexto padrão não executa main. Alterado SpringBootTest para useMainMethod=ALWAYS, exercitando o ponto de entrada real durante os mesmos testes HTTP; nenhuma exclusão, redução de gate ou alteração produtiva. Aprovação pendente no novo CI.


### 2026-12-17 — 13A aprovado; 13B roteamento candidato

03d7ca3/run49945260226/job153947986643 SUCCESS (reexecução após HTTP429 Maven Central):667 testes, zero falhas/erros/ignorados, Docker/Trivy/JaCoCo/Sonar aprovados; 100% cobertura e 0% duplicação novas; Sonar reportou 13 riscos novos de dependências, sem reprovação do gate, a acompanhar.

13B define catálogo Java DSL com seis rotas agrupando 19 operações contratuais (sete identidade M04.05, doze cadastro M05). Método nativo e regex ancorada por matches() no raw path; UUID canônico sintático, sem wildcard amplo, rewrite, retry, discovery ou destino fornecido pelo cliente. Registro somente em @TestConfiguration, com destinos HTTP efêmeros locais Reactor Netty; verifica encaminhamento, método/path/query/corpo, caminhos internos/futuros/variantes negados sem contato com destinos. Contexto normal permanece sem rotas. Destinos externos validados/TLS e registro efetivo serão tratados antes da publicação; não há flag de bypass. Revisão estática das APIs 5.0.5; execução local indisponível, CI pendente.


### 2026-12-17 — 13B: correção de vulnerabilidade na base Ubuntu

Run50049146570/job154290771846:671 testes (428 cadastro,234 identidade,7 gateway,2 harness), zero falhas/erros/ignorados; builds e imagens aprovados. Trivy FAILED: artifact17115172616 confirma exclusivamente CVE-2026-150246 HIGH em login/passwd 1:4.13+dfsg1-4ubuntu3.2 das três imagens Ubuntu24.04; JARs, POMs, secrets e misconfig sem apontamentos HIGH/CRITICAL. Sonar não executado. USN-9867-1 (https://ubuntu.com/security/notices/USN-9867-1,16/12/2026) confirma correção noble em 1:4.13+dfsg1-4ubuntu3.4. Atualização seletiva nos dois estágios dos três Dockerfiles usando repositório Ubuntu oficial, verificação dpkg >= versão corrigida e falha fechada se indisponível. Mantidos digests, correção glibc, usuário não root e gates; sem mudanças Java ou exclusões. Validação Docker/Trivy/Sonar pendente.
