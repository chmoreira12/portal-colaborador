# Portal do Colaborador — Progresso e continuidade

**Versão-alvo:** 1.0  
**Última atualização:** 2026-12-08\
**Repositório:** https://github.com/chmoreira12/portal-colaborador  
**Branch de referência:** `main`  
**Último commit com revisão remota confirmada pelo mentor (confirmação reportada pelo usuário):** `ab13740890689ce38d56d1e1b03a1f66dd65211f` — `docs: establish chronological technical review guide`. Sem nova consulta remota pelo Codex nesta sessão.

## 1. Estado atual e próxima ação

| Item | Estado |
|---|---|
| Marco atual | M01 — Fundação técnica e CI inicial |
| Última tarefa concluída e versionada | M01.04 concluída e revisada em `a7d4414`, conforme confirmação do usuário |
| Tarefa atual | M01.05 EM ANDAMENTO — somente Dockerfile multi-stage do colaborador-service |
| Próxima tarefa | Revisar/versionar Dockerfile validado; próxima implementação independente exige autorização |
| Desenvolvimento de código | Dockerfile e .dockerignore validados; somente documentação adicional alterada |
| Testes, CI/CD e deploy | Maven verify aprovado: 32 testes; build/runtime Docker AMD64 aprovados; CI/CD e deploy pendentes |
| Impedimento atual | Nenhum impedimento técnico; revisão/versionamento pendentes e execução ARM64 não validada |

### Próxima ação concreta — M01.05 / Dockerfile multi-stage

- M01.03 encerrada: PostgreSQL, Kafka/tópicos, Redis e Mailpit locais implementados e validados nos registros anteriores; Mailpit versionado em `bbd18d5`. Não foram repetidas validações desses serviços.
- Profiles `dev`, `staging`, `prod` e `test` versionados em `cb0fef4`; `application.yml` comum preservado, sem ativar `dev` por padrão. Flyway habilitado em dev/test e desabilitado no runtime staging/prod para migração por Job.
- DataSource dev versionado em `0445c30`; validações de startup/health com `colaborador_user` preservadas sem repetição. Staging/prod continuam exigindo conexão inteiramente externa.
- HikariCP versionado em `0e10e5f`; parâmetros e obtenção de conexão após devolução preservados.
- Flyway/Hibernate consolidados e versionados em `052d04a`; configurações de segurança, profiles e quatro testes anteriores preservados.
- UTC concluído e versionado em `ded73bb`; convenções temporais preservadas; os sete testes foram novamente executados no build desta refatoração.
- Roteiro incorporado em `ab13740`, com revisão remota já confirmada pelo mentor conforme reportado pelo usuário nesta instrução. AGENTS exige atualização cronológica a cada implementação concluída.
- Estratégia UUID versionada em `4809e25`, revisada conforme confirmação do usuário; item 26 do roteiro atualizado com esse hash. Mapeamento e testes de persistência ficam para M02.
- Tratamento global de exceções MVC implementado com ProblemDetail, mensagens públicas sanitizadas, status/headers preservados, negociação de conteúdo e proteção a respostas comprometidas; 18 testes MVC e sete integrados aprovados. Versionado em `54b33c2`, confirmado no Git local; item 27 atualizado com esse hash. Nesta entrega, removidos detalhamento individual e negociação manual; item 28 registra a simplificação.
- Simplificação concluída/versionada em `7216f02`; logs correlacionáveis concluídos/versionados em `eb98075`, com revisão confirmada pelo usuário. Instrumentação HTTP real, MDC, ECS/UTC e exportadores externos desabilitados preservados. Roteiro confirma eb98075 no item 29.
- Última etapa da M01.04: descoberta Actuator desabilitada, HTTP somente health sem detalhes/componentes e JMX excluído. Quatro testes de Actuator acrescentados ao contexto existente; item 30 do roteiro registra a entrega. Usuário confirmou preservação das probes e groups nativos; testes aprovados com lista sem ordem e apenas campos públicos, incluindo as duas probes. M01.04 concluída e revisada em `a7d4414`, confirmado no Git local e pelo usuário. Migrações reais de domínio e persistência UUID ficam na M02. M01.05 autorizada somente para Dockerfile: construção, runtime não root e validação com PostgreSQL existente, sem CI/scanners/deploy.

O usuário mantém controle da execução, commits e pushes. Nenhuma autorização automática para executar Codex, alterar diretamente o GitHub ou provisionar recursos decorre deste registro.

## 2. Inventário documental

| Documento | Estado nesta revisão |
|---|---|
| `AGENTS.md` | Diretrizes de simplicidade versionadas em 7216f02; inalterado nesta entrega |
| `01-VISAO-GERAL.md` | Versionado; escopo e finalidade |
| `02-REQUISITOS.md` | Versionado; RF-001 a RF-021 |
| `03-ARQUITETURA.md` | Estratégia UUID versionada em `4809e25` (§6.3) |
| `04-SEGURANCA.md` | Versionado; mecanismos de segurança e consistência |
| `05-CONTRATOS.md` | Correlação real opcional e logs seguros documentados nas seções 2.1/2.2 |
| `06-TESTES.md` | Versionado; estratégia e critérios de qualidade |
| `07-ROADMAP.md` | Versionado; marcos M00 a M12 |
| `08-PROGRESSO.md` | a7d4414 confirma M01.04; início local da M01.05/Dockerfile |
| `09-OPERACAO.md` | Versionado em `7c53158` |
| `10-ROTEIRO.md` | Item 30 confirmado em a7d4414; item 31 de Dockerfile acrescentado localmente |
| `docs/adr/` | 13 ADRs e índice versionados em `4febb55` |
| `docs/contracts/` | OpenAPI e JSON Schema executáveis a versionar nos incrementos aplicáveis |

A existência dos documentos não comprova a execução das respectivas funcionalidades. Em M00.05, foram verificadas a árvore remota completa, as decisões normativas e os ADRs em `4febb55`, bem como a correspondência com a saída dos comandos Git locais fornecida pelo usuário. Os ajustes editoriais desta entrega não alteram decisões arquiteturais.

## 3. Estado verificável de implementação

Em M00.02 (2026-11-28), os caminhos esperados de build retornaram HTTP 404. Em M00.05 (2026-11-29), a árvore remota recursiva de `4febb55` foi consultada integralmente (sem truncamento) e comparada com `git ls-files` fornecido pelo usuário. Ambos apresentam os mesmos 25 arquivos versionados: `.gitignore`, AGENTS, nove documentos numerados, treze ADRs e seu índice. Não existe código de aplicação versionado nesse snapshot.

| Componente / arquivo esperado | Estado |
|---|---|
| `colaborador-service/pom.xml` | Build independente; starter OpenTelemetry e suporte de testes versionados em eb98075; POM inalterado nesta entrega |
| `identidade-service/pom.xml` | Ausente; projeto backend a iniciar |
| `api-gateway/pom.xml` | Ausente; Gateway a iniciar |
| `frontend/package.json` | Ausente; SPA a iniciar |
| `compose.yml` | Infraestrutura local completa até Mailpit em `bbd18d5`; inalterado nesta entrega |
| `infrastructure/docker/kafka/init/01-create-topics.sh` | Concluído e versionado em `b965388`; criação idempotente validada |
| `.env.example` | Placeholders Redis versionados em `fe36cc9`; inalterado nesta entrega |
| `infrastructure/docker/postgres/init/01-create-databases.sh` | Versionado em `956caa6`; validações históricas registradas na seção 7 |
| `README.md` | Build Docker, configuração externa e limites da validação documentados localmente |
| `docs/08-PROGRESSO.md` | Registro de a7d4414 e Dockerfile M01.05 |
| `colaborador-service/Dockerfile` | Criado e validado localmente; build JDK e runtime JRE não root |
| `colaborador-service/.dockerignore` | Criado localmente; exclui artefatos, metadados e configurações sensíveis |
| `colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java` | Logs seguros e traceId real versionados em eb98075; inalterado nesta entrega |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandlerTest.java` | Simplificação em 7216f02; 18 testes preservados integralmente nesta entrega |
| `colaborador-service/src/main/resources/application*.yml` | Versionados em a7d4414; inalterados nesta entrega |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/CorrelatedLoggingIT.java` | Versionado em eb98075; três testes preservados integralmente |
| `colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java` | Sete testes anteriores preservados; MockMvc nativo e quatro testes Actuator no mesmo contexto |
| `colaborador-service/src/test/resources/application-test.yml` | Versionado em `cb0fef4`, somente no classpath de testes; inalterado nesta entrega |
| `docs/09-OPERACAO.md` | Versionado (`7c53158`) |

Não há evidência de implementação ou execução dos RF-001 a RF-021 nesta revisão. Todos permanecem pendentes de implementação e aceite. Versões-base selecionadas em M01.01 (seção 5.1) e fixadas no build local de M01.02. Não há migrações de negócio, contratos executáveis, credenciais reais, resultados de cobertura ou deploy confirmados. A persistência do PostgreSQL local após remoção e recriação do contêiner foi confirmada pelo usuário; o Codex não repetiu essa validação. Os resultados locais de build e integração de M01.02 constam no registro desta tarefa abaixo. O usuário confirmou HEAD local `e04f574` e árvore de trabalho limpa no início de M01.01. Arquivos ignorados não foram inspecionados.

## 4. Controle dos marcos

Estados: **PENDENTE**, **EM ANDAMENTO**, **BLOQUEADO**, **CONCLUÍDO**. Conclusão exige evidência e critérios do roadmap e de `06-TESTES.md`. Uma tarefa parcialmente implementada permanece em andamento; não confundir planejamento com entrega.

| Marco | Entrega | Estado |
|---|---|---|
| M00 | Base documental e prontidão | CONCLUÍDO — fechamento confirmado em `e04f574` |
| M01 | Fundação técnica e CI inicial | EM ANDAMENTO |
| M02 | Núcleo cadastral, setores, pessoas e Outbox | PENDENTE |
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
| M01.05 | EM ANDAMENTO | Dockerfile multi-stage validado, revisão/versionamento pendentes; JaCoCo/CI/scanners não implementados |

Demonstrações D1 a D5 do roadmap: todas pendentes. Nenhum percentual de código concluído é atribuído sem evidência.

## 5. Decisões vigentes e pontos de atenção

Esta seção é um índice para retomada, não uma nova especificação. Em caso de dúvida, consultar documentos normativos completos. Consultar também o [índice dos ADRs](adr/README.md) para justificativas e alternativas.

| Assunto | Fonte oficial |
|---|---|
| Escopo de setores, pessoas e identidade; apenas GERENTE e COLABORADOR | `01-VISAO-GERAL.md`, `02-REQUISITOS.md` |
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

## 8. Protocolo de retomada e atualização

Em cada nova sessão:

1. Ler `AGENTS.md` e este arquivo. Verificar branch, HEAD, estado do Git e histórico recente. Se acesso remoto, pedir ao usuário somente as informações locais necessárias; não presumir árvore de trabalho limpa.
2. Ler a tarefa atual no roadmap e os requisitos, arquitetura, segurança, contratos, testes, operação e ADRs pertinentes. Verificar o código existente e os resultados reais.
3. Confirmar divergências e pendências; selecionar uma tarefa, definir escopo e critério de conclusão. O mentor decide arquitetura ordinária dentro do escopo; mudanças relevantes de negócio/custo e execução externa exigem autorização aplicável.
4. Explicar objetivamente a implementação e preparar uma instrução delimitada para o Codex, ferramenta principal de implementação. O usuário autoriza a etapa; não iniciar a próxima implementação independente por inferência.
5. Revisar os pontos relevantes do código e priorizar testes unitários/integração e validações manuais essenciais. Aproveitar evidências existentes, identificar confirmações do usuário como reportadas e registrar falhas e limitações, sem repetição desnecessária.
6. Atualizar este documento no mesmo incremento, junto aos demais documentos afetados, e registrar obrigatoriamente cada implementação concluída em `10-ROTEIRO.md`, em sequência cronológica. Revisar diff, orientar Conventional Commit em inglês e push pelo usuário. Confirmar o commit quando solicitado.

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
