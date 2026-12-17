# Portal do Colaborador — Roteiro de revisão

**Objetivo:** revisar o projeto na mesma ordem em que foi construído, entendendo o que fizemos, por que escolhemos cada solução e onde estudar sua implementação.

**Base histórica original:** branch `main`, commit `ded73bb`, de 07/12/2026. As datas abaixo são as dos commits em UTC. Leia os itens na ordem numérica. Os itens de planejamento registram decisões, não funcionalidades já implementadas. Os detalhes operacionais e as evidências ficam no [08-PROGRESSO.md](08-PROGRESSO.md).

**Última revisão de rastreabilidade:** 12/12/2026, após a aprovação integrada de `9bfcab5`. Mentor confirmou correspondência dos 72 itens anteriores com as implementações; a base original não representa o HEAD atual. Referências e continuações abaixo não apagam problemas/validações pendentes no momento de cada registro.

## Índice de conceitos implementados

Referências transversais; os registros individuais continuam na ordem cronológica.

| Conceitos | Onde revisar |
|---|---|
| Persistence Context; Dirty Checking | [atualizar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/service/PessoaService.java), [atualizar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorService.java) |
| Optimistic Locking; Pessimistic Locking; SELECT FOR UPDATE | [@Version](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/entity/Pessoa.java), [findByIdAndPapelForUpdate](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/repository/PessoaRepository.java), [findByIdForUpdate](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/repository/SetorRepository.java) |
| INSERT ON CONFLICT DO NOTHING; READ_COMMITTED | [reservar/validarIsolamento](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/idempotencia/IdempotenciaRepository.java), [ComandosCadastrais.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/application/ComandosCadastrais.java) |
| SHA-256; Canonicalização | [hash/ordenar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/idempotencia/EntradaCanonica.java), [EntradaCanonicaTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/idempotencia/EntradaCanonicaTest.java) |
| JSONB; Transactional Outbox; Propagation.MANDATORY | [V3__criar_outbox.sql](../colaborador-service/src/main/resources/db/migration/V3__criar_outbox.sql), [registrarCadastro](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/RegistroOutbox.java) |
| Idempotência; Atomicidade e rollback | [executar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/idempotencia/IdempotenciaComandos.java), [V4__criar_idempotencia.sql](../colaborador-service/src/main/resources/db/migration/V4__criar_idempotencia.sql), [AtomicidadeComandos/OutboxPersistence](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java) |

## M00 — Planejamento e arquitetura

### 01. Organização inicial e versionamento — 20/11/2026

- **Revisar:** Git, GitHub, `.gitignore` e instruções permanentes para o Codex (`AGENTS.md`).
- **Por quê:** manter o desenvolvimento rastreável, evitar versionar arquivos locais e preservar as regras do projeto entre sessões.
- **Onde:** [AGENTS.md](../AGENTS.md), [.gitignore](../.gitignore). Commit `851e319`.

### 02. Visão geral do projeto — 20/11/2026

- **Revisar:** problema de negócio, objetivo da plataforma, escopo inicial e papéis de gerente e colaborador.
- **Por quê:** entender o problema antes de escolher soluções técnicas e evitar funcionalidades fora do escopo.
- **Onde:** [01-VISAO-GERAL.md](01-VISAO-GERAL.md). Commit `ab35fe9`.

### 03. Requisitos funcionais — 23/11/2026

- **Revisar:** RF-001 a RF-021, regras de negócio, permissões, unicidade cadastral, inativação lógica e critérios de aceite.
- **Por quê:** definir o comportamento esperado e orientar a implementação e os testes.
- **Onde:** [02-REQUISITOS.md](02-REQUISITOS.md). Commits `6188458` e `2e69782` (padronização do nome do arquivo).

### 04. Arquitetura do sistema — 24/11/2026

- **Revisar:** microsserviços, monorepo, responsabilidades de cadastro e identidade, API Gateway, arquitetura em camadas, package by feature, banco por serviço, REST e mensageria; Transactional Outbox, Inbox e resiliência.
- **Por quê:** separar responsabilidades e dados, reduzir acoplamento e preparar a evolução independente dos serviços.
- **Onde:** [03-ARQUITETURA.md](03-ARQUITETURA.md). Commit `9fe5ff2`.

### 05. Arquitetura de segurança — 28/11/2026

- **Revisar:** autenticação e autorização, Spring Security, JWT RS256, sessões revogáveis, refresh token rotativo, BCrypt, OAuth2 Client Credentials, CSRF, fail closed, saga e proteção do último gerente.
- **Por quê:** proteger credenciais e dados pessoais, permitir revogação de acesso e manter decisões de segurança consistentes entre serviços.
- **Onde:** [04-SEGURANCA.md](04-SEGURANCA.md). Commit `c8dcb21`.

### 06. Alinhamento da stack e do fluxo de desenvolvimento — 28/11/2026

- **Revisar:** Angular e Nginx, Redis para cache e rate limiting, infraestrutura AWS, Docker/Kubernetes e regras de trabalho dos agentes.
- **Por quê:** prever uma entrega full stack reproduzível e uma infraestrutura coerente com segurança, operação e necessidades do negócio.
- **Onde:** [03-ARQUITETURA.md](03-ARQUITETURA.md), [AGENTS.md](../AGENTS.md). Commits `d6ee417` e `8c5bcc0`.

### 07. Contratos de integração — 28/11/2026

- **Revisar:** REST versionado, DTOs, status HTTP, Problem Details, paginação, UUID, ETag/If-Match, idempotência, contratos HTTP internos e eventos Kafka versionados.
- **Por quê:** estabelecer interfaces previsíveis entre clientes e serviços e reduzir incompatibilidades na evolução do sistema.
- **Onde:** [05-CONTRATOS.md](05-CONTRATOS.md). Commit `686cd6c`.

### 08. Estratégia de testes e qualidade — 28/11/2026

- **Revisar:** testes unitários, de integração, de contrato e E2E; JUnit, Mockito, AssertJ, Testcontainers; ferramentas e quality gates planejados, incluindo JaCoCo, SonarQube Cloud e Trivy.
- **Por quê:** verificar comportamento real, detectar regressões e estabelecer critérios de qualidade antes de liberar entregas.
- **Onde:** [06-TESTES.md](06-TESTES.md). Commit `1c9a728`.

### 09. Roadmap e controle do progresso — 28/11/2026

- **Revisar:** marcos M00 a M12, dependências entre etapas, critérios de conclusão, pontos de demonstração e registro de evidências.
- **Por quê:** construir de maneira incremental e retomar o projeto sem depender exclusivamente das conversas.
- **Onde:** [07-ROADMAP.md](07-ROADMAP.md), [08-PROGRESSO.md](08-PROGRESSO.md). Commits `986996e` e `36fc905`.

### 10. Infraestrutura e operação — 28/11/2026

- **Revisar:** ambientes, Docker Compose, Kubernetes/Helm, Terraform, CI/CD, AWS (EKS, ECR, RDS, MSK, ElastiCache, SES), gestão de segredos, observabilidade, backup e rollback.
- **Por quê:** planejar a operação e a entrega em produção com isolamento, controle de custos e recuperação de falhas.
- **Onde:** [09-OPERACAO.md](09-OPERACAO.md). Commit `7c53158`.

### 11. ADRs e revisão de prontidão — 29–30/11/2026

- **Revisar:** os 13 Architecture Decision Records, suas alternativas, justificativas e consequências; conferência da coerência documental antes de iniciar o código.
- **Por quê:** compreender as escolhas arquiteturais e evitar alterações sem analisar seus impactos.
- **Onde:** [Índice dos ADRs](adr/README.md), [08-PROGRESSO.md](08-PROGRESSO.md). Commits `4febb55` e `e04f574`.

## M01 — Fundação técnica

### 12. Ambiente de desenvolvimento e versões — 30/11/2026

- **Revisar:** JDK 21 LTS, JAVA_HOME, PATH, Git, Docker/Compose, Maven 3.9.12, compatibilidade da stack e gerenciamento de versões por parent/BOM. Spring Boot 4.1.3 adotado; Spring Cloud 2025.1.5 planejado, ainda sem dependência.
- **Por quê:** garantir compatibilidade, estabilidade e builds reproduzíveis sem depender de versões globais diferentes.
- **Onde:** [08-PROGRESSO.md, seções 5.1 e 6](08-PROGRESSO.md), [ADR-002](adr/ADR-002-stack-java-e-organizacao.md). Commit `193e67b`.

### 13. Inicialização do colaborador-service — 01/12/2026

- **Revisar:** Spring Initializr, pacote-base, classe principal `@SpringBootApplication`, IoC/DI e auto-configuração; POM, starters MVC, JPA/Hibernate, Flyway, Validation, Actuator, driver PostgreSQL, escopos de dependência e Maven Wrapper.
- **Revisar também:** `.editorconfig`, configuração comum do Spring Boot, Hibernate validate e open-in-view false, Flyway habilitado e Actuator health restrito. Build Maven independente, sem módulo compartilhado.
- **Por quê:** estabelecer uma base profissional, padronizada e executável antes de implementar o domínio.
- **Onde:** [pom.xml](../colaborador-service/pom.xml), [classe principal](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplication.java), [application.yml](../colaborador-service/src/main/resources/application.yml), [Wrapper](../colaborador-service/.mvn/wrapper/maven-wrapper.properties), [.editorconfig](../.editorconfig). Commit `60e9977`.

### 14. Estrutura inicial de testes e build — 01/12/2026

- **Revisar:** JUnit Jupiter, AssertJ, Mockito disponível como dependência, Surefire para testes unitários, Failsafe para integração, ciclo Maven clean/verify, `@SpringBootTest`, `@Testcontainers`, `@Container`, `@ServiceConnection` e primeiro teste com PostgreSQL real.
- **Por quê:** validar o contexto, o JDBC, o Hibernate e o Flyway em infraestrutura descartável, sem H2 ou dependência do banco local. Ainda não havia testes unitários de negócio.
- **Onde:** [pom.xml](../colaborador-service/pom.xml), [ColaboradorServiceApplicationIT.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [README.md](../README.md). Mesmo commit `60e9977`.

### 15. PostgreSQL no Docker Compose — 02/12/2026

- **Revisar:** imagem PostgreSQL 18.7, serviços/portas/volumes, loopback, `.env` e `.env.example`, healthcheck com pg_isready, script Bash/psql de inicialização, roles e permissões, bancos `colaborador_db` e `identidade_db`, persistência e isolamento de acesso.
- **Por quê:** ter um ambiente local reproduzível, com credenciais externas, dados persistentes e separação lógica entre microsserviços.
- **Onde:** [compose.yml](../compose.yml), [.env.example](../.env.example), [01-create-databases.sh](../infrastructure/docker/postgres/init/01-create-databases.sh), [README.md](../README.md). Commit `956caa6`.

### 16. Refinamento da metodologia — 04/12/2026

- **Revisar:** implementação individual, revisão do código real, testes essenciais, Conventional Commits e controle de commits/pushes pelo usuário.
- **Por quê:** avançar com agilidade, sem perder aprendizado, rastreabilidade ou qualidade e sem refatorações provisórias evitáveis.
- **Onde:** [AGENTS.md](../AGENTS.md), especialmente seção 7. Commit `98a8766`.

### 17. Apache Kafka e KRaft — 04/12/2026

- **Revisar:** broker e controller KRaft, node ID e quorum, listeners INTERNAL/EXTERNAL/CONTROLLER, advertised listeners, portas, PLAINTEXT local, heap JVM, volume persistente, healthcheck e desativação da criação automática de tópicos.
- **Por quê:** disponibilizar mensageria local sem ZooKeeper e permitir conexões do host e da rede Docker com endereços coerentes.
- **Onde:** [compose.yml](../compose.yml), serviço `kafka`, [README.md](../README.md). Commit `92947e7`. Producers e consumers ainda não implementados neste incremento.

### 18. Provisionamento automatizado dos tópicos Kafka — 04/12/2026

- **Revisar:** tópico principal e DLT, três partições, fator de replicação 1 local, retenção de 7/30 dias, ferramenta kafka-topics, script Bash idempotente e serviço auxiliar `kafka-init` com dependência do broker saudável.
- **Por quê:** criar e validar tópicos de forma previsível, sem recriação nem alteração silenciosa de configurações incompatíveis.
- **Onde:** [01-create-topics.sh](../infrastructure/docker/kafka/init/01-create-topics.sh), [compose.yml](../compose.yml), [05-CONTRATOS.md](05-CONTRATOS.md). Commit `b965388`.

### 19. Redis — 04/12/2026

- **Revisar:** duas instâncias Redis 8.6.8, cache (allkeys-lru, sem persistência, tmpfs) e rate limiting (noeviction, AOF everysec, volume persistente); limite de 64 MB por instância, portas distintas, senhas externas, usuário não root e PING autenticado.
- **Por quê:** separar dados descartáveis do cache dos contadores de proteção, evitando que a pressão de memória do cache descarte contadores. AOF reduz a perda em reinícios, mas não garante perda zero.
- **Onde:** [compose.yml](../compose.yml), [.env.example](../.env.example), [ADR-008](adr/ADR-008-redis-cache-e-rate-limiting.md), [README.md](../README.md). Commit `fe36cc9`. Integração Java ainda não implementada neste incremento.

### 20. Mailpit — 06/12/2026

- **Revisar:** SMTP e interface web/API, imagem Mailpit v1.34.1, portas 1025/8025 restritas ao loopback, SQLite interno, volume, limite de mensagens, ausência de relay externo e healthcheck HTTP em /readyz.
- **Por quê:** testar e-mails de ativação e recuperação localmente, sem enviar mensagens reais nem depender do Amazon SES.
- **Onde:** [compose.yml](../compose.yml), [README.md](../README.md), seção Mailpit. Commit `bbd18d5`. Integração Java/SES ainda não implementada neste incremento.

### 21. Spring Profiles — 06/12/2026

- **Revisar:** configuração comum, profiles dev/staging/prod, profile test no classpath exclusivo de testes, `@ActiveProfiles`, ativação explícita e precedência de propriedades. Flyway ativo em dev/test e desativado no runtime staging/prod.
- **Por quê:** promover o mesmo artefato entre ambientes com configurações externas e permitir migração produtiva controlada por Job, ainda planejado.
- **Onde:** [application.yml](../colaborador-service/src/main/resources/application.yml), [dev](../colaborador-service/src/main/resources/application-dev.yml), [staging](../colaborador-service/src/main/resources/application-staging.yml), [prod](../colaborador-service/src/main/resources/application-prod.yml), [test](../colaborador-service/src/test/resources/application-test.yml), [teste integrado](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java). Commit `cb0fef4`.

### 22. DataSource — 06/12/2026

- **Revisar:** interface DataSource, JDBC, URL do PostgreSQL, usuário exclusivo, senha externa obrigatória, auto-configuração, driver detectado pelo Boot e sobrescritas por ambiente. Conexão test fornecida pelo Testcontainers.
- **Por quê:** conectar a aplicação ao banco correto sem beans redundantes, credenciais versionadas ou defaults locais nos ambientes produtivos.
- **Onde:** [application-dev.yml](../colaborador-service/src/main/resources/application-dev.yml), [README.md](../README.md), seção Execução local. Commit `0445c30`.

### 23. HikariCP — 06/12/2026

- **Revisar:** pool de conexões, devolução por close/try-with-resources, pool-name, máximo 5, mínimo ocioso 2, connection-timeout 3 s, validation-timeout 1 s, idle-timeout 10 min e max-lifetime 30 min; dimensionamento por réplica e testes dos parâmetros efetivos.
- **Por quê:** reutilizar conexões, limitar a pressão sobre o PostgreSQL e controlar o tempo de espera por uma conexão. Os valores são iniciais, não capacidade produtiva comprovada.
- **Onde:** [application.yml](../colaborador-service/src/main/resources/application.yml), [teste integrado](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [README.md](../README.md). Commit `0e10e5f`.

### 24. Consolidação do Flyway e Hibernate — 06/12/2026

- **Revisar:** DDL/DML, localização db/migration, convenção de nomes V…__….sql, histórico flyway_schema_history, checksums, validate-on-migrate, clean-disabled, baseline-on-migrate false, Hibernate ddl-auto validate e open-in-view false.
- **Por quê:** controlar a evolução estrutural com SQL versionado, evitar adoção/destruição automática de schemas e impedir que o ORM altere a estrutura por conta própria.
- **Onde:** [application.yml](../colaborador-service/src/main/resources/application.yml), [teste integrado](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [README.md](../README.md). Commit `052d04a`. Migrações e entidades reais serão introduzidas na M02.

### 25. Padronização temporal UTC — 07/12/2026

- **Revisar:** UTC, Instant, LocalDate, OffsetDateTime, timestamptz/DATE, RFC 3339, Hibernate JDBC time zone, SQL de inicialização de conexão Hikari e conversão de fuso na apresentação. Testes do fuso efetivo, SHOW TIME ZONE e round-trip JDBC parametrizado.
- **Por quê:** representar instantes de forma consistente entre serviços e ambientes, sem converter datas civis como se fossem instantes.
- **Onde:** [application.yml](../colaborador-service/src/main/resources/application.yml), [teste integrado](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [README.md](../README.md), [05-CONTRATOS.md](05-CONTRATOS.md). Commit `ded73bb`.

### 26. Padronização de UUID — 07/12/2026

- **Revisar:** java.util.UUID, UUID nativo PostgreSQL, UUID v4, @Id/GenerationType.UUID e padrão do Hibernate; UUID.randomUUID para eventos/operações, preservação de referências externas, imutabilidade, constraints e strings JSON canônicas. Mapeamento e testes com entidades reais ficam para a M02.
- **Por quê:** manter identidades consistentes e referências estáveis entre serviços, sem geradores redundantes; UUID não substitui autorização nem unicidade cadastral. Estratégia definida documentalmente, ainda sem mapeamento JPA implementado.
- **Onde:** [03-ARQUITETURA.md, §6.3](03-ARQUITETURA.md#63-identificadores-uuid), [README.md](../README.md), [05-CONTRATOS.md](05-CONTRATOS.md). Commit `4809e25`.

### 27. Tratamento global de exceções — 07/12/2026

- **Revisar:** @RestControllerAdvice, ResponseEntityExceptionHandler, ProblemDetail/RFC 9457, extensões MVC, status/headers, negociação de conteúdo, validação e sanitização de erros de campos; @WebMvcTest/MockMvc e separação dos testes integrados.
- **Por quê:** responder erros previsíveis sem expor dados internos, preservar a semântica HTTP e evitar handlers conflitantes. Correlação real de logs e traceId permanece para a próxima etapa.
- **Onde:** [GlobalExceptionHandler.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java), [testes MVC](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandlerTest.java), [05-CONTRATOS.md, §2](05-CONTRATOS.md#2-erros-e-códigos-http), [README.md](../README.md). Commit `54b33c2`.

### 28. Simplificação do tratamento global de exceções — 07/12/2026

- **Revisar:** KISS, YAGNI, SRP e DRY; responsabilidade única do advice, ProblemDetail e negociação nativos; status, headers e sanitização. Detalhamento de campos adiado até DTOs reais. Substitui as decisões de detalhamento e negociação manual do item 27.
- **Por quê:** reduzir complexidade sem transferi-la para outras classes, preservar segurança e semântica HTTP e facilitar compreensão e manutenção por outros desenvolvedores.
- **Onde:** [GlobalExceptionHandler.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java), [testes MVC](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandlerTest.java), [AGENTS.md](../AGENTS.md), [05-CONTRATOS.md, §2](05-CONTRATOS.md#2-erros-e-códigos-http), [README.md](../README.md). Commit `7216f02` (versionado e revisado conforme confirmação do usuário).

### 29. Logs correlacionáveis — 07/12/2026

- **Revisar:** starter OpenTelemetry do Boot, Micrometer Tracing, MDC traceId/spanId, W3C Trace Context, ECS/UTC e exportadores desabilitados; traceId real no ProblemDetail e logs seguros inclusive com resposta comprometida.
- **Por quê:** correlacionar falhas HTTP com mecanismos nativos, sem IDs artificiais, filtros ou wrappers; separar geração/propagação de exportação e preservar a responsabilidade do advice.
- **Onde:** [pom.xml](../colaborador-service/pom.xml), [application.yml](../colaborador-service/src/main/resources/application.yml), [GlobalExceptionHandler.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java), [CorrelatedLoggingIT.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/CorrelatedLoggingIT.java), [README.md](../README.md), [contrato §2](05-CONTRATOS.md#2-erros-e-códigos-http). Commit `eb98075` (revisão confirmada pelo usuário).

### 30. Restrição dos endpoints Actuator — 07/12/2026

- **Revisar:** exposição HTTP limitada a health, descoberta desabilitada, detalhes/componentes ocultos e exclusão JMX; health com status/groups e probes nativas liveness/readiness; @AutoConfigureMockMvc no contexto integrado existente.
- **Por quê:** reduzir informações operacionais expostas usando configuração nativa, sem classes ou segurança antecipadas; preservar por decisão do usuário as probes padrão do Boot, sem personalização antecipada da M09; migrações reais permanecem na M02.
- **Onde:** [application.yml](../colaborador-service/src/main/resources/application.yml), [ColaboradorServiceApplicationIT.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [README.md](../README.md). Commit `a7d4414` (conclusão da M01.04 e revisão confirmadas pelo usuário).

### 31. Dockerfile multi-stage — 08/12/2026

- **Revisar:** stages build/runtime, JDK/JRE 21 Temurin Noble por tag/digest OCI, índices AMD64/ARM64, Maven Wrapper, cache por ordem dos COPY e .dockerignore; usuário não root, ENTRYPOINT exec, configuração externa e SIGTERM.
- **Por quê:** separar ferramentas de compilação do runtime, reduzir privilégios e preservar configuração por ambiente sem credenciais na imagem; o empacotamento com skipTests não substitui Maven verify. Apenas AMD64 é validado em execução local.
- **Onde:** [Dockerfile](../colaborador-service/Dockerfile), [.dockerignore](../colaborador-service/.dockerignore), [pom.xml](../colaborador-service/pom.xml), [README.md](../README.md). Commit `e9bf1d1` (revisão remota confirmada pelo usuário).

### 32. JaCoCo e cobertura de testes — 08/12/2026

- **Revisar:** prepare-agent/argLine, forks Surefire/Failsafe, jacoco.exec compartilhado com append, report em verify, relatórios HTML/XML, linhas versus branches e comprovação das duas suítes nos dados de execução.
- **Por quê:** medir a cobertura combinada com configuração mínima, sem sobrescrever dados, excluir classes ou criar testes artificiais; limites de negócio serão aplicados no incremento previsto em 06-TESTES §12.1.
- **Onde:** [pom.xml](../colaborador-service/pom.xml), [README.md](../README.md), [06-TESTES.md, §12.1](06-TESTES.md#121-cobertura), [testes existentes](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/). Commit `7f63a78` (revisão remota confirmada pelo usuário).

### 33. GitHub Actions e integração contínua — 08/12/2026

- **Revisar:** eventos push/PR/manual, job único, runner hospedado, permissões mínimas, Actions por SHA, checkout sem credenciais persistidas, Temurin/cache e Wrapper; relatórios obrigatórios, artifacts em falha e distinção entre lint local e CI remoto.
- **Por quê:** automatizar o verify real e guardar evidências por 14 dias, sem privilégios de deploy, mascarar falhas ou antecipar complexidade de múltiplas aplicações. Validação remota depende de push e execução pelo usuário.
- **Onde:** [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [README.md](../README.md), [06-TESTES.md, §12.2](06-TESTES.md#122-pipeline-github-actions), [ADR-013](adr/ADR-013-ci-cd-e-promocao.md). Commit `bd6ad3c` (revisão remota e run inicial aprovados conforme usuário).

### 34. Trivy e análise de segurança — 08/12/2026

- **Revisar:** binário oficial por versão/checksum, bases de vulnerabilidades/Java, scans de filesystem versionado e imagem OS/Java; scanners vuln/misconfig/secret, gates HIGH/CRITICAL, sanitização e artifacts em falha; TMPDIR/cache em disco e paralelismo reduzido no runner.
- **Por quê:** detectar riscos sem expor credenciais ou ocultar achados, reutilizando o job existente; separar análise de remediação e aguardar o mentor para mudanças fora do escopo. Após OOM local, validações pesadas ficam exclusivamente no GitHub; o resultado anterior da imagem é evidência reportada com relatório bruto perdido. Gates remotos posteriormente aprovados conforme confirmação do mentor; validações pesadas permanecem no GitHub.
- **Onde:** [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [README.md](../README.md), [06-TESTES.md, §12.2](06-TESTES.md#122-pipeline-github-actions), [ADR-010](adr/ADR-010-testes-e-quality-gates.md), [ADR-013](adr/ADR-013-ci-cd-e-promocao.md). Commit `4838bf1` (aprovação remota do Trivy confirmada pelo mentor).

### 35. SonarQube Cloud, análise estática, Quality Gate e autenticação OIDC — 09/12/2026

- **Revisar:** OIDC com token temporário e outputs da Auth Action; histórico SCM, scanner Maven compatível e fixado, XML JaCoCo combinado, espera do Sonar way e restrições para forks/plano Free.
- **Por quê:** reutilizar build e relatórios no mesmo job, reduzir credenciais persistentes e falhar quando o gate reprovar, aproveitando mecanismos nativos sem alterar o POM. Implementação estática concluída; validação remota e avaliação do achado público ainda pendentes.
- **Onde:** [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [README.md](../README.md), [06-TESTES.md, §12.1/12.2](06-TESTES.md), [ADR-010](adr/ADR-010-testes-e-quality-gates.md), [ADR-013](adr/ADR-013-ci-cd-e-promocao.md). Commit `8dea57a`.

### 36. Restrição HTTPS do download Trivy e revisão OIDC — 09/12/2026

- **Revisar:** regra githubactions:S6506; curl --location, --proto e --proto-redir; escopo de permissão OIDC por job, isolamento do token Sonar e proteção em PRs de forks.
- **Por quê:** impedir downgrade para protocolos sem HTTPS preservando a verificação SHA-256; reconhecer o alcance compartilhado de OIDC no job único e manter a autenticação fora de forks. Complementa o item 35; resolução definitiva do achado depende da análise remota, sem supressões.
- **Onde:** [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [README.md](../README.md), [ADR-013](adr/ADR-013-ci-cd-e-promocao.md). Commit `8dea57a`.

### 37. Diagnóstico e remediação pontual da glibc na imagem Noble — 09/12/2026

- **Revisar:** CVE-2026-136270/USN-9730-1; distinção entre tag, digest do índice e manifestos AMD64/ARM64; atualização de base versus APT pontual dos pacotes glibc instalados; dependências coerentes, versão mínima via dpkg, cache e reprodutibilidade.
- **Por quê:** manter gates HIGH/CRITICAL e rastreabilidade sem trocar um digest por uma imagem sem correção comprovada. Após diagnóstico e autorização, atualização APT implementada nos dois stages com checagem de versão mínima, preservando digests e usuário não root. Medida complementar removível com bases corrigidas; validação remota aprovada conforme mentor em 8fe34e0.
- **Onde:** [Dockerfile](../colaborador-service/Dockerfile), [README.md](../README.md), [08-PROGRESSO.md](08-PROGRESSO.md). Commit `8fe34e0` (revisão remota e run aprovados conforme mentor).

### 38. Gerenciamento de dependências e remediação do PostgreSQL JDBC — 09/12/2026

- **Revisar:** parent/BOM Spring Boot, sobrescrita pontual de postgresql.version, escopo runtime, versão efetiva Maven e distinção entre código, dependências e gates de segurança.
- **Por quê:** corrigir os oito CVEs JDBC com 42.7.15 sem duplicar versões ou atualizar outras famílias; retirar a sobrescrita quando o BOM incorporar versão corrigida. POM efetivo confirmado e CI aprovado em e0e7a71 conforme mentor; demais riscos aguardam decisão própria.
- **Onde:** [pom.xml](../colaborador-service/pom.xml), [README.md](../README.md), [06-TESTES.md](06-TESTES.md), [ADR-010](adr/ADR-010-testes-e-quality-gates.md). Commit `e0e7a71` (revisão remota e run aprovados conforme mentor).

### 39. Gerenciamento do BOM OpenTelemetry e remediação de vulnerabilidade — 09/12/2026

- **Revisar:** opentelemetry.version e BOM importado pelo Boot; alinhamento API/SDK/exportadores, mediação Maven, Micrometer Tracing, versões independentes de SemConv/Proto e CVE-2026-118259 na propagação W3C.
- **Por quê:** corrigir o parser de tracestate com atualização coordenada para 1.67.0, preservando tracing/MDC/configurações e JDBC 42.7.15. Retirar sobrescrita quando o Boot incorporar versão corrigida compatível; modelo e árvore conferidos, execução remota aprovada em b400ae6 conforme mentor.
- **Onde:** [pom.xml](../colaborador-service/pom.xml), [application.yml preservado](../colaborador-service/src/main/resources/application.yml), [CorrelatedLoggingIT preservado](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/CorrelatedLoggingIT.java), [README.md](../README.md). Commit `b400ae6` (revisão remota e run aprovados conforme mentor).

### 40. Resiliência de CI/CD e cache Maven com restore-keys — 09/12/2026

- **Revisar:** restore/save separados, chave com SO/arquitetura/Temurin 21/serviço/hash Maven, prefixo restrito, hit exato versus parcial/miss, imutabilidade e escopo nativo de branches; PR somente restaura, main aprovada grava.
- **Por quê:** reduzir downloads após mudanças legítimas no POM e exposição ao 429 sem pular verify/gates, duplicar cache ou ampliar confiança. Novo namespace evita fallback legado amplo; criação/hit exato aprovados em 175b094; prefixo e ausência de gravação em PRs ainda pendentes. Cache não garante eliminar rate limiting.
- **Onde:** [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [README.md](../README.md), [06-TESTES.md](06-TESTES.md), [ADR-013](adr/ADR-013-ci-cd-e-promocao.md). Commit `175b094` (criação e recuperação exata confirmadas pelo mentor).

### 41. Docker Buildx, cache de camadas e resiliência de builds — 09/12/2026

- **Revisar:** builder docker-container, contexto local, load sem push, cache-from/cache-to gha com escopo serviço/plataforma e mode=max; cache Maven versus camadas versus mounts, exportação opcional e isolamento main/PR.
- **Por quê:** preservar Dockerfile autônomo e reduzir downloads repetidos em runners efêmeros; cache exportado antes dos gates não aprova a imagem. Builds frios, invalidação/segurança, checksum Wrapper e limites externos continuam exigindo atenção; exportação/recuperação remotas aprovadas em d83a242 conforme mentor.
- **Onde:** [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [Dockerfile preservado](../colaborador-service/Dockerfile), [maven-wrapper.properties preservado](../colaborador-service/.mvn/wrapper/maven-wrapper.properties), [README.md](../README.md). Commit `d83a242` (run aprovado nas duas tentativas conforme mentor).

### 42. Integridade da distribuição Maven Wrapper — 09/12/2026

- **Revisar:** SHA-256 derivado de ZIP conferido contra SHA-512 oficial Apache; distributionSha256Sum, distinção ZIP/TAR.GZ, pré-requisito unzip Linux e validação PowerShell Windows; bootstrap versus instalação já em cache.
- **Por quê:** preservar Wrapper/Maven e usar verificação nativa sem editar scripts gerados. Após autorização, checksum ZIP configurado e unzip instalado apenas no stage build; glibc/runtime preservados. Bootstrap novo com checksum e recuperação Maven por prefixo aprovados no run de a6b9666 conforme mentor.
- **Onde:** [maven-wrapper.properties](../colaborador-service/.mvn/wrapper/maven-wrapper.properties), [mvnw](../colaborador-service/mvnw), [mvnw.cmd](../colaborador-service/mvnw.cmd), [Dockerfile](../colaborador-service/Dockerfile), [README.md](../README.md). Commit `a6b9666` (evidências remotas aprovadas pelo mentor).

### 43. Escopo de análise SonarQube em monorepo — 10/12/2026

- **Revisar:** agregação Maven versus herança, raiz real da análise, scanAll, inclusão nativa .github, classificação Java de testes e XML JaCoCo absoluto no módulo.
- **Por quê:** incluir arquivos elegíveis de configuração/infraestrutura sem outro scanner/projeto Sonar, preservando autonomia e resultados do verify. Inventário ampliado, cobertura/dependências e gates aprovados em f92b864; workflow/Dockerfile presentes e S6506 permanece resolvido após reanálise.
- **Onde:** [pom-sonar.xml](../pom-sonar.xml), [colaborador-ci.yml](../.github/workflows/colaborador-ci.yml), [pom.xml independente](../colaborador-service/pom.xml), [README.md](../README.md). Commit `f92b864` (run final aprovado pelo mentor; inventário/S6506 conferidos na API pública).

### 44. Fechamento documental da M01 — 10/12/2026

- **Revisar:** critérios de encerramento do roadmap, evidência executada versus reportada, indexação versus análise publicada, limites de YAML, riscos de dependências e continuidade para M02.01.
- **Por quê:** encerrar fundação e CI com rastreabilidade, preservando limitações e pendências sem transformar planejamento em entrega. M01/M01.05 concluídos; M02 ainda não iniciada.
- **Onde:** [README.md](../README.md), [08-PROGRESSO.md](08-PROGRESSO.md), [critérios M01/M02](07-ROADMAP.md). Commit `7a1ef2f` (fechamento e execução remota aprovados pelo mentor).

### 45. Entidade Setor, mapeamento JPA e primeira migration Flyway — 10/12/2026

- **Revisar:** organização por funcionalidade, decisão Setor/Pessoa sem herança, UUID nativo, enum STRING, normalização, Instant/timestamptz, lifecycle JPA, @Version, constraints e índices implícitos, transações independentes em testes.
- **Por quê:** iniciar o domínio por um cadastro real e simples, com integridade no PostgreSQL e schema versionado, preservando criação e detectando atualizações obsoletas. Setor/V1 e persistência aprovados em 0b478b1; Pessoa foi reservada ao incremento seguinte. M02.01 em andamento.
- **Onde:** [Setor.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/entity/Setor.java), [SituacaoSetor.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/entity/SituacaoSetor.java), [V1__criar_setores.sql](../colaborador-service/src/main/resources/db/migration/V1__criar_setores.sql), [ColaboradorServiceApplicationIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [arquitetura §6.4](03-ARQUITETURA.md#64-modelagem-cadastral--setor-e-pessoa), [ADR-014](adr/ADR-014-modelagem-cadastral.md). Commit `0b478b1` (revisão e execução remota aprovadas pelo mentor).

### 46. Entidade Pessoa, relacionamento JPA e migration V2 — 10/12/2026

- **Revisar:** entidade única por papel, UUID, Instant/LocalDate, enums STRING, normalização canônica, ManyToOne LAZY unidirecional sem cascade, FK/índice e unicidade global; imutabilidade e versões cadastral/de integração independentes.
- **Por quê:** garantir integridade entre papéis no mesmo banco sem herança ou dependências novas, preservando Setor/V1. Telefone chega E.164; semântica CPF/e-mail, setor ativo e incremento de integração pertencem a etapas posteriores. Pessoa/V2 e persistência aprovados em 1313dd6; concorrência fica no incremento seguinte.
- **Onde:** [Pessoa.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/entity/Pessoa.java), [PapelPessoa.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/entity/PapelPessoa.java), [SituacaoPessoa.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/entity/SituacaoPessoa.java), [V2__criar_pessoas.sql](../colaborador-service/src/main/resources/db/migration/V2__criar_pessoas.sql), [ColaboradorServiceApplicationIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [arquitetura §6.4](03-ARQUITETURA.md#64-modelagem-cadastral--setor-e-pessoa), [ADR-014](adr/ADR-014-modelagem-cadastral.md). Commit `1313dd6` (revisão e execução remota aprovadas pelo mentor).

### 47. Integridade cadastral, concorrência e evolução de schema — 10/12/2026

- **Revisar:** barreira e executor Java com timeouts, conexões/EntityManagers/transações independentes, unicidade concorrente entre papéis, SQLSTATE 23505 e constraint, conflito otimista, releitura após commit/rollback e Flyway target em schema isolado.
- **Por quê:** provar a integridade sob sobreposição real de operações e a preservação de dados V1→V2 sem modificar produção ou o schema compartilhado. Sem sleeps, um único commit por corrida, cleanup dos dados próprios e encerramento dos executores; execução remota aprovada pelo mentor em 26740ba, permitindo o fechamento documental da M02.01.
- **Onde:** [ColaboradorServiceApplicationIT — CadastroIntegrity](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [V1 preservada](../colaborador-service/src/main/resources/db/migration/V1__criar_setores.sql), [V2 preservada](../colaborador-service/src/main/resources/db/migration/V2__criar_pessoas.sql), [estratégia de persistência real](06-TESTES.md#43-persistência-real), [08-PROGRESSO.md](08-PROGRESSO.md). Commit `26740ba` (revisão e execução remota aprovadas pelo mentor).

### 48. Encerramento da modelagem cadastral e persistência — 10/12/2026

- **Revisar:** critérios da M02.01, rastreabilidade Setor/Pessoa e V1/V2, integridade concorrente, evolução com dados, alcance das evidências e distinção entre persistência concluída e funcionalidades futuras.
- **Por quê:** consolidar modelagem simples e persistência aprovadas sem antecipar regras de domínio ou APIs. M02.01 concluída; M02 continua em andamento. Próxima tarefa M02.02, começando pelo SetorRepository, ainda não iniciado.
- **Onde:** [README.md](../README.md), [08-PROGRESSO.md](08-PROGRESSO.md), [ADR-014](adr/ADR-014-modelagem-cadastral.md), [roadmap M02](07-ROADMAP.md#5-m02--núcleo-cadastral-setores-pessoas-e-outbox). Commit `1e1d31c`; run do fechamento aprovado conforme mentor; evidência técnica anterior `26740ba`.

### 49. Spring Data JPA e SetorRepository — 10/12/2026

- **Revisar:** JpaRepository<Setor, UUID>, queries derivadas existsBySigla/existsBySiglaAndIdNot, sigla previamente normalizada, exclusão do próprio ID, unicidade independente da situação e rollback em testes de queries reais.
- **Por quê:** iniciar a camada de persistência com mecanismos nativos, sem consultas customizadas ou antecipar domínio/API. Pré-consulta auxilia a validação futura, mas UNIQUE continua garantindo concorrência. Repository e testes aprovados em 499336e; M02.02 em andamento.
- **Onde:** [SetorRepository.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/repository/SetorRepository.java), [ColaboradorServiceApplicationIT — SetorRepositoryQueries](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [Setor.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/entity/Setor.java), [V1/UNIQUE preservada](../colaborador-service/src/main/resources/db/migration/V1__criar_setores.sql), [08-PROGRESSO.md](08-PROGRESSO.md). Commit `499336e` (execução e revisão remotas aprovadas pelo mentor).
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 50. MapStruct, Annotation Processing, Java Records, DTOs e Bean Validation — 10/12/2026

- **Revisar:** MapStruct 1.6.3/processor Maven, Compiler herdado, Records com construtor compacto normalizador, Bean Validation após construção, construtor JPA, MappingTarget/allowlist, PUT null, mapper gerado testado sem contexto e fontes geradas ignoradas.
- **Por quê:** adotar mapeamento tipado em compilação como padrão, reduzir repetição e preservar campos não editáveis sem antecipar regras/transações. Extração mínima da normalização de Setor evita divergências entre DTO e entidade; decisão registrada antes do código. Geração/compilação e testes/gates aprovados em bb330bd; M02.02 em andamento.
- **Onde:** [SetorMapper](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/mapper/SetorMapper.java), [DTOs](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/dto/), [NormalizacaoSetor](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/normalizacao/NormalizacaoSetor.java), [SetorRequestTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/dto/SetorRequestTest.java), [SetorMapperTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/mapper/SetorMapperTest.java), [pom.xml](../colaborador-service/pom.xml), [ADR-015](adr/ADR-015-mapstruct-e-dtos.md), [AGENTS](../AGENTS.md). Commit `bb330bd` (geração, compilação, testes/gates e revisão aprovados pelo mentor).
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 51. SetorService, injeção de dependências, transações e conflitos de unicidade — 10/12/2026

- **Revisar:** Service/Validated, injeção por construtor/campos final, NotNull/Valid via proxy, Transactional/rollback, pré-consulta versus UNIQUE, saveAndFlush, metadata de constraint/SQLSTATE Hibernate e retorno do mapper após persistência.
- **Por quê:** implementar somente cadastro transacional e traduzir exclusivamente a violação conhecida de sigla, sem parsing textual ou mascarar outros erros. Mensagem segura; HTTP 409/SIGLA_DUPLICADA fica para a etapa HTTP. Cadastro e testes aprovados em f7c8859; corrida completa do Service permanece no incremento específico.
- **Onde:** [SetorService.cadastrar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorService.java), [SiglaDuplicadaException.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/exception/SiglaDuplicadaException.java), [SetorServiceTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/service/SetorServiceTest.java). Commit `f7c8859` (execução e revisão remotas aprovadas pelo mentor).
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 52. Spring Data JPA Specifications, Criteria API, filtros, paginação e ordenação — 10/12/2026

- **Revisar:** JpaSpecificationExecutor, Criteria com AND e parâmetros, LIKE literal/escape, filtros Records normalizados, readOnly, PageResponse sem PageImpl, validação de Pageable interno, allowlist e desempate determinístico por UUID.
- **Por quê:** implementar consultas RF-002 com mecanismos nativos e contrato estável, incluindo ativos/inativos e páginas vazias. Separar paginação interna de interpretação HTTP futura e testar Specifications no PostgreSQL real, sem mocks de Criteria. Execução/compilação pendentes no CI; M02.02 em andamento.
- **Onde:** [SetorService.listar/buscarPorId](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorService.java), [SetorSpecification.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/specification/SetorSpecification.java), [SetorPaginacao.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorPaginacao.java), [SetorConsultaServiceTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/service/SetorConsultaServiceTest.java). Commit `02dc41f`; execução remota posteriormente aprovada pelo mentor.
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 53. Nova metodologia de desenvolvimento, autonomia e versionamento — 11/12/2026

- **Revisar:** diretrizes de blocos com atividades relacionadas ou marcos autorizados; autonomia em decisões ordinárias e continuidade segura diante de impedimentos; planejamento de commits lógicos e distinção entre implementação, commit local e CI aprovado. Revisão das seções do AGENTS e do protocolo de retomada, com roteiro individual por implementação.
- **Por quê:** acelerar conclusão e publicação mantendo arquitetura, testes, segurança e rastreabilidade, sem aprovações intermediárias dentro do escopo. Aprofundamento didático principalmente após a publicação, com código, Git e roteiro, sem transformar os registros atuais em apostila.
- **Onde:** [AGENTS — autonomia](../AGENTS.md#7-regras-para-implementação-e-autonomia), [AGENTS — versionamento](../AGENTS.md#12-git-e-github), [08-PROGRESSO.md](08-PROGRESSO.md), [roteiro técnico](10-ROTEIRO.md). Somente diretrizes/documentação alteradas; commit `9a71de91`, confirmado pelo mentor. Run documental `48837900422` aprovado conforme confirmação posterior do mentor.

### 54. Atualização cadastral, Dirty Checking, Persistence Context, MapStruct e controle de versão — 11/12/2026

- **Revisar:** atualizar com versão esperada, Bean Validation via proxy, JPQL parametrizado/PESSIMISTIC_WRITE, entidade gerenciada, MappingTarget, flush, @Version e ausência de incremento em no-op.
- **Por quê:** cumprir RF-003 preservando identidade/situação/criação e unicidade; compartilhar tradução restrita da constraint, sem save redundante ou mascarar erros. Testes escritos; execução no CI pendente.
- **Onde:** [SetorService.atualizar/buscarParaAlteracao](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorService.java), [findByIdForUpdate](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/repository/SetorRepository.java), [SetorAtualizacaoServiceTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/service/SetorAtualizacaoServiceTest.java). Commit `ab3ff52`; revisão estática concluída, CI pendente.
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 55. Alteração lógica de situação, preservação de vínculos e Pessimistic Locking — 11/12/2026

- **Revisar:** alterarSituacao transacional com validação via proxy, reutilização do bloqueio/versionamento, alteração exclusiva do enum, no-op sem flush e preservação dos vínculos; protocolo de bloqueio do setor de destino previsto para M02.03.
- **Por quê:** cumprir RF-004 sem exclusão física ou perda de referências e serializar futuras associações com inativação. O protocolo é documentado; PessoaService não foi implementado. Testes escritos, aguardando CI.
- **Onde:** [SetorService.alterarSituacao](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/service/SetorService.java), [SetorSituacaoServiceTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/setor/service/SetorSituacaoServiceTest.java). Commit `e9cfa55`; revisão estática concluída, CI pendente.
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 56. Concorrência no Service, integridade transacional e protocolo de bloqueio entre setores e pessoas — 11/12/2026

- **Revisar:** transações/conexões independentes via TransactionTemplate e Service real, latches/timeouts, flush antes do commit, pg_blocking_pids, disputas de UNIQUE/23505 e versão, releitura independente, rollback e limpeza explícita.
- **Por quê:** exercitar conflitos reais no PostgreSQL e a mesma trava de linha entre cadastro e situação. Simular as duas ordens da associação com inativação prova o protocolo futuro, sem implementar PessoaService. Execução dos oito testes concorrentes aprovada conforme mentor; aprovação integral do bloco pendente devido à falha de rollback registrada no item 57.
- **Onde:** [SetorServiceConcurrency/contend/awaitDatabaseBlocking](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java). Commit `4e59765`; oito testes concorrentes aprovados no run `48844161182` conforme mentor, com falha em outro teste e gates posteriores não executados.
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

### 57. Normalização com String.trim() e correção do teste de rollback — 11/12/2026

- **Revisar:** dado sintético com nulo interno, normalização antes da persistência, rejeição real pelo PostgreSQL, rollback e releitura independente; preservação das verificações de exceção, estado persistido e atualização posterior.
- **Por quê:** String.trim() removia o nulo final, tornando válido o dado que deveria provocar a falha. Movê-lo para o interior corrige o cenário sem alterar produção ou relaxar asserções. Nova execução no CI pendente.
- **Onde:** [SetorUpdates.shouldRollbackDirtyChangesAfterRealDatabaseFailure](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [NormalizacaoSetor.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/normalizacao/NormalizacaoSetor.java). Commit `f26581f`; confirmação do histórico local, sem inferir aprovação individual no CI.
- **Continuidade:** aprovação integrada posterior em [M02.02](#encerramento-setores); preservar o estado histórico acima.

<a id="encerramento-setores"></a>

### 58. Encerramento do domínio de setores — 11/12/2026

- **Revisar:** aprovação integrada, rastreabilidade de commits e limites do aceite de domínio.
- **Por quê:** Encerrar M02.02 com 171 testes/gates aprovados, mantendo endpoints e autorização pendentes.
- **Onde:** README.md, docs/07-ROADMAP.md, docs/08-PROGRESSO.md e ADR-016. Commit `977bf20`; confirmação do histórico local, sem inferir aprovação individual no CI.

### 59. Normalização, validação de CPF, telefone E.164 e Configuration Properties — 11/12/2026

- **Revisar:** normalizações compartilhadas, máscara estrita, @CPF nativo, libphonenumber 9.0.45 e lista corporativa externa fail-closed.
- **Por quê:** Validar entrada sem mudar invariantes semânticas das fixtures de armazenamento ou inferir domínios.
- **Onde:** [NormalizacaoPessoa.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/normalizacao/NormalizacaoPessoa.java), [DominiosCorporativos.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/config/DominiosCorporativos.java), [TelefoneValidator.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/validation/TelefoneValidator.java), [NormalizacaoPessoaTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/pessoa/normalizacao/NormalizacaoPessoaTest.java). Commit `a8ef0d5`; confirmação do histórico local, sem inferir aprovação individual no CI.
- **Continuidade:** aprovação integrada posterior em [M02.03](#encerramento-pessoas); preservar o estado histórico acima.

### 60. Repository, DTOs por papel, MapStruct e associação ManyToOne LAZY — 11/12/2026

- **Revisar:** records de criação por papel, atualização interna não sensível, constraints após normalização, mapper gerado e consultas derivadas globais/por papel.
- **Por quê:** Não aceitar papel na entrada, não expor dados indevidos no resumo e resolver associação explicitamente no Service.
- **Onde:** [PessoaRepository.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/repository/PessoaRepository.java), [PessoaMapper.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/mapper/PessoaMapper.java), [ColaboradorCreateRequest.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/dto/ColaboradorCreateRequest.java), [GerenteCreateRequest.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/dto/GerenteCreateRequest.java), [PessoaDtoMapperTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/pessoa/PessoaDtoMapperTest.java). Commit `89ddedd`; confirmação do histórico local, sem inferir aprovação individual no CI.
- **Continuidade:** aprovação integrada posterior em [M02.03](#encerramento-pessoas); preservar o estado histórico acima.

### 61. Cadastro transacional, unicidade global e regras de associação por papel — 11/12/2026

- **Revisar:** Service Validated/transacional, papéis definidos no servidor, domínio explícito, consultas de unicidade e tradução por metadata/23505, lock do destino até commit.
- **Por quê:** Aplicar o protocolo ADR-016 efetivamente no núcleo interno, sem provisionamento de conta ou publicação de endpoints.
- **Onde:** [PessoaService.cadastrarColaborador/cadastrarGerente/persistir](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/service/PessoaService.java), [PessoaServiceTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/pessoa/PessoaServiceTest.java). Commit `f981d7a`; confirmação do histórico local, sem inferir aprovação individual no CI.
- **Continuidade:** aprovação integrada posterior em [M02.03](#encerramento-pessoas); preservar o estado histórico acima.

### 62. Specifications, paginação e consultas segregadas por papel — 11/12/2026

- **Revisar:** papel obrigatório em detalhe/listagem, Criteria AND, LIKE literal, PageResponse e paginação comum com allowlists específicas.
- **Por quê:** Impedir mistura entre papéis e filtros sensíveis, preservar inativos e mapear só ID do proxy LAZY sem N+1.
- **Onde:** [PessoaService.listar/buscar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/service/PessoaService.java), [PessoaSpecification.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/specification/PessoaSpecification.java), [Paginacao.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/common/pagination/Paginacao.java), [PessoaConsultaTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/pessoa/PessoaConsultaTest.java). Commit `29beb4d`; confirmação do histórico local, sem inferir aprovação individual no CI.
- **Continuidade:** aprovação integrada posterior em [M02.03](#encerramento-pessoas); preservar o estado histórico acima.

### 63. Atualização cadastral, controle de versão e transferência de setor — 11/12/2026

- **Revisar:** requests internos, lock Pessoa→destino, versão obrigatória, Dirty Checking/MappingTarget, flush e no-op protegido.
- **Por quê:** Permitir apenas campos não sensíveis, preservar identidade/papel/integração e vínculos históricos sem abrir rotas incompletas.
- **Onde:** [PessoaService.atualizar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/service/PessoaService.java), [findByIdAndPapelForUpdate](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/repository/PessoaRepository.java), [PessoaAtualizacaoTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/pessoa/PessoaAtualizacaoTest.java). Commit `fdb7202`; confirmação do histórico local, sem inferir aprovação individual no CI.
- **Continuidade:** aprovação integrada posterior em [M02.03](#encerramento-pessoas); preservar o estado histórico acima.

### 64. Concorrência no domínio de pessoas, integridade transacional e proteção de dados nos logs — 11/12/2026

- **Revisar:** Services reais, transações/conexões independentes, latches/timeouts, espera PostgreSQL observada, unicidade/versão e captura de logs de violações reais.
- **Por quê:** Provar protocolo funcional de associação e preservar dados pessoais nos logs sem suprimir indiscriminadamente o ORM ou reduzir gates.
- **Onde:** [PessoaServiceConcurrency/contend](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [PessoaService.persistir](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/service/PessoaService.java). Commit `30685ef`; referência confirmada no Git, sem inferir aprovação individual de CI.
- **Continuidade:** aprovação integrada posterior em [M02.03](#encerramento-pessoas); preservar o estado histórico acima.

### 65. Autonomia permanente e versionamento por implementação — 11/12/2026

- **Revisar:** git add/commit autorizados permanentemente por implementação, limites coerentes, continuidade e permissões efetivas.
- **Por quê:** Eliminar aprovações individuais sem ampliar escopo, permitir push ou contornar sandbox.
- **Onde:** AGENTS.md §§7/12/13/14 e docs/08-PROGRESSO.md. Commit `54fc66c`; referência confirmada no Git, sem inferir aprovação individual de CI.

<a id="encerramento-pessoas"></a>

### 66. Encerramento do domínio de pessoas — 11/12/2026

- **Revisar:** aprovação integrada de 226 testes/gates e aplicação real do protocolo de bloqueio.
- **Por quê:** Encerrar M02.03 sem declarar APIs, identidade ou controles de logs de banco entregues.
- **Onde:** README.md, roadmap, progresso, ADR-016/017 e índice. Commit `ad3f491`; referência confirmada no Git, sem inferir aprovação individual de CI.

### 67. Contratos assíncronos, JSON Schema e versionamento de eventos — 11/12/2026

- **Revisar:** Draft 2020-12, perfil produtor estrito e leitura aditiva, UUID/date-time/email assertivos e snapshot mínimo.
- **Por quê:** Versionar contrato antes da Outbox e impedir dados adicionais na emissão sem quebrar evolução tolerante.
- **Onde:** [CadastroEventContract.validate](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/contracts/CadastroEventContract.java), [CadastroEventContractTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/contracts/CadastroEventContractTest.java). Commit `3762da6`; referência confirmada no Git, sem inferir aprovação individual de CI.
- **Continuidade:** aprovação integrada posterior em [M02.04](#encerramento-outbox); preservar o estado histórico acima.

### 68. Transactional Outbox, JSONB, Flyway e propagação transacional — 11/12/2026

- **Revisar:** evento tipado, Jackson Boot, V3 JSONB, constraints/trigger imutável, índice parcial e MANDATORY.
- **Por quê:** Persistir eventos no mesmo commit do negócio e preservar conteúdo para publicação futura, sem publisher prematuro.
- **Onde:** [RegistroOutbox.registrarCadastro](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/RegistroOutbox.java), [PessoaCadastrada.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/PessoaCadastrada.java), [EventoOutbox.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/EventoOutbox.java), [V3__criar_outbox.sql](../colaborador-service/src/main/resources/db/migration/V3__criar_outbox.sql). Commit `d9e5b0b`; referência confirmada no Git, sem inferir aprovação individual de CI.
- **Continuidade:** aprovação integrada posterior em [M02.04](#encerramento-outbox); preservar o estado histórico acima.

### 69. Idempotência, hashing, constraints e controle de concorrência — 11/12/2026

- **Revisar:** reserva atômica PostgreSQL, READ_COMMITTED, hash determinístico de Records normalizados, replay original e retenção segura.
- **Por quê:** Evitar mutação duplicada sem transação abortada e isolar ator/método/recurso/chave preservando privacidade.
- **Onde:** [IdempotenciaComandos.executar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/idempotencia/IdempotenciaComandos.java), [EntradaCanonica.hash/ordenar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/idempotencia/EntradaCanonica.java), [reservar/bloquear/concluir/limparLote](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/idempotencia/IdempotenciaRepository.java), [V4__criar_idempotencia.sql](../colaborador-service/src/main/resources/db/migration/V4__criar_idempotencia.sql). Commit `70e5ec9`; referência confirmada no Git, sem inferir aprovação individual de CI.
- **Continuidade:** aprovação integrada posterior em [M02.04](#encerramento-outbox); preservar o estado histórico acima.

### 70. Orquestração de serviços, atomicidade e integração entre domínio, idempotência e Outbox — 11/12/2026

- **Revisar:** composição transacional READ_COMMITTED, reserva→domínio→evento→resultado e snapshot original.
- **Por quê:** Reutilizar regras de domínio garantindo atomicidade e replay antes de reavaliar versão.
- **Onde:** [ComandosCadastrais.java](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/application/ComandosCadastrais.java), [ComandosApplication](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java). Commit `591e48f`; referência confirmada no Git, sem inferir aprovação individual de CI.
- **Continuidade:** aprovação integrada posterior em [M02.04](#encerramento-outbox); preservar o estado histórico acima.

### 71. Atomicidade, rollback, repetição idempotente e concorrência distribuída — 11/12/2026

- **Revisar:** PostgreSQL real, transações/conexões independentes, latches/timeouts, falhas de constraints, replay durável, retenção e evolução V2→V4.
- **Por quê:** Comprovar pessoa/evento/resultado juntos e impedir duplicação ou exposição de dados, mantendo pendências de autenticação e publicação explícitas.
- **Onde:** [AtomicidadeComandos](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [IdempotenciaComandosTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/idempotencia/IdempotenciaComandosTest.java), [EntradaCanonicaTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/idempotencia/EntradaCanonicaTest.java). Commit `4612037`; execução posterior com falha no exemplo de e-mail, conforme mentor; aprovação integrada pendente.
- **Continuidade:** aprovação integrada posterior em [M02.04](#encerramento-outbox); preservar o estado histórico acima.

### 72. Validação de contratos e dados sintéticos de e-mail — 11/12/2026

- **Revisar:** domínios reservados sob example.com, fixtures/allowlist consistentes, divergência @Email versus format: email, baseline válida e asserções da keyword responsável pela rejeição.
- **Por quê:** corrigir o dado sintético rejeitado pelo NetworkNT sem relaxar formatos ou fechamento do produtor; distinguir falha de formato de erros derivados de unevaluatedProperties e preservar evolução do consumidor. Correção aguardando CI.
- **Onde:** [CadastroEventContractTest.java](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/contracts/CadastroEventContractTest.java), [OutboxPersistence/AtomicidadeComandos](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java). Commit `9bfcab5`; referência Git confirmada, sem atribuir aprovação individual de CI.
- **Continuidade:** aprovação integrada posterior em [M02.04](#encerramento-outbox); preservar o estado histórico acima.

<a id="encerramento-outbox"></a>

### 73. Encerramento da infraestrutura de idempotência e Outbox — 12/12/2026

- **Revisar:** aprovação integrada, atomicidade, snapshot idempotente e limites da entrega.
- **Por quê:** Encerrar M02.04 sem declarar Kafka, autorização, limpeza agendada ou logs de banco resolvidos.
- **Onde:** [README](../README.md), [roadmap](07-ROADMAP.md), [ADR-018](adr/ADR-018-outbox-e-idempotencia.md). Commit `114e0ea`; referência Git confirmada, sem atribuir aprovação individual de CI.

### 74. Rastreabilidade e organização do estudo técnico — 12/12/2026

- **Revisar:** links navegáveis, base original versus revisão atual, conceitos explícitos e referências aos encerramentos posteriores.
- **Por quê:** Preparar revisão e futura apostila sem apagar problemas, pendências históricas ou ordem das implementações.
- **Onde:** [roteiro técnico](10-ROTEIRO.md) e [progresso](08-PROGRESSO.md). Commit `38448ac`; referência Git confirmada, sem atribuir aprovação individual de CI.

### 75. OpenAPI, Swagger e contratos REST executáveis — 12/12/2026

- **Revisar:** OpenAPI 3.1, onze operações, DTOs/validação, JWT, headers, erros e Springdoc isolado.
- **Por quê:** Preparar contrato verificável sem publicar Swagger/API ou simular segurança produtiva.
- **Onde:** [OpenAPI](contracts/colaborador-v1.openapi.json), [notas](contracts/README.md), [POM](../colaborador-service/pom.xml), ContratoRestTest. Commit `a5d21a4`; referência Git confirmada, sem atribuir aprovação individual de CI.

### 76. Semântica HTTP, versionamento por ETag, validação de headers e ProblemDetail — 12/12/2026

- **Revisar:** ETag/If-Match estritos, chave UUID única, paginação sem fallback, erro sanitizado e JSON estrito.
- **Por quê:** Interpretar transporte sem mover concorrência para Controller ou enfraquecer as garantias do Service.
- **Onde:** [HeadersHttp](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/common/http/HeadersHttp.java), [PaginacaoHttp](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/common/http/PaginacaoHttp.java), [advice](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java), ContratosHttpTest/InfraestruturaHttpMvcTest. Commit `9041d15`; referência Git confirmada, sem atribuir aprovação individual de CI.

### 77. Spring MVC, REST Controllers, ResponseEntity e camada HTTP de setores — 12/12/2026

- **Revisar:** Controller fora do scan, DTOs, fluxo orquestrado no POST, Location relativo, ETag e If-Match.
- **Por quê:** Preparar cinco operações sem ativar administração desprotegida ou duplicar regras/transações.
- **Onde:** [SetorController](../colaborador-service/src/main/java/br/com/portalcolaborador/http/SetorController.java), [regressão normal](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [ADR-019](adr/ADR-019-http-isolado-e-contratos.md). Commit `1070a88`; referência Git confirmada, sem atribuir aprovação individual de CI.

### 78. Controllers de pessoas, identidade do ator, DTOs e integração com a camada de aplicação — 12/12/2026

- **Revisar:** DTOs por papel, Principal UUID, cadastros orquestrados, ETag/Location e no-store, sem rotas de atualização.
- **Por quê:** Preparar transporte com atomicidade preservada e sem ator arbitrário ou exposição antes da segurança real.
- **Onde:** [ColaboradorController](../colaborador-service/src/main/java/br/com/portalcolaborador/http/ColaboradorController.java), [GerenteController](../colaborador-service/src/main/java/br/com/portalcolaborador/http/GerenteController.java), [AtorHttp](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/common/http/AtorHttp.java). Commit `25d163d`; referência Git confirmada, sem atribuir aprovação individual de CI.

### 79. MockMvc, testes de contrato, Spring Security Test e preparação segura de APIs — 12/12/2026

- **Revisar:** controllers reais em slice MVC, política administrativa exclusivamente de teste, Principal oficial, contratos de corpo e geração OpenAPI independente do JSON normativo; erros, headers, serialização e privacidade.
- **Por quê:** Conferir transporte e contrato sem expor APIs desprotegidas, simular JWT produtivo ou repetir testes pesados locais.
- **Onde:** [CadastralControllersTest](../colaborador-service/src/test/java/br/com/portalcolaborador/http/CadastralControllersTest.java), [HttpMvcTestConfiguration](../colaborador-service/src/test/java/br/com/portalcolaborador/http/HttpMvcTestConfiguration.java), [ContratoRest.validarCorpo](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/contracts/ContratoRest.java), [diagnóstico de e-mail](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/contracts/CadastroEventContractTest.java). Commit `057733d`; referência Git confirmada, validação conforme progresso.

### 80. Encerramento do domínio cadastral e preparação dos contratos REST — 12/12/2026

- **Revisar:** domínio, atomicidade e contratos HTTP aprovados integradamente; controllers fora do scan.
- **Por quê:** Encerrar M02 sem confundir preparação de APIs com segurança produtiva.
- **Onde:** [roadmap](07-ROADMAP.md), [ADR-019](adr/ADR-019-http-isolado-e-contratos.md), [progresso](08-PROGRESSO.md). Commit `cf06469`; referência Git confirmada, validação conforme progresso.

### 81. Compatibilidade de contratos, validação de e-mail e garantia de integridade de eventos — 12/12/2026

- **Revisar:** NetworkNT em runtime, schema compilado e resolução classpath restrita; erro de entrada separado de falha estrutural.
- **Por quê:** Impedir cadastro orquestrado confirmado com evento incompatível, sem relaxar formatos ou perder pendências legadas.
- **Onde:** [ContratoCadastro](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/ContratoCadastro.java), [RegistroOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/RegistroOutbox.java), [schema oficial](../colaborador-service/src/main/resources/contracts/kafka/pessoa-cadastrada-v1-producer.schema.json), [testes](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/ContratoCadastroTest.java). Commit `f155c04`; referência Git confirmada, validação conforme progresso.

### 82. Spring Kafka, brokers, tópicos, partições, serialização e configuração do produtor — 12/12/2026

- **Revisar:** BOM Boot, StringSerializer, idempotência do produtor, ACK all, timeouts finitos e observação nativa.
- **Por quê:** Preparar envio desacoplado sem provisionar tópicos duplicados nem vincular disponibilidade cadastral ao broker.
- **Onde:** [POM](../colaborador-service/pom.xml), [application.yml](../colaborador-service/src/main/resources/application.yml), [KafkaProducerConfiguration](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/KafkaProducerConfiguration.java), [operação](09-OPERACAO.md). Commit `0f9ef1e`; referência Git confirmada, validação conforme progresso.

### 83. Concorrência entre réplicas, SKIP LOCKED, leases, fencing e recuperação — 12/12/2026

- **Revisar:** claim individual em transação curta, relógio PostgreSQL, token UUID e updates condicionais; V5 aditiva.
- **Por quê:** Recuperar workers sem perda de eventos ou locks durante Kafka; proteger retenção em todos estados incertos.
- **Onde:** [V5](../colaborador-service/src/main/resources/db/migration/V5__publicacao_outbox.sql), [AquisicoesOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/AquisicoesOutbox.java), [ADR-020](adr/ADR-020-outbox-publicacao-recuperavel.md). Commit `c887ad7`; referência Git confirmada, validação conforme progresso.

### 84. KafkaTemplate, ACK, chave de particionamento, entrega at-least-once e idempotência do produtor — 12/12/2026

- **Revisar:** snapshot original, future do KafkaTemplate, ACK real, timeout incerto e confirmação condicional; transações separadas.
- **Por quê:** Evitar perda entre PostgreSQL e Kafka sem prometer exactly-once; manter identidade nas repetições.
- **Onde:** [PublicadorOutbox.publicar](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/PublicadorOutbox.java), [testes unitários](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/PublicadorOutboxTest.java), [ADR-020](adr/ADR-020-outbox-publicacao-recuperavel.md). Commit `d6c348f`; referência Git confirmada, validação conforme progresso.

### 85. Scheduling, Polling Publisher, backoff exponencial, jitter, retenção e métricas — 12/12/2026

- **Revisar:** fixedDelay, claim individual, execução limitada, jitter, limpeza em lotes e métricas de baixa cardinalidade.
- **Por quê:** Evitar perda, loops agressivos e vazamento de dados; automatizar retenção sem remover pendências.
- **Onde:** [PollingOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/PollingOutbox.java), [AgendamentoOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/AgendamentoOutbox.java), [BackoffOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/BackoffOutbox.java), [MetricasOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/MetricasOutbox.java), [operação](09-OPERACAO.md). Commit `882cd9a`; referência Git confirmada, validação conforme progresso.

### 86. Testcontainers Kafka, testes distribuídos, recuperação, duplicidade e falhas de comunicação — 12/12/2026

- **Revisar:** PostgreSQL/broker reais, pausa do broker, SKIP LOCKED, fencing, ACK incerto, falha pós-ACK e migração V4→V5; schema e W3C reais.
- **Por quê:** Comprovar durabilidade/recuperação e proteção de dados sem confundir idempotência Kafka com exactly-once distribuído.
- **Onde:** [KafkaOutboxIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/KafkaOutboxIT.java), [PublicadorOutboxTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/PublicadorOutboxTest.java), [PollingOutboxTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/PollingOutboxTest.java), [V5](../colaborador-service/src/main/resources/db/migration/V5__publicacao_outbox.sql), [ADR-020](adr/ADR-020-outbox-publicacao-recuperavel.md). Commit `af8c32b`; run `49002419813`, tentativa 1, falhou na compilação dos testes; correção no item 87.

### 87. Compatibilidade de tipos, injeção de dependências e composição de testes de integração — 12/12/2026

- **Revisar:** distinção entre MeterRegistry e MetricasOutbox; bean real injetado no construtor do polling de teste; revisão estática das demais instanciações.
- **Por quê:** corrigir compilação preservando asserções de privacidade e integridade do legado. A instância independente isola o limitador de alertas do estado compartilhado entre testes, sem substituir dependências reais ou alterar produção.
- **Onde:** [KafkaOutboxIT.shouldRetainAndAlertInvalidLegacyEventWithoutPublishingOrLeakingPersonalData](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/KafkaOutboxIT.java), [PollingOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/outbox/PollingOutbox.java), [PollingOutboxTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/PollingOutboxTest.java). Commit `74edecd`; compilação e 349 testes aprovados no run `49004504344`, tentativa 1, conforme mentor; Trivy reprovou dependências e SonarQube não executou. Correção no item 88.

### 88. Dependências transitivas do Kafka, bibliotecas de compressão, análise de vulnerabilidades e gerenciamento de versões Maven — 12/12/2026

- **Revisar:** cadeia Kafka Clients → LZ4/Snappy runtime, advisories oficiais e overrides pontuais via dependencyManagement com propriedades locais explícitas; distinguir resolução declarada de validação no CI.
- **Por quê:** corrigir três CVEs HIGH reportados pelo Trivy sem atualizar a stack Kafka inteira, excluir bibliotecas ou reduzir gates; retirar overrides quando o gerenciamento oficial corrigido for efetivamente adotado e validado.
- **Onde:** [POM — dependencyManagement](../colaborador-service/pom.xml), [README — versões, fontes e remoção](../README.md#correção-das-bibliotecas-de-compressão-transitivas-do-kafka), [progresso](08-PROGRESSO.md). Commit `16ea815` confirmado; remediação e compatibilidade efetiva aguardam CI.

### 89. Encerramento da publicação confiável de eventos Kafka — 12/12/2026

- **Revisar:** 349 testes/gates integrados, recuperação e limites at-least-once; histórico de correções e overrides temporários.
- **Por quê:** Encerrar publicação sem confundir produtor aprovado com consumo/segurança produtiva.
- **Onde:** [roadmap](07-ROADMAP.md), [ADR-020](adr/ADR-020-outbox-publicacao-recuperavel.md), [progresso](08-PROGRESSO.md). Commit `708fc1a` confirmado; validação nova aguardando CI.

### 90. Microsserviços independentes, isolamento de bancos e fundação Spring Boot — 12/12/2026

- **Revisar:** aplicação/Wrapper/Dockerfile próprios, profiles, Hikari/JPA/Flyway, ECS/W3C e Actuator restrito.
- **Por quê:** Separar identidade e cadastro sem módulo compartilhado, dependências de domínio desnecessárias ou acesso cruzado.
- **Onde:** [POM](../identidade-service/pom.xml), [aplicação](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/IdentidadeServiceApplication.java), [configuração](../identidade-service/src/main/resources/application.yml), [Dockerfile](../identidade-service/Dockerfile), [teste inicial](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/IdentidadeServiceApplicationIT.java). Commit `a70c8ea` confirmado; validação nova aguardando CI.

### 91. Monorepo, pipelines independentes, agregação de cobertura e qualidade contínua — 12/12/2026

- **Revisar:** dois builds/relatórios/imagens, cache Maven conjunto e scopes Docker distintos; uma análise Sonar após gates.
- **Por quê:** Validar o monorepo inteiro sem colisão de artefatos/caches ou sobrescrita concorrente do projeto Sonar.
- **Onde:** [workflow](../.github/workflows/colaborador-ci.yml), [agregador](../pom-sonar.xml), [POM identidade](../identidade-service/pom.xml), [operação](09-OPERACAO.md). Commit `da363b7` confirmado; validação nova aguardando CI.

### 92. Modelagem de identidade, estados de conta, invariantes e fences de segurança — 12/12/2026

- **Revisar:** Conta UUID/@Version, snapshot/ativação/restrições separados, unicidade e âncora bloqueável anterior à conta.
- **Por quê:** Provisionamento não pode remover bloqueio prévio ou conceder acesso pelo ATIVO cadastral.
- **Onde:** [Conta](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/conta/Conta.java), [ProtecaoPessoa](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/conta/ProtecaoPessoa.java), [V1](../identidade-service/src/main/resources/db/migration/V1__criar_contas_e_protecoes.sql), [ADR-021](adr/ADR-021-identidade-inbox-e-provisionamento.md). Commit `934e21a` confirmado; validação nova aguardando CI.

### 93. Inbox Pattern, deduplicação, hashing, constraints e idempotência do consumidor — 12/12/2026

- **Revisar:** PK eventId/UNIQUE pessoa-versão, reserva atômica, SHA-256 determinístico dos campos conhecidos e MANDATORY.
- **Por quê:** Distinguir repetição equivalente de identidade divergente sem continuar transação abortada ou persistir payload pessoal extra.
- **Onde:** [Inbox](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/inbox/Inbox.java), [ConteudoCanonico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/inbox/ConteudoCanonico.java), [V2](../identidade-service/src/main/resources/db/migration/V2__criar_inbox.sql), [ADR-021](adr/ADR-021-identidade-inbox-e-provisionamento.md). Commit `f12ea1d` confirmado; validação nova aguardando CI.

### 94. Provisionamento de contas, consistência eventual, atomicidade Inbox e regras de segurança — 12/12/2026

- **Revisar:** validação local assertiva, âncora, reserva Inbox e conta PENDENTE na mesma transação; restrições consultadas/preservadas.
- **Por quê:** Criar conta única sem conceder acesso, sobrescrever estado ou iniciar convite antes dos mecanismos previstos.
- **Onde:** [ProvisionamentoContas](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/provisionamento/ProvisionamentoContas.java), [ContratoCadastro](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/provisionamento/ContratoCadastro.java), [testes PostgreSQL](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/IdentidadeServiceApplicationIT.java), [contrato](contracts/README.md). Commit `4e35154` confirmado; validação nova aguardando CI.

### 95. KafkaListener, consumer groups, offsets, acknowledgments e processamento at-least-once — 12/12/2026

- **Revisar:** consumo textual individual, chave UUID/pessoaId, commit local antes de retorno, AckMode.RECORD e parada nativa fail-closed.
- **Por quê:** Não perder registros ao esgotar retry padrão nem confirmar offset antes da atomicidade PostgreSQL.
- **Onde:** [CadastroListener](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/CadastroListener.java), [ConsumerConfiguration](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/ConsumerConfiguration.java), [configuração](../identidade-service/src/main/resources/application.yml), [operação](09-OPERACAO.md). Commit `63fe703` confirmado; validação nova aguardando CI.

### 96. Testes entre microsserviços, integração Kafka real, offsets, duplicidade e consistência eventual — 12/12/2026

- **Revisar:** PostgreSQL/Kafka reais, reserva concorrente, rollback, offsets, janela pós-commit e duas aplicações em JVMs/bancos separados.
- **Por quê:** Comprovar provisão durável e repetição idempotente sem dependência produtiva entre serviços ou endpoint de bypass.
- **Onde:** [KafkaConsumerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaConsumerIT.java), [testes de domínio](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/IdentidadeServiceApplicationIT.java), [harness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [fixture sem HTTP](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/integration/CadastroPublicacaoFixture.java), [workflow](../.github/workflows/colaborador-ci.yml), [ADR-021](adr/ADR-021-identidade-inbox-e-provisionamento.md). Commit `bdd58be`; run `49143256999`, tentativa 1: 349 testes do colaborador aprovados, compilação dos testes da identidade falhou; correção no item 97.

### 97. AutoCloseable, try-with-resources e gerenciamento do ciclo de vida de recursos — 13/12/2026

- **Revisar:** contrato AutoCloseable exigido por try-with-resources; instanciação de SimpleMeterRegistry antes do try e close explícito em finally, inclusive quando asserções falham.
- **Por quê:** adequar o teste à API gerenciada sem trocar dependências ou reduzir verificações de contadores, sanitização e privacidade; ter close não implica implementar AutoCloseable.
- **Onde:** [CadastroListenerTest.shouldCountSuccessOnlyAfterServiceReturnsAndSanitizePersistenceFailure](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/kafka/CadastroListenerTest.java), [progresso](08-PROGRESSO.md). Commit `ab45910`; compilação corrigida no run `49146960092`, tentativa 1; teste do listener apresentou erro de restubbing, corrigido no item 98.

### 98. Mockito, stubbing, thenThrow, doThrow e reconfiguração de mocks — 13/12/2026

- **Revisar:** when avalia a chamada ao mock antes de configurar o novo comportamento; doThrow().when() reconfigura exceções sem executar o stubbing anterior. Fechamento do registry preservado; cleanup independente dos processos do harness em finally encadeados.
- **Por quê:** permitir testar a segunda falha do listener sem disparar a exceção durante a preparação, mantendo contadores/sanitização; não abandonar outros recursos se uma etapa de encerramento falhar.
- **Onde:** [CadastroListenerTest.shouldCountSuccessOnlyAfterServiceReturnsAndSanitizePersistenceFailure](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/kafka/CadastroListenerTest.java), [ProvisionamentoDistribuidoIT — cleanup](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [progresso](08-PROGRESSO.md). Commit `6bec67b`; run `49147972158` aprovou os testes unitários, mas detectou timeout incompatível no AdminClient; correção no item 99.

### 99. Configuração de timeouts Kafka e validação de clientes — 13/12/2026

- **Revisar:** default.api.timeout.ms de 10000 ms e request.timeout.ms de 5000 ms definidos explicitamente nos dois AdminClients; relações entre timeouts, validação executada e revisão do Bloco06.
- **Por quê:** impedir ConfigException antes das verificações de offsets; o timeout total da API não pode ser menor que o timeout de requisição. Corrigir ambas as ocorrências sem reduzir asserções.
- **Onde:** [KafkaConsumerIT.offset](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaConsumerIT.java), [ProvisionamentoDistribuidoIT](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [progresso](08-PROGRESSO.md). Commit `05c7709`; validação local completa aprovada nesta revisão (ver item 101 e progresso); aprovação integrada remota pendente.

### 100. Recursos das JVMs independentes e isolamento do harness — 13/12/2026

- **Revisar:** ProcessBuilder com ambiente limpo e limites explícitos por JVM filha (heap 256 MiB, metaspace 192 MiB e 2 CPUs); diretório temporário herdado exclusivamente da propriedade java.io.tmpdir do executor.
- **Por quê:** JAVA_TOOL_OPTIONS do Maven não alcança processos com environment.clear(); limitar apenas a JVM de testes não controla as aplicações independentes. Preservar isolamento de credenciais e evitar temporários em tmpfs quando o executor usa disco.
- **Onde:** [ProvisionamentoDistribuidoIT.start](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [progresso](08-PROGRESSO.md). Commit `bf557b5`; execução distribuída aprovada localmente (ver item 101 e progresso). Nenhum parâmetro JVM produtivo foi alterado.

### 101. Propagação real de trace e revisão integrada do Bloco06 — 13/12/2026

- **Revisar:** asserção vinculada ao log estruturado do CadastroListener exige o traceId da publicação e spanId, evitando sucesso apenas por logs do produtor. Revisão de transações/offsets, clientes, mocks, recursos, JVMs independentes e pipeline; compilação, suítes e harness executados sequencialmente.
- **Por quê:** comprovar a propagação W3C até o consumidor real e validar funcionalmente a integração antes do push, com limites de memória, sem substituir execução por revisão estática ou antecipar aprovação dos gates remotos.
- **Onde:** [KafkaConsumerIT.shouldCommitBeforeOffsetStopOnRealFailureAndRecoverWithoutDuplicateEffects](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaConsumerIT.java), [harness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [listener](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/CadastroListener.java), [pipeline](../.github/workflows/colaborador-ci.yml), [relatório de validação](08-PROGRESSO.md). Commit `16032bc`. Validação local aprovada: 349 testes cadastrais, 21 de identidade e 1 distribuído; M03.02 aguarda CI integrado.

### 102. Encerramento da M03.02 — 13/12/2026

- **Revisar:** aprovação integrada de Conta, Inbox, consumidor e harness independente;371 testes e gates remotos aprovados.
- **Por quê:** encerrar o provisionamento de conta pendente sem confundir com ativação ou autorização.
- **Onde:** [ADR-021](adr/ADR-021-identidade-inbox-e-provisionamento.md), [roadmap](07-ROADMAP.md), [progresso](08-PROGRESSO.md). Commit `06a5739`; CI integrado pendente.

### 103. Política permanente de validação local — 13/12/2026

- **Revisar:** revisão preventiva, compilação, testes locais por commit e suíte integrada final; execução sequencial monitorada em disco.
- **Por quê:** detectar incompatibilidades e falhas funcionais antes do push sem sobrecarregar o notebook ou substituir gates remotos.
- **Onde:** [AGENTS §9](../AGENTS.md), [progresso](08-PROGRESSO.md). Commit `0d2b89a`; CI integrado pendente.

### 104. Classificação segura de falhas e política de retry bloqueante — 13/12/2026

- **Revisar:** classificação por tipos/SQLSTATE recuperável, exceção sanitizada sem causa e DefaultErrorHandler com BackOff exponencial1/2/4segundos (3 retries), teto5; desconhecidas não descartadas.
- **Por quê:** não tratar RuntimeException arbitrária como recuperável nem expor SQL ao Kafka; compor a política com recuperação durável antes de substituir a parada intermediária.
- **Onde:** [ClassificacaoFalhas](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/ClassificacaoFalhas.java), [PoliticaRetry](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/PoliticaRetry.java), [testes](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/kafka/PoliticaRetryTest.java). Commit `40eeb9a`; CI integrado pendente.

### 105. Quarentena durável e identidade de transporte — 13/12/2026

- **Revisar:** migrationV3 aditiva, âncora por pessoa, ocorrência imutável por tópico/partição/offset, material limitado/allowlisted, suspensão e auditoria persistentes; guarda de provisionamento/elegibilidade.
- **Por quê:** preservar recuperação sem remover fences, sem conta prévia e sem depender de Redis/memória; material inseguro não autoriza avanço de offset.
- **Onde:** [V3](../identidade-service/src/main/resources/db/migration/V3__criar_quarentena_e_recuperacao.sql), [QuarentenaStore](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/quarentena/QuarentenaStore.java), [MaterialEvento](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/quarentena/MaterialEvento.java), [QuarentenaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java), [ADR-022](adr/ADR-022-kafka-quarentena-e-recuperacao.md). Commit `aba9314`; CI integrado pendente.

### 106. Publicação DLT confirmada e sanitizada — 13/12/2026

- **Revisar:** ProducerRecord novo somente com metadados allowlisted; ACK real fora da transação e confirmação PostgreSQL em nova transação; idempotência da ocorrência.
- **Por quê:** preservar offset até a confirmação durável e tolerar duplicata na janela pós-ACK, sem copiar payload/headers/SQL para DLT.
- **Onde:** [PublicadorDlt](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/quarentena/PublicadorDlt.java), [testes unitários](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/quarentena/PublicadorDltTest.java), [KafkaConsumerIT.shouldPublishOnlySanitizedMetadataAndConfirmRealDltAck](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaConsumerIT.java), [configuração](../identidade-service/src/main/resources/application.yml). Commit `e0db7a2`; CI integrado pendente.

### 107. Recuperação operacional restrita e auditoria durável — 13/12/2026

- **Revisar:** profile exclusivo sem web/listener/Flyway, auditoriaV4, lotes100 em READ_COMMITTED, âncora e reuso de ProvisionamentoContas/Inbox; UUID de operação idempotente.
- **Por quê:** reconciliar material original sem editar eventos ou retirar fences; responsável é metadado, autorização permanece externa IAM/OS. Implementado antes da troca do handler por dependência dos testes de regressão.
- **Onde:** [RecuperacaoOperacional](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/RecuperacaoOperacional.java), [TransacaoRecuperacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/TransacaoRecuperacao.java), [RecuperacaoCli](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/RecuperacaoCli.java), [V4](../identidade-service/src/main/resources/db/migration/V4__auditar_tentativas_recuperacao.sql), [runbook](09-OPERACAO.md), [QuarentenaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java). Commit `0ba03c7`; CI integrado pendente.

### 108. Eventos pendentes, isolamento e retry integrado ao consumidor — 13/12/2026

- **Revisar:** DefaultErrorHandler, tipos seguros distintos, seek/pause nativos, guarda durável no consumo/assignment, V5 de histórico, TransactionTemplate por entrega e retenção sem efeitos de agregados em quarentena.
- **Por quê:** substituir a parada intermediária sem liberar offsets antes de quarentena/ACK/confirmação; preservar falha original se rollback JPA também falhar; permitir outros agregados/partições.
- **Onde:** [TratamentoKafka](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/TratamentoKafka.java), [FluxoCadastroKafka](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/FluxoCadastroKafka.java), [V5](../identidade-service/src/main/resources/db/migration/V5__preservar_incidentes_particao.sql), [KafkaResilienciaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaResilienciaIT.java), [KafkaMaterialInseguroIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaMaterialInseguroIT.java), [QuarentenaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java), [ADR-022](adr/ADR-022-kafka-quarentena-e-recuperacao.md). Commit `720f771`; CI integrado pendente.

### 109. Observabilidade, alertas sanitizados e revisão da recuperação — 13/12/2026

- **Revisar:** Micrometer Counter/Gauge sem labels pessoais, RetryListener, alertas limitados a30s por código, idades em UTC/segundos; parâmetros CLI sanitizados, motivos de rejeição duráveis e conferência de material/transporte antes de liberar partição.
- **Por quê:** observar retry/quarentena/DLT sem dados pessoais, não liberar material irrecuperável e informar motivos seguros; testes incluem encerramento forçado do próprio processo operacional e repetição com o mesmo UUID/eventId.
- **Onde:** [MetricasResiliencia](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/MetricasResiliencia.java), [TratamentoKafka](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/TratamentoKafka.java), [RecuperacaoOperacional.particao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/RecuperacaoOperacional.java), [QuarentenaStore.conferirRetomada](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/quarentena/QuarentenaStore.java), [RecuperacaoCli](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/RecuperacaoCli.java), [MetricasResilienciaTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/kafka/MetricasResilienciaTest.java), [QuarentenaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java). Commit `f92803e`; CI integrado pendente.

### 110. Validação integrada e documentação final da M03.03 — 13/12/2026

- **Revisar:** compilação, unitários, integrações PostgreSQL/Kafka e harness entre aplicações/bancos independentes; relatórios Surefire/Failsafe/JaCoCo, schemas, XML/YAML, shell e workflow conferidos.
- **Por quê:** liberar somente código executado e aprovado localmente, preservando gates remotos e histórico de falhas; retomar após limite de utilização sem reconstruir trabalho válido.
- **Onde:** [testes Kafka](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaResilienciaIT.java), [recuperação](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java), [harness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [ADR-022](adr/ADR-022-kafka-quarentena-e-recuperacao.md), [runbook](09-OPERACAO.md), [progresso](08-PROGRESSO.md). Commit `ea5042e`; CI integrado pendente.

### 111. AutoCloseable, try-with-resources e simplificação do fluxo de controle — 13/12/2026

- **Revisar:** Consumer AutoCloseable, fechamento único nativo limitado a30s, Iterator sobre o primeiro registro do poll e remoção do laço/break redundantes; testes de sucesso, offset inválido e falha com auditoria. Revisão correlata migra consumidores de teste para CloseOptions e explicita asserções de contrato.
- **Por quê:** corrigir S2095/S1751 sem avançar sobre registro inválido, confirmar offsets ou remover validações; corrigir também S2699 consultado na API pública, preservando o teste e o contrato.
- **Onde:** [RecuperacaoOperacional.particao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/RecuperacaoOperacional.java), [RecuperacaoOperacionalTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/quarentena/RecuperacaoOperacionalTest.java), [ContratoCadastroTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/ContratoCadastroTest.java), [runbook](09-OPERACAO.md). Commit `d7dcda0`; Aprovação integrada confirmada no item112 (d7dcda0/run49183866657).

### 112. Encerramento da M03.03 — 13/12/2026

- **Revisar:** retry, quarentena durável, DLT sanitizada, recuperação e observabilidade aprovados no CI integrado.
- **Por quê:** encerrar resiliência sem confundir conta pendente com acesso concedido.
- **Onde:** [ADR-022](adr/ADR-022-kafka-quarentena-e-recuperacao.md), [roadmap](07-ROADMAP.md). Commit `676cf95`; CI integrado pendente.

### 113. Dependências e configuração segura de convites — 13/12/2026

- **Revisar:** Spring Security Crypto7.1.3, Starter Mail4.1.3/Angus2.0.5 gerenciados pelo BOM; propriedades externas, validação fail-closed de origem/chave/SMTP e relógioUTC.
- **Por quê:** usar BCrypt sem filtros HTTP, SMTP nativo com timeouts e nenhuma chave padrão; teste usa chave aleatória descartável.
- **Onde:** [pom](../identidade-service/pom.xml), [ConfiguracaoConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/ConfiguracaoConvites.java), [teste](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/convite/ConfiguracaoConvitesTest.java). Commit `dd4d931`; CI integrado pendente.

### 114. Política de senhas e BCrypt — 13/12/2026

- **Revisar:** DelegatingPasswordEncoder/{bcrypt}, salt aleatório, custo12, mínimo15 pontos de código e máximo72bytes UTF-8, lista local100mil hashes públicos; char[] de entrada sem toString pessoal.
- **Por quê:** rejeitar senhas fracas sem serviços externos, normalização, truncamento ou composição artificial; BCrypt é maduro, Argon2id permanece alternativa documentada.
- **Onde:** [Senhas](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/Senhas.java), [SenhasTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/convite/SenhasTest.java), [proveniência da lista](../identidade-service/src/main/resources/security/README.md), [ADR-023](adr/ADR-023-credenciais-convites-e-notificacoes.md). Commit `66c5d27`; CI integrado pendente.

### 115. Persistência e ciclo de vida dos tokens — 13/12/2026

- **Revisar:** V6, credencial única por conta, constraint diferida de estado, tokens256bits/Base64URL canônico, SHA-256, finalidade/expiração/estados explícitos e índice parcial semNOW().
- **Por quê:** garantir uma credencial por conta ativa e nenhum acesso pendente; impedir tokens ativos concorrentes sem índices temporais inválidos.
- **Onde:** [V6](../identidade-service/src/main/resources/db/migration/V6__criar_credenciais_e_tokens.sql), [Tokens](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/Tokens.java), [TokensTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/convite/TokensTest.java), [integração](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/IdentidadeServiceApplicationIT.java). Commit `337e3d6`; CI integrado pendente.

### 116. Criptografia autenticada do material temporário — 13/12/2026

- **Revisar:** AES-256-GCM Java21, nonce96bits/tag128bits, AAD por notificação/conta/token/finalidade/versão e chaves externas versionadas; leitura de versões anteriores explícitas.
- **Por quê:** permitir SMTP assíncrono sem token em claro no banco; adulteração de cifra/nonce/AAD interrompe uso com erro sanitizado.
- **Onde:** [CriptografiaConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/CriptografiaConvites.java), [teste](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/convite/CriptografiaConvitesTest.java), [ADR-023](adr/ADR-023-credenciais-convites-e-notificacoes.md). Commit `e74a750`; CI integrado pendente.

### 117. Outbox de notificações e integração atômica com provisionamento — 13/12/2026

- **Revisar:** V7, token e notificação cifrada/única por convite, EmissorConvites MANDATORY, auditoria e elegibilidade sob âncora; recuperação parcial sem convite e emissão só após reconciliação.
- **Por quê:** não perder convite entre commit e envio nem liberar conta restrita; persistir Inbox/Conta/token/fila juntos e reutilizar o mesmo convite nas retentativas.
- **Onde:** [EmissorConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/EmissorConvites.java), [ProvisionamentoContas](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/provisionamento/ProvisionamentoContas.java), [TransacaoRecuperacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/TransacaoRecuperacao.java), [V7](../identidade-service/src/main/resources/db/migration/V7__criar_notificacoes_convite.sql). Commit `bc9846c`; CI integrado pendente.

### 118. SMTP, Mailpit, polling e retentativas — 13/12/2026

- **Revisar:** JavaMailSender, filaSKIP LOCKED, lease/fencing, até4 tentativas, backoff5/10/20s com teto60s, cancelamento/expiração e descarte de cifra terminal; agendamento nativo fora de test/recuperacao.
- **Por quê:** enviar fora de transação sem perder convite ou aceitar confirmação de worker antigo; tolerar duplicação física após ACK SMTP incerto.
- **Onde:** [FilaConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/FilaConvites.java), [EnvioConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/EnvioConvites.java), [AgendaConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/AgendaConvites.java), [ConvitesIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ConvitesIT.java). Commit `9010a66`; CI integrado pendente.

### 119. Ativação transacional de contas — 13/12/2026

- **Revisar:** AtivacaoContas valida token/senha e calcula BCrypt fora do lock; TransacaoAtivacao relê sob âncora, grava credencial/ATIVA/consumo/cancelamento/auditoria atomicamente.
- **Por quê:** não ativar por token expirado/revogado/reutilizado nem remover restrições; falha de credencial não pode consumir convite parcialmente.
- **Onde:** [AtivacaoContas](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/AtivacaoContas.java), [TransacaoAtivacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/TransacaoAtivacao.java), [ConvitesIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ConvitesIT.java). Commit `bfa5979`; CI integrado pendente.

### 120. Reenvio, revogação e concorrência de ativação — 13/12/2026

- **Revisar:** reemissão normaliza e-mail, revoga/cancela sob a mesma âncora e retorna resultado genérico; testes com executores, latches, transações independentes e timeouts finitos.
- **Por quê:** impedir duas ativações ou múltiplos convites válidos, preservar fences e inutilizar tokens antigos sem expor existência da conta.
- **Onde:** [EmissorConvites.reenviar](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/EmissorConvites.java), [TransacaoAtivacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/TransacaoAtivacao.java), [ConvitesIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ConvitesIT.java). Commit `01465a2`; CI integrado pendente.

### 121. Auditoria, observabilidade e revisão de segurança transacional — 13/12/2026

- **Revisar:** contadores pós-commit, gauges de pendência/idade, Observation nativa, alertas limitados30s, SMTP fora de transação, BCrypt com Propagation.NEVER e V8 de material/lease integrais.
- **Por quê:** não contar rollback como sucesso nem expor dados pessoais; impedir SMTP segurando conexão/lock, revalidar destinatário, preservar quarentena parcial e integridade da fila.
- **Onde:** [MetricasConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/MetricasConvites.java), [AuditoriaConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/AuditoriaConvites.java), [V8](../identidade-service/src/main/resources/db/migration/V8__reforcar_material_e_lease_das_notificacoes.sql), [ConvitesIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ConvitesIT.java), [QuarentenaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java). Commit `e711dc3`; CI integrado pendente.

### 122. Revisão de falhas, offsets e auditoria segura de rejeições — 13/12/2026

- **Revisar:** RegistroConviteException sem causaSQL, suspensão conservadora de partição por falha interna da fila, classificaçãoSMTP por tipos/endereço inválido, V9 de rejeições anônimas e material binário sem toString de conteúdo.
- **Por quê:** não confirmar offset por convite não persistido, não confundir falha operacional com evento inválido, nem repetir SMTP para destinatário comprovadamente inválido; registrar rejeições sem token ou conta presumida.
- **Onde:** [EmissorConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/EmissorConvites.java), [ClassificacaoFalhas](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/kafka/ClassificacaoFalhas.java), [EnvioConvites](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/EnvioConvites.java), [V9](../identidade-service/src/main/resources/db/migration/V9__auditar_ativacoes_rejeitadas_sem_dados_sensiveis.sql), [KafkaResilienciaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/KafkaResilienciaIT.java). Commit `549c3ae`; CI integrado pendente.

### 123. Validação integrada de convites e ativação entre microsserviços — 13/12/2026

- **Revisar:** harness PostgreSQL/Kafka/SMTP reais, reinício da identidade com fila pendente, MailpitAPI e ativação interna por launcher exclusivo de teste; compilação, suítes completas e relatórios conferidos.
- **Por quê:** comprovar cadastro→Outbox→Kafka→Conta/Inbox/convite→SMTP→ativação sem endpoint de bypass, dependência produtiva entre serviços ou perda de evidência após interrupção.
- **Onde:** [harness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [AtivacaoFixture](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/integration/AtivacaoFixture.java), [ConvitesIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ConvitesIT.java), [ADR-023](adr/ADR-023-credenciais-convites-e-notificacoes.md), [operação](09-OPERACAO.md). Commit `a350472`; CI integrado posteriormente aprovado conforme item124 (origem mentor).

### 124. Encerramento da M03.04 — 14/12/2026

- **Revisar:** credenciais, convites cifrados, SMTP, ativação/reenvio e harness aprovados no estado integrado;457 testes e gates.
- **Por quê:** encerrar o incremento sem confundir ativação com login/JWT ou aprovação de produção.
- **Onde:** [ADR-023](adr/ADR-023-credenciais-convites-e-notificacoes.md), [progresso](08-PROGRESSO.md), [roadmap](07-ROADMAP.md). Commit `6b42797`; CI integrado pendente.

### 125. Controle persistente e migration do bootstrap — 14/12/2026

- **Revisar:** V6 no cadastro, linha única sem gerente prévio, SELECT FOR UPDATE, estados integrais/imutáveis após conclusão e auditoria por metadados.
- **Por quê:** serializar início em PostgreSQL sem depender deCOUNT/memória e sobreviver à retenção deOutbox, sem FKparaevento.
- **Onde:** [V6](../colaborador-service/src/main/resources/db/migration/V6__criar_controle_bootstrap.sql), [ControleBootstrap](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/bootstrap/ControleBootstrap.java), [BootstrapIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapIT.java). Commit `d540bd5`; CI integrado pendente.

### 126. Configuração protegida e profile exclusivo do bootstrap — 14/12/2026

- **Revisar:** leitura limitada de JSON/arquivo de chave com permissões0400/0440, DTO normalizado/validado, campos desconhecidos rejeitados e HMAC externo; EnvironmentPostProcessor/guarda de contexto antes do servidor.
- **Por quê:** impedir dados pessoais em argumentos/erros e rejeitar bootstrap combinado ou web antes de efeitos, sem chave fixa ou papel/situação arbitrários.
- **Onde:** [LeitorBootstrap](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/bootstrap/LeitorBootstrap.java), [ProtecaoProfileBootstrap](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/bootstrap/ProtecaoProfileBootstrap.java), [profile](../colaborador-service/src/main/resources/application-bootstrap.yml), [testes](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/ConfiguracaoBootstrapTest.java). Commit `af6db51`; CI integrado pendente.

### 127. Orquestração transacional do primeiro gerente — 14/12/2026

- **Revisar:** CadastrosComOutbox compartilhado com ComandosCadastrais, validação antes da transação, READ_COMMITTED e controle→domínio/setor→Outbox→registro→auditoria; HMAC de bytes canônicos existentes.
- **Por quê:** não fabricar ator HTTP, não duplicar regras nem depender da idempotência de7dias; toda criação deGERENTE serializa na linha, sem artificialmente bloquear componentes internos.
- **Onde:** [CadastrosComOutbox](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/application/CadastrosComOutbox.java), [TransacaoBootstrap](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/bootstrap/TransacaoBootstrap.java), [ServicoBootstrap](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/bootstrap/ServicoBootstrap.java), [PessoaService](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/service/PessoaService.java), [BootstrapIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapIT.java). Commit `9f0ca48`; CI integrado pendente.

### 128. Idempotência operacional, concorrência e auditoria do bootstrap — 14/12/2026

- **Revisar:** duas transações reais disputam o controle; replay permanente, assinatura divergente, rollback e retenção do Outbox.
- **Por quê:** comprovar exclusividade no PostgreSQL e independência da retenção HTTP e de eventos.
- **Onde:** [BootstrapIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapIT.java). Commit `447e192`; CI integrado pendente.

### 129. ApplicationRunner, códigos de saída e ciclo de vida não web — 14/12/2026

- **Revisar:** runner exclusivo lê arquivos protegidos, registra somente código sanitizado e encerra contexto pelo ponto de entrada; JVM real valida replay e rejeições.
- **Por quê:** fechar conexões e processo sem servidor ou publicação periódica no Job; sem System.exit no domínio.
- **Onde:** [BootstrapRunner](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapRunner.java), [main](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplication.java), [BootstrapProcessIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapProcessIT.java). Commit `93988dd`; CI integrado pendente.

### 130. Execução operacional local e complemento Compose — 14/12/2026

- **Revisar:** serviço opcional bootstrap sem build/portas, usuário10001, arquivos read-only e runbook de pré-condições, replay e falhas.
- **Por quê:** evitar inicialização automática e manter autorização externa e material privado fora do Git.
- **Onde:** [compose.bootstrap.yml](../compose.bootstrap.yml), [operação](09-OPERACAO.md). Commit `b09ec72`; CI integrado pendente.

### 131. Controle persistente e guarda transacional de continuidade administrativa — 14/12/2026

- **Revisar:** V10 cria singleton e auditoria; consulta de aptidão no primário; restrição administrativa adquire organização→pessoa e aplica efeito/auditoria na mesma transação.
- **Por quê:** evitar TOCTOU e duas restrições concorrentes eliminando todos os aptos; não usar sessão, cache ou igualdade artificial entre fences.
- **Onde:** [V10](../identidade-service/src/main/resources/db/migration/V10__criar_controle_administrativo.sql), [GerentesAptos](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/continuidade/GerentesAptos.java), [ContinuidadeAdministrativa](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/continuidade/ContinuidadeAdministrativa.java), [ContinuidadeIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ContinuidadeIT.java). Commit `ce591e5`; CI integrado pendente.

### 132. Ordem de locks, ativação e contenções técnicas — 14/12/2026

- **Revisar:** ativação adquire organização antes de pessoa após BCrypt; recuperação que remove quarentena segue a mesma ordem. Contenção técnica mantém caminho fail-closed independente.
- **Por quê:** evitar inversão de locks e não impedir isolamento de incidente para manter contagem administrativa.
- **Onde:** [TransacaoAtivacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/convite/TransacaoAtivacao.java), [TransacaoRecuperacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/recuperacao/TransacaoRecuperacao.java), [ProtecaoPessoa](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/conta/ProtecaoPessoa.java), [ADR-024](adr/ADR-024-bootstrap-e-continuidade-administrativa.md). Commit `ce591e5`; CI integrado pendente.

### 133. Concorrência de continuidade, restrições e observabilidade segura — 14/12/2026

- **Revisar:** corrida real de ativação/restrição, exclusão de quarentena ABERTA/RECUPERANDO e preservação de restrições; gauge de aptos sem identificadores, indisponibilidade comoNaN.
- **Por quê:** comprovar ordem de locks sem deadlock nos cenários testados e não representar falha de infraestrutura como zero gerentes.
- **Onde:** [ContinuidadeIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ContinuidadeIT.java), [ContinuidadeTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/continuidade/ContinuidadeTest.java), [MetricasContinuidade](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/continuidade/MetricasContinuidade.java), [ADR-024](adr/ADR-024-bootstrap-e-continuidade-administrativa.md). Commit `f9c7bc8`; CI integrado pendente.

### 134. Bootstrap distribuído, evolução de schema e validação integrada — 14/12/2026

- **Revisar:** JAR/ApplicationRunner real com arquivos protegidos, publicação por worker normal, Kafka, Conta/Inbox, Mailpit, ativação e gerente apto; replay após ativação sem duplicação. Compilação e suítes locais sequenciais.
- **Por quê:** comprovar fluxo operacional sem endpoint de bypass, reaproveitando contas/convites e preservando a jornada anterior, com recursos limitados.
- **Onde:** [harness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [AtivacaoFixture](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/integration/AtivacaoFixture.java), [BootstrapIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapIT.java), [BootstrapRunnerTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/bootstrap/BootstrapRunnerTest.java), [ContinuidadeIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/ContinuidadeIT.java), [ADR-024](adr/ADR-024-bootstrap-e-continuidade-administrativa.md). Commit `c67d1b5`; CI integrado pendente.

### 135. Encerramento da M03 — provisionamento, convite e bootstrap — 14/12/2026

- **Revisar:** aprovação integrada de c67d1b5/run49295505656, 488 testes e gates; fechamento M03.05/M03 e início limitado da M04.01.
- **Por quê:** distinguir a conclusão do provisionamento seguro de autenticação e autorização ainda não implementadas.
- **Onde:** [roadmap](07-ROADMAP.md), [ADR-024](adr/ADR-024-bootstrap-e-continuidade-administrativa.md), [progresso](08-PROGRESSO.md). Commit `ea81011`; CI integrado pendente.

### 136. Fundação da persistência de sessões e histórico de refresh tokens — 14/12/2026

- **Revisar:** V11 aditiva, UUID/FKs, TIMESTAMPTZ/Instant, hash SHA-256 único, constraints temporais e preservação de estados/histórico; records internos e repository JDBC com escrita MANDATORY.
- **Por quê:** preparar armazenamento autoritativo e testável sem implementar login, geração, rotação, reuse detection ou revogação por serviço. Limites configuráveis continuam na futura orquestração.
- **Onde:** [V11](../identidade-service/src/main/resources/db/migration/V11__criar_sessoes_e_refresh_tokens.sql), [SessoesRepository](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/SessoesRepository.java) (`inserir`, `buscar`, `historico`), [SessaoPersistida](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/SessaoPersistida.java), [RefreshTokenPersistido](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/RefreshTokenPersistido.java), [SessoesPersistenciaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesPersistenciaIT.java), [notas para futuro ADR](04-SEGURANCA.md#base-de-persistência--bloco-10a-notas-para-o-futuro-adr-de-autenticação). Commit `c3edcbf`; CI integrado pendente.

### 137. Spring Security Core, carregamento da identidade e authorities — 14/12/2026

- **Revisar:** Core7.1.3 gerenciado pelo Boot4.1.3, UserDetailsService JDBC no primário, principal protegido e ROLE_GERENTE/ROLE_COLABORADOR; V12 versiona alterações de credencial.
- **Por quê:** carregar identidade do servidor e preparar revalidação sem expor hash, entidade JPA ou ativar segurança HTTP.
- **Onde:** [POM](../identidade-service/pom.xml), [IdentidadesUserDetailsService](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/autenticacao/IdentidadesUserDetailsService.java), [principal](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/autenticacao/IdentidadeUserDetails.java), [V12](../identidade-service/src/main/resources/db/migration/V12__versionar_credenciais_para_revalidacao.sql), [testes](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/AutenticacaoCredenciaisIT.java). Commit `6ff4d55`; CI integrado pendente.

### 138. AuthenticationManager, DaoAuthenticationProvider e credenciais seguras — 14/12/2026

- **Revisar:** ProviderManager/DaoAuthenticationProvider com encoder existente, cache nulo, mitigação nativa de enumeração e apagamento de credenciais; serviço interno limita entrada e retorna snapshot minimizado.
- **Por quê:** comprovar credenciais e estados sem criar sessão, emitir tokens ou antecipar filtros HTTP; preparar revalidação transacional posterior.
- **Onde:** [ConfiguracaoAutenticacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/autenticacao/ConfiguracaoAutenticacao.java), [AutenticacaoCredenciais](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/autenticacao/AutenticacaoCredenciais.java), [snapshot](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/autenticacao/IdentidadeAutenticada.java), [testes unitários](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/autenticacao/AutenticacaoCredenciaisTest.java), [integração](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/AutenticacaoCredenciaisIT.java), [segurança](04-SEGURANCA.md). Commit `8595ff7`; CI integrado pendente.

### 139. Dependências JOSE e política criptográfica externa — 14/12/2026

- **Revisar:** spring-security-oauth2-jose7.1.3 e Nimbus10.9.1 pelo gerenciamento efetivo do Boot; política de emissorHTTPS/audiência/prazos e arquivo protegido.
- **Por quê:** usar mecanismos nativos, sem bibliotecaJWT paralela ou infraestruturaHTTP de autenticação.
- **Onde:** [POM](../identidade-service/pom.xml), [PoliticaTokens](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/PoliticaTokens.java), [ADR-025](adr/ADR-025-autenticacao-jwt-sessoes-e-refresh.md). Commit `0f53994`; CI integrado pendente.

### 140. Chaves RSA, kid e JWKS exclusivamente público — 14/12/2026

- **Revisar:** arquivo JWK0400/0440, RSA≥2048bits/RS256, kid único/ativo, desafio de assinatura para conferir o par e reconstrução de chaves públicas de rotação.
- **Por quê:** impedir fallback inseguro, vazamento privado e seleção ambígua; preparar integração futura sem endpointJWKS.
- **Onde:** [ChavesAssinatura](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinatura.java), [ConfiguracaoTokens](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ConfiguracaoTokens.java), [testes](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinaturaTest.java), [runbook de chaves](09-OPERACAO.md#chaves-de-assinatura-da-identidade--bloco10-integração-ainda-pendente). Commit `0f53994`; CI integrado pendente.

### 141. Emissão RS256 de Access Token com claims mínimas — 14/12/2026

- **Revisar:** NimbusJwtEncoder, kid ativo, at+jwt, sub/iss/aud/iat/exp/jti/sid/roles e ClockUTC; expiração limitada pela sessão e sem dados pessoais adicionais.
- **Por quê:** assinar com bibliotecas reais e preparar perfil inequívoco de usuário, sem antecipar Resource Server ou endpoint.
- **Onde:** [EmissorAccessToken](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/EmissorAccessToken.java), [resultado protegido](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/AccessTokenEmitido.java), [testes criptográficos](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/EmissorAccessTokenTest.java). Commit `40847cf`; CI integrado pendente.

### 142. Refresh opaco, entropia e proteção de material — 14/12/2026

- **Revisar:** SecureRandom256bits, Base64URL canônico sem padding, SHA-256 e representação interna com toString protegido, finalidade separada da ativação.
- **Por quê:** persistir somente hash e rejeitar entradas malformadas antes da consulta, sem cookies ou reutilização de convite.
- **Onde:** [TokensRefresh](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/TokensRefresh.java), [testes](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/sessao/TokensRefreshTest.java). Commit `83b3032`; CI integrado pendente.

### 143. Revisão de key_ops e proteção da serialização de segredos — 14/12/2026

- **Revisar:** operações RSA restritas a assinatura/verificação e SIGN obrigatório na chave ativa; campos secretos explicitamente ignorados também no acesso direto por Jackson.
- **Por quê:** rejeitar configuração incompatível e proteger representações internas durante a revisão integral da M04.01.
- **Onde:** [ChavesAssinatura](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinatura.java), [principal](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/autenticacao/IdentidadeUserDetails.java), [testes RSA](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinaturaTest.java). Commit `bf6a11c`; CI integrado pendente.

### 144. Criação transacional de sessões e revalidação da credencial — 14/12/2026

- **Revisar:** READ_COMMITTED, âncora da pessoa, releitura e locks da conta/credencial; sessão e hash do refresh persistidos antes da assinatura local e do commit. V13 associa a revisão global da credencial e invalida sessões legadas sem prova.
- **Por quê:** Impedir emissão baseada em snapshot antigo, reaproveitamento de revisão após substituição da credencial e resultados disponibilizados antes do commit.
- **Onde:** [TransacaoSessoes.criar](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/TransacaoSessoes.java), [EstadoSessoes](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/EstadoSessoes.java), [V13](../identidade-service/src/main/resources/db/migration/V13__proteger_ciclo_de_sessoes.sql), [SessoesSegurancaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesSegurancaIT.java). Commit a confirmar; CI pendente. Commit `dad4e23`; CI integrado pendente.

### 145. Rotação atômica e expiração deslizante dos refresh tokens — 14/12/2026

- **Revisar:** Consumo do hash anterior, sucessor único por sessão, renovação limitada ao prazo absoluto e Clock testável; rollback integral em falha de persistência ou assinatura.
- **Por quê:** Evitar dois refresh utilizáveis e preservar o token anterior quando a renovação não conclui.
- **Onde:** [TransacaoSessoes.renovar](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/TransacaoSessoes.java), [FluxoSessoes.renovar](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/FluxoSessoes.java), [SessoesRepository](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/SessoesRepository.java), [SessoesSegurancaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesSegurancaIT.java). Commit a confirmar; CI pendente. Commit `dad4e23`; CI integrado pendente.

### 146. Reuse detection e revogação confirmada antes da rejeição — 14/12/2026

- **Revisar:** Token consumido de sessão ainda válida revoga a família; resultado interno rejeitado atravessa o commit antes de virar CredenciaisInvalidasException.
- **Por quê:** Evitar rollback acidental da contenção e garantir que concorrência com o mesmo refresh não mantenha o sucessor válido.
- **Onde:** [ResultadoRenovacao](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/ResultadoRenovacao.java), [RevogacaoPersistente](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/RevogacaoPersistente.java), [FluxoSessoes](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/FluxoSessoes.java), [SessoesSegurancaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesSegurancaIT.java). Commit a confirmar; CI pendente. Commit `dad4e23`; CI integrado pendente.

### 147. Revogação, consulta autoritativa e contenções de segurança — 14/12/2026

- **Revisar:** Revogação individual/global idempotente, fence da conta contra prova autenticada anterior, consulta primária sem cache positivo e integração atômica com restrições e quarentena.
- **Por quê:** Impedir restauração de sessão após bloqueio/recuperação e manter isolamento entre contas; autorização HTTP permanece futura.
- **Onde:** [RevogacaoPersistente](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/RevogacaoPersistente.java), [EstadoSessoes.consultar](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/EstadoSessoes.java), [ProtecaoPessoa](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/conta/ProtecaoPessoa.java), [QuarentenaStore](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/quarentena/QuarentenaStore.java), [SessoesSegurancaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesSegurancaIT.java). Commit a confirmar; CI pendente. Commit `dad4e23`; CI integrado pendente.

### 148. Auditoria transacional e métricas pós-commit do ciclo de sessões — 14/12/2026

- **Revisar:** Auditoria por operação/código sem dados pessoais; métricas só após commit e falhas do sink sem alterar resultado já confirmado. Rejeições de revogação e falhas operacionais mantêm o tipo da operação.
- **Por quê:** Distinguir falha e sucesso sem contabilizar revogação rejeitada como concluída; provar rollback da segurança quando a persistência da auditoria falha.
- **Onde:** [AuditoriaSessoes](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/AuditoriaSessoes.java), [FluxoSessoes](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/FluxoSessoes.java), [MetricasSessoes](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/MetricasSessoes.java), [testes unitários](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/sessao/AuditoriaSessoesTest.java), [PostgreSQL](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesSegurancaIT.java). Commit a confirmar; CI pendente. Commit `378e3cf`; CI integrado pendente.

### 149. Configuração criptográfica nos processos operacionais de teste — 14/12/2026

- **Revisar:** Processos JVM de recuperação recebem emissor, audiência, kid e caminho da mesma chave RSA descartável do contexto de teste; nenhuma chave é gerada silenciosamente pela aplicação.
- **Por quê:** A validação completa revelou que as duas JVMs da regressão M03.03 não herdavam a nova configuração obrigatória; preservar inicialização fail-closed e asserções de rollback/encerramento.
- **Onde:** [QuarentenaIT.iniciarCli](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/QuarentenaIT.java), [configuração descartável](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/convite/ConfiguracaoTesteConvites.java). Commit a confirmar; revalidação/CI pendentes. Commit `c39d872`; CI integrado pendente.

### 150. Jornada distribuída com autenticação, JWT e sessões duráveis — 14/12/2026

- **Revisar:** Harness mantém bootstrap/cadastro→Outbox→Kafka→Conta/Inbox→Mailpit→ativação; fixture interna usa autenticação real, verifica RS256, reinicia contexto, renova, detecta reuse e revoga. Chaves descartáveis externas são compartilhadas somente pelos processos autorizados da identidade.
- **Por quê:** Comprovar continuidade da jornada sem endpoint de bypass, dependência produtiva entre serviços ou autoridade em memória; preservar bancos e aplicações independentes.
- **Onde:** [AtivacaoFixture](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/integration/AtivacaoFixture.java), [ProvisionamentoDistribuidoIT](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [ChavesHarness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ChavesHarness.java). Commit `a4e91e0`; validação local consolidada no item152 e resultado remoto registrado no item153.

### 151. Validação explícita do tipo de Access Token nas fixtures — 14/12/2026

- **Revisar:** JwtTypeValidator exige at+jwt junto de timestamp, emissor e audiência; tokens assinados com tipo JWT ou ausente são rejeitados. Diagnóstico do launcher informa só etapa/categoria sanitizadas.
- **Por quê:** O primeiro harness completo falhou nas duas jornadas; execução diagnóstica localizou JWT:JwtValidationException. O validador genérico default aceitava JWT, incompatível com o perfil de access token adotado; nenhuma alteração do token produtivo ou supressão de validação.
- **Onde:** [AtivacaoFixture.verificarJwt](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/integration/AtivacaoFixture.java), [EmissorAccessTokenTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/EmissorAccessTokenTest.java), [API7.1.3](https://docs.spring.io/spring-security/reference/7.1/api/java/org/springframework/security/oauth2/jwt/JwtTypeValidator.html). Commit `a4e91e0`; revalidação local consolidada no item152 e resultado remoto registrado no item153.

### 152. Validação integrada da autenticação e segurança de sessões — 14/12/2026

- **Revisar:** Revisão dos Blocos10A–F, suítes sequenciais dos dois serviços, harness real com reinício e validações de configuração/contratos. Relatórios Surefire/Failsafe/JaCoCo conferidos sem flags de exclusão.
- **Por quê:** Liberar somente estado local validado, preservando limites de memória, histórico das correções e distinção da aprovação remota futura.
- **Onde:** [SessoesSegurancaIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/SessoesSegurancaIT.java), [harness](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [ADR-025](adr/ADR-025-autenticacao-jwt-sessoes-e-refresh.md), [operação](09-OPERACAO.md), [progresso](08-PROGRESSO.md). Commit `a4e91e0`; resultado remoto parcial registrado no item153, sem aprovação integral do Quality Gate.

### 153. Reutilização de SecureRandom na validação do par RSA — 14/12/2026

- **Revisar:** SecureRandom private static final reutilizado em conferirPar; cada invocação preenche um novo desafio32bytes e mantém assinatura/verificação SHA256withRSA e emissãoRS256.
- **Por quê:** Corrigir java:S2119 sem reduzir entropia, definir semente, suprimir regra ou alterar comportamento fail-closed. TokensRefresh já mantém uma instância reutilizável por bean; nenhuma outra correção necessária nas classes produtivas M04.01.
- **Onde:** [ChavesAssinatura.conferirPar](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinatura.java), [testes de chaves](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinaturaTest.java), [emissãoJWT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/EmissorAccessTokenTest.java). Commit `e8feff8`; CI integrado pendente.

### 154. Encerramento da M04.01 após aprovação integrada — 14/12/2026

- **Revisar:** Autenticação interna, JWT/sessões/refresh e correção S2119 aprovados em e8feff8;549 testes, Docker, Trivy e Quality Gate PASSED.
- **Por quê:** Encerrar o núcleo interno sem confundir com endpoints ou autorização HTTP; preservar reprovação anterior e evidência da correção.
- **Onde:** [ADR-025](adr/ADR-025-autenticacao-jwt-sessoes-e-refresh.md), [roadmap](07-ROADMAP.md), [progresso](08-PROGRESSO.md). Commit `ecbc4b2`; CI integrado pendente.

### 155. Fundação oficial do Authorization Server e limites de autoconfiguração — 14/12/2026

- **Revisar:** Artefato Spring Security OAuth2 Authorization Server7.1.3 sem starter, BOM Boot4.1.3; APIs JDBC/Jackson3 e efeitos transitivos conferidos. Commons Logging1.3.6 explícito preserva a API já existente no baseline.
- **Por quê:** Preparar bibliotecas oficiais sem habilitar endpoints, filtros, clientes automáticos ou confundir autenticação de aplicação com usuário.
- **Onde:** [POM](../identidade-service/pom.xml), [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md), [contexto/rotas](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/ClientesServicoIT.java). Commit `add5165`; CI integrado pendente.

### 156. Persistência JDBC oficial e bloqueio de clientes de serviço — 14/12/2026

- **Revisar:** V14 adapta schema oficial para TIMESTAMPTZ, constraints do perfil Client Credentials e client ID único; coluna habilitado=false, delegate JDBC oficial para gravação e RowMapper Jackson3 oficial para leitura atômica de dados/estado.
- **Por quê:** Evitar duplicar o modelo oficial, impedir secret plaintext/password/refresh grant e exigir habilitação explícita sem clientes produtivos automáticos.
- **Onde:** [ClientesServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/ClientesServico.java), [V14](../identidade-service/src/main/resources/db/migration/V14__registrar_clientes_oauth2.sql), [testes](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/ClientesServicoIT.java), [contrato§9](05-CONTRATOS.md). Commit `add5165`; CI integrado pendente.

### 157. Validação PostgreSQL da fundação OAuth2 sem exposição HTTP — 14/12/2026

- **Revisar:** Compilação e69 unitários;52 integrações focadas em clientes, contexto, autenticação e sessões. Schema vazio, upgradeV13→V14, hash real, settings/scopes, UNIQUE/CHECK, bloqueio e leitura por repository/conexão recriados.
- **Por quê:** Comprovar fundação persistente e compatibilidade com o núcleo aprovado sem antecipar endpoints ou validação integrada dos próximos blocos.
- **Onde:** [ClientesServicoIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/ClientesServicoIT.java), [ClientesServicoTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/ClientesServicoTest.java), [regressão de contexto](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/IdentidadeServiceApplicationIT.java), [regressão de autenticação](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/AutenticacaoCredenciaisIT.java). Commit `add5165`; CI integrado pendente.

### 158. Metadados oficiais do Authorization Server sem exposição HTTP — 14/12/2026

- **Revisar:** AuthorizationServerSettings recebe issuer HTTPS explícito da configuração validada existente e paths contratuais de token/JWKS; nenhum import de filtros, starter ou endpoints.
- **Por quê:** Preparar configuração nativa sem inferir issuer de headers e manter todos os fluxos indisponíveis antes dos controles de emissão11B.2.
- **Onde:** [ConfiguracaoAuthorizationServer](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/ConfiguracaoAuthorizationServer.java), [testes](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/ConfiguracaoAuthorizationServerTest.java), [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md). Commit a confirmar no próximo incremento; CI integrado pendente.

### 159. Autenticação nativa de aplicações e validação de grant/scopes — 14/12/2026

- **Revisar:** ClientSecretAuthenticationProvider e ProviderManager privado usam ClientesServico habilitado e o PasswordEncoder existente em modo de comparação sem rehash; OAuth2ClientCredentialsAuthenticationValidator restringe scopes.
- **Por quê:** Separar clientes e usuários, rejeitar métodos/grants indevidos e não transformar autenticação preliminar em emissão ou autorização durável.
- **Onde:** [AutenticacaoClientes](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/AutenticacaoClientes.java), [IdentidadeCliente](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/IdentidadeCliente.java), [PostgreSQL real](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AutenticacaoClientesIT.java). Commit a confirmar no próximo incremento; CI integrado pendente.

### 160. Validação focada de configuração, clientes e não emissão — 14/12/2026

- **Revisar:** 71 unitários e36 integrações da identidade:8 autenticação de clientes,6 persistência,9 credenciais de usuários e13 contexto/provisionamento. HTTP permanece404 e inexistem beans de filtros, gerador ou serviço de autorizações para emissão.
- **Por quê:** Comprovar BCrypt, bloqueio, scopes, expiração, sanitização e falha real de persistência sem antecipar os próximos controles.
- **Onde:** [AutenticacaoClientesIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AutenticacaoClientesIT.java), [ConfiguracaoAuthorizationServerTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/ConfiguracaoAuthorizationServerTest.java), [progresso](08-PROGRESSO.md). Commit `f02a4a8`; CI integrado pendente.

### 161. Revalidação transacional do cliente antes da emissão — 15/12/2026

- **Revisar:** Snapshot de revisão obtido junto do hash na autenticação nativa; FOR UPDATE revalida estado/revisão/expiração, assinatura local e retorno após commit. BCrypt fora de locks.
- **Por quê:** Rejeitar bloqueio/rotação ocorridos durante a verificação de credenciais, sem transação de banco durante rede.
- **Onde:** [EmissaoServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/EmissaoServico.java), [ClientesServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/ClientesServico.java). Commit `3141e2c`; CI integrado pendente.

### 162. JWT de serviço com JwtGenerator e perfil distinto — 15/12/2026

- **Revisar:** Gerador/customizer oficiais, RS256/kid ativo, issuer fixo, audiência interna distinta, token_use=service, client_id/revisão, jti e scopes; sem sid/roles/refresh.
- **Por quê:** Distinguir usuários e aplicações mesmo com as mesmas chaves e limitar vida a5min/expiração da credencial.
- **Onde:** [ConfiguracaoJwtServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/ConfiguracaoJwtServico.java), [PerfilJwtServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/PerfilJwtServico.java). Commit `3141e2c`; CI integrado pendente.

### 163. JWKSource público e compartilhamento seguro da assinatura — 15/12/2026

- **Revisar:** JWKSource de publicação reconstruído exclusivamente do conjunto público; encoder privado ativo existente é usado diretamente pelo gerador de serviço.
- **Por quê:** Evitar duplicação/geração de chaves privadas e manter rotação entre tokens de usuário e serviço.
- **Onde:** [ChavesAssinatura](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ChavesAssinatura.java), [configuração](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/ConfiguracaoJwtServico.java). Commit `3141e2c`; CI integrado pendente.

### 164. Revisão monotônica e invalidação autoritativa de tokens — 15/12/2026

- **Revisar:** V15 aditiva usa sequência global/trigger para credencial, habilitação, scopes e settings; comparação online no primário sem cache.
- **Por quê:** Bloqueio/rotação/redução de autorização invalidam tokens e reabilitação/recriação não restaura épocas anteriores.
- **Onde:** [V15](../identidade-service/src/main/resources/db/migration/V15__versionar_autorizacao_de_clientes.sql), [EstadoTokenServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/EstadoTokenServico.java), [AutorizacoesJwtServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/AutorizacoesJwtServico.java). Commit `3141e2c`; CI integrado pendente.

### 165. SecurityFilterChain restrita do Authorization Server — 15/12/2026

- **Revisar:** Matcher exato POST/token e GET/jwks, Basic confidencial e somente conversor/providerCC; stateless/NullSecurityContext, CSRF exceto POSTBasic e falhas OAuth2 sanitizadas.
- **Por quê:** Não habilitar grant interativo, metadados, introspecção, revogação, login ou segurança geral M04.03.
- **Onde:** [SegurancaAuthorizationServer](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/SegurancaAuthorizationServer.java), [TransporteServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/TransporteServico.java). Commit `3141e2c`; CI integrado pendente.

### 166. Testes reais do Authorization Server e disputa de emissão — 15/12/2026

- **Revisar:** PostgreSQL e servidor HTTP real, assinatura/JWKS, protocolos negativos, invalidação, falha do banco e bloqueio commitado durante emissão.
- **Por quê:** Comprovar o fluxo oficial e rejeição concorrente sem mocks como única evidência.
- **Onde:** [AuthorizationServerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AuthorizationServerIT.java), [TransporteServicoTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/TransporteServicoTest.java). Commit `3141e2c`; CI integrado pendente.

### 167. Segurança do endpoint interno — 15/12/2026

- **Revisar:** Resource Server restrito ao POST interno, RS256, perfil de serviço, audiência, revisão PostgreSQL, subject e scope; tratamento nativo de falhas para 401/403/503.
- **Por quê:** Separar a credencial da aplicação da sessão do usuário e impedir validade baseada somente na assinatura.
- **Onde:** [SegurancaValidacaoInterna](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/SegurancaValidacaoInterna.java), [ConfiguracaoJwtServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/ConfiguracaoJwtServico.java). Commit `863c714`; CI integrado pendente.

### 168. Contrato de validação autoritativa de sessão — 15/12/2026

- **Revisar:** DTO estrito com pessoaId/sid/papel/jti e resposta booleana; FluxoSessoes consulta primário sem cache positivo; Problem Details e no-store.
- **Por quê:** Distinguir sessão inválida de impossibilidade de consulta e não expor estado pessoal.
- **Onde:** [ValidacaoSessaoController](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/interno/ValidacaoSessaoController.java), [ValidacaoSessaoRequest](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/interno/ValidacaoSessaoRequest.java), [ErrosValidacaoInterna](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/interno/ErrosValidacaoInterna.java). Commit `863c714`; CI integrado pendente.

### 169. Testes HTTP de segurança e validação interna — 15/12/2026

- **Revisar:** HTTP real, PostgreSQL, JWT de serviço nativo, rejeição de perfil de usuário, cliente/scope indevidos, revisão invalidada, entrada estrita, revogação e restrição confirmadas.
- **Por quê:** Comprovar fail-closed no transporte efetivo e ausência de cache positivo após mudança persistida.
- **Onde:** [AuthorizationServerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AuthorizationServerIT.java). Commit `863c714`; CI integrado pendente.

### 170. OAuth2 Client e configuração de destino interno — 15/12/2026

- **Revisar:** Client Credentials oficial, ClientRegistration exclusivo e configuração validada de URLs, TLS, credenciais externas e scope mínimo.
- **Por quê:** Separar autenticação da aplicação de usuário, sem habilitar filtros de negócio ou clientes compartilhados.
- **Onde:** [ConfiguracaoClienteIdentidade](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ConfiguracaoClienteIdentidade.java), [IdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/IdentidadeProperties.java), [pom.xml](../colaborador-service/pom.xml). Commit `24861e8`; CI integrado pendente.

### 171. Gerenciamento e reutilização de tokens de aplicação — 15/12/2026

- **Revisar:** AuthorizedClientServiceOAuth2AuthorizedClientManager, provider Client Credentials, cache local apenas de Bearer de aplicação, lock limitado e margem de renovação.
- **Por quê:** Evitar emissão por requisição e aquisições simultâneas; 401/403 invalida estado local sem repetir automaticamente.
- **Onde:** [ClienteIdentidade](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidade.java). Commit `24861e8`; CI integrado pendente.

### 172. HTTP Service Client e interpretação estrita da resposta — 15/12/2026

- **Revisar:** @PostExchange/RestClient com transporte JDK, redirects NEVER, timeouts, JSON estrito e booleano explícito; exceções sanitizadas e métricas sem identificadores.
- **Por quê:** Não confundir credencial interna inválida ou indisponibilidade com sessão de usuário inválida.
- **Onde:** [ValidacaoSessao](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidacaoSessao.java), [ClienteIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidadeTest.java). Commit `24861e8`; CI integrado pendente.

### 173. Timeouts, orçamento total e propagação de contexto — 15/12/2026

- **Revisar:** Espera limitada, transporte com timeouts e orçamento síncrono total; executor e fila limitados, cancelamento e ContextSnapshot; Propagation.NEVER.
- **Por quê:** Impedir espera indefinida sem manter transação durante comunicação remota.
- **Onde:** [ValidadorSessaoInterna](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidadorSessaoInterna.java), [ResilienciaIdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeProperties.java), [ResilienciaIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeTest.java), [ClienteIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidadeTest.java). Commit `c17a868`; CI integrado pendente.

### 174. Circuit Breaker da consulta de identidade — 15/12/2026

- **Revisar:** Resilience4j direto, janela10/mínimo5/50%, aberto30s e half-open2; resposta falsa é sucesso técnico.
- **Por quê:** Conter indisponibilidade sem fallback autorizador ou cache positivo.
- **Onde:** [ValidadorSessaoInterna](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidadorSessaoInterna.java), [ResilienciaIdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeProperties.java), [ResilienciaIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeTest.java), [ClienteIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidadeTest.java). Commit `c17a868`; CI integrado pendente.

### 175. Bulkhead e isolamento de recursos — 15/12/2026

- **Revisar:** Semáforo nativo8, espera50ms, workers/fila limitados e encerramento próprio.
- **Por quê:** Limitar saturação concorrente e preservar estabilidade do serviço.
- **Onde:** [ValidadorSessaoInterna](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidadorSessaoInterna.java), [ResilienciaIdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeProperties.java), [ResilienciaIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeTest.java), [ClienteIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidadeTest.java). Commit `c17a868`; CI integrado pendente.

### 176. Retry restrito à consulta de leitura — 15/12/2026

- **Revisar:** Até2 tentativas totais, atraso100ms, somente transporte da consulta e HTTP5xx; sem repetição de401/403, contrato, credencial ou comando.
- **Por quê:** O POST é leitura sem efeitos, permitindo repetição limitada sem ampliar a política a mutações.
- **Onde:** [ValidadorSessaoInterna](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidadorSessaoInterna.java), [ResilienciaIdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeProperties.java), [ResilienciaIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeTest.java), [ClienteIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidadeTest.java). Commit `c17a868`; CI integrado pendente.

### 177. Métricas e testes de resiliência — 15/12/2026

- **Revisar:** Métricas nativas de baixa cardinalidade, falhas/token/latência, teste real WireMock e handshake TLS local; latches para concorrência e interrupção.
- **Por quê:** Comprovar estados do circuito, limite de tentativas, saturação e fail-closed sem Thread.sleep arbitrário.
- **Onde:** [ValidadorSessaoInterna](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidadorSessaoInterna.java), [ResilienciaIdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeProperties.java), [ResilienciaIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeTest.java), [ClienteIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidadeTest.java). Commit `c17a868`; CI integrado pendente.

### 178. Harness distribuído de comunicação OAuth2 e sessão — 15/12/2026

- **Revisar:** Aplicações independentes, bancos separados, bootstrap/Kafka/Mailpit/ativação preservados; fixture restrita usa Client Credentials HTTP real, validação positiva, revogação, bloqueio, reabilitação e reinício do emissor.
- **Por quê:** Comprovar invalidação do Bearer em cache e fail-closed entre processos, sem endpoint de bypass ou dependência produtiva cruzada.
- **Onde:** [ProvisionamentoDistribuidoIT](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java), [AtivacaoFixture](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/integration/AtivacaoFixture.java), [ComunicacaoInternaFixture](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/integration/ComunicacaoInternaFixture.java), [ClienteIdentidade](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidade.java). Commit `fb056a1`; CI integrado pendente.

### 179. Revisão integrada de segurança e limites de configuração — 15/12/2026

- **Revisar:** Revisão de BOM, cadeias restritas, epochs/locks, ausência de Bearer no banco, TLS, cache de token, retry, contexto e recursos; rejeição explícita de NaN/infinito e validação de configurações inseguras.
- **Por quê:** Impedir limiar não finito de desativar a proteção esperada do circuito, preservando fail-closed e limites coerentes.
- **Onde:** [ResilienciaIdentidadeProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ResilienciaIdentidadeProperties.java), [PoliticasIdentidadeTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/PoliticasIdentidadeTest.java), [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md). Commit `b3f35e1`; CI integrado pendente.

### 180. Consolidação documental e validação final da M04.02 — 15/12/2026

- **Revisar:** Suítes completas, harness independente, relatórios Surefire/Failsafe/JaCoCo, equivalência de schemas, configuração e rastreabilidade; ADR-026 consolidado.
- **Por quê:** Liberar revisão/push apenas com estado final validado localmente e limites produtivos explícitos.
- **Onde:** [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md), [testes](06-TESTES.md), [operação](09-OPERACAO.md), [workflow](../.github/workflows/colaborador-ci.yml), [progresso](08-PROGRESSO.md). Commit `efce412`; CI integrado pendente.

### 181. CSRF nativo, HTTP Basic e admissão servidor-servidor — 15/12/2026

- **Revisar:** Exceções redundantes removidas; CsrfFilter mantido pelos configurers7.1.3; marcador não simples, recusa de evidências de navegador e Bearer exclusivo no header;401 sem sessão por guarda nativa de sintaxe.
- **Por quê:** HTTP Basic pode ser automático no navegador: STATELESS não basta. Impedir CSRF sem desativar proteção, confiar em rede futura ou substituir autenticação por headers.
- **Onde:** [SegurancaAuthorizationServer](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/SegurancaAuthorizationServer.java), [SegurancaValidacaoInterna](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/SegurancaValidacaoInterna.java), [TransporteServico](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/TransporteServico.java), [ClienteIdentidade](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidade.java), [AuthorizationServerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AuthorizationServerIT.java), [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md). Commit `57538b2`; CI integrado pendente.

### 182. Encerramento da comunicação autenticada entre serviços — 15/12/2026

- **Revisar:** Aprovação integrada de57538b2, workflow49672820889/job153001200972:604 testes, Docker Build, Trivy e Sonar PASSED; correçõesS4502 confirmadas.
- **Por quê:** Encerrar M04.02 com evidência integrada, preservando o histórico da reprovação e os limites produtivos.
- **Onde:** [README](../README.md), [roadmap](07-ROADMAP.md), [progresso](08-PROGRESSO.md), [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md). Commit `43f4d98`; CI integrado pendente.

### 183. Fundação do Resource Server e configuração JWKS — 15/12/2026

- **Revisar:** Resource Server/JOSE7.1.3 pelo BOM; decoderUsuario local na identidade e JWKS externo fixo no cadastro, sem descoberta, redirects ou chave privada; qualifier de decoderServico.
- **Por quê:** Preparar criptografia sem expor rotas ou selecionar o decoder errado.
- **Onde:** [Configuração da identidade](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ConfiguracaoJwtUsuario.java), [configuração cadastral](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/ConfiguracaoJwtUsuario.java), [DecoderUsuarioRemoto](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/DecoderUsuarioRemoto.java), [JwtUsuarioProperties](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/JwtUsuarioProperties.java). Commit `44e54a5`; CI integrado pendente.

### 184. Validação criptográfica e claims de usuário — 15/12/2026

- **Revisar:** NimbusJwtDecoder, JwtTypeValidator/Timestamp/Issuer e perfil obrigatório: sub/sid/jti UUID, iat/exp, nbf opcional, aud exclusiva, RS256/kid/at+jwt e skew30s; duração alinhada ao emissor.
- **Por quê:** Aceitar exatamente a representação M04.01 e rejeitar perfis/tempos incompatíveis.
- **Onde:** [Perfil identidade](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/PerfilJwtUsuario.java), [perfil cadastral](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/PerfilJwtUsuario.java), [JwtUsuarioTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/JwtUsuarioTest.java). Commit `44e54a5`; CI integrado pendente.

### 185. Roles, authorities e isolamento de tokens — 15/12/2026

- **Revisar:** JwtAuthenticationConverter mapeia exatamente uma role em ROLE_GERENTE/COLABORADOR; claims de serviço são proibidas. Cadeia interna fixa conversor de scopes, evitando seleção automática do bean de usuário.
- **Por quê:** Compartilhar RSA não permite misturar identidade de aplicação e usuário.
- **Onde:** [PerfilJwtUsuario.authorities](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/PerfilJwtUsuario.java), [SegurancaValidacaoInterna](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/oauth2/SegurancaValidacaoInterna.java), [AuthorizationServerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AuthorizationServerIT.java). Commit `44e54a5`; CI integrado pendente.

### 186. Validação focada da fundação de segurança — 15/12/2026

- **Revisar:** RSA real descartável e Clock controlável, rotação JWKS/kid antigo e novo, indisponibilidade distinta, timeout, URI/TLS, negação de kid comprometido e contexto sem APIs novas.
- **Por quê:** Comprovar fail-closed e preservar a M04.02 antes de integrar autorização no12B.
- **Onde:** [JwtUsuarioJwksTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/JwtUsuarioJwksTest.java), [JwtUsuarioTest cadastral](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/JwtUsuarioTest.java), [ColaboradorServiceApplicationIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). Commit `44e54a5`; CI integrado pendente.

### 187. Composição da autenticação JWT e sessão autoritativa — 15/12/2026

- **Revisar:** JwtAuthenticationProvider decodifica antes do JwtAuthenticationConverter; a consulta precede a construção do principal. ProviderManager privado, sem fallback, cache ou escrita em SecurityContext.
- **Por quê:** Assinatura válida não comprova sessão válida; evitar publicação global de outro AuthenticationManager e preservar autenticação de credenciais.
- **Onde:** [AutenticacaoJwtUsuario](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/AutenticacaoJwtUsuario.java), [ConfiguracaoJwtUsuario](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/ConfiguracaoJwtUsuario.java), [AutenticacaoJwtUsuarioTest](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/AutenticacaoJwtUsuarioTest.java). Commit `d6c7cf3`; CI integrado pendente.

### 188. Consulta local compartilhada e revogação confirmada — 15/12/2026

- **Revisar:** ConsultaSessaoUsuario reutiliza FluxoSessoes e compara papel vigente; endpoint interno e autenticação compartilham consulta ao primário. Sessão inválida e persistência indisponível permanecem distintas.
- **Por quê:** Evitar duplicação das regras de segurança e autorização por resposta positiva anterior, sem renovar sessão durante consulta.
- **Onde:** [ConsultaSessaoUsuario](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/sessao/ConsultaSessaoUsuario.java), [VerificacaoSessaoUsuario](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/VerificacaoSessaoUsuario.java), [ValidacaoSessaoController](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/interno/ValidacaoSessaoController.java), [AutenticacaoSessaoUsuarioIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/AutenticacaoSessaoUsuarioIT.java). Commit `d6c7cf3`; CI integrado pendente.

### 189. Consulta remota autenticada no processo de autenticação — 15/12/2026

- **Revisar:** JWT validado origina sub/sid/jti/papel enviados pelo ValidadorSessaoInterna e ClienteIdentidade existentes; OAuth2/RestClient, reutilização de token, circuito, bulkhead e retry permanecem únicos.
- **Por quê:** Consultar estado atual sem encaminhar JWT de usuário como credencial de aplicação, cachear autorização ou abrir transação local durante HTTP.
- **Onde:** [VerificacaoSessaoUsuario](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/VerificacaoSessaoUsuario.java), [AutenticacaoJwtUsuario](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/AutenticacaoJwtUsuario.java), [ConfiguracaoJwtUsuario](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/ConfiguracaoJwtUsuario.java). Commit `341cccd`; CI integrado pendente.

### 190. Classificação segura das falhas de autenticação — 15/12/2026

- **Revisar:** InvalidBearerTokenException distingue rejeição de AuthenticationServiceException; motivos enumerados preservam material criptográfico, persistência, comunicação, credencial de serviço, contrato, timeout, circuito e saturação.
- **Por quê:** Evitar tratar indisponibilidade como401 de usuário ou autorização positiva; não propagar causas com bodies, secrets ou detalhes de infraestrutura.
- **Onde:** [VerificacaoUsuarioIndisponivelException](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/VerificacaoUsuarioIndisponivelException.java), [ClienteIdentidade](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ClienteIdentidade.java), [ValidadorSessaoInterna](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/ValidadorSessaoInterna.java), [IdentidadeIndisponivelException](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/identidade/IdentidadeIndisponivelException.java). Commit `341cccd`; CI integrado pendente.

### 191. Validação da composição autoritativa e regressões — 15/12/2026

- **Revisar:** RSA/JWKS reais, WireMock com OAuth2 e resiliência, PostgreSQL real e revogação em transação independente; contextos HTTP existentes preservados.
- **Por quê:** Comprovar ordem criptografia/sessão, ausência de cache positivo e falhas sanitizadas sem expor APIs prematuramente.
- **Onde:** [AutenticacaoRemotaUsuarioTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/AutenticacaoRemotaUsuarioTest.java), [AutenticacaoJwtUsuarioTest cadastral](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/AutenticacaoJwtUsuarioTest.java), [AutenticacaoSessaoUsuarioIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/AutenticacaoSessaoUsuarioIT.java), [testes](06-TESTES.md), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). Commit `341cccd`; CI integrado pendente.

### 192. Inventário das rotas e fechamento das cadeias HTTP — 15/12/2026

- **Revisar:** Cadeias ordenadas e classificação contratual: OAuth2(1), validação interna(2), descoberta bloqueada(3), health técnico GET(4), usuário/catch-all(5).
- **Por quê:** Nenhuma rota fica sem cadeia; existência de controller não autoriza publicação e authenticated() isolado não libera negócios.
- **Onde:** [SegurancaUsuarioHttp identidade](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttp.java), [contratos](05-CONTRATOS.md), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). Commit `23d1e7d`; CI integrado pendente.

### 193. Resource Server HTTP e autenticação autoritativa na identidade — 15/12/2026

- **Revisar:** AuthenticationManagerResolver seleciona somente a fachada12B; BearerTokenAuthenticationFilter nativo autentica após CSRF nativo. EntryPoint/failure handler distinguem401/503 e AccessDeniedHandler retorna403 em Problem Details existente.
- **Por quê:** Impedir provider JWT alternativo, persistência de contexto, endpoints implícitos ou autorização por assinatura sem consulta ao primário.
- **Onde:** [SegurancaUsuarioHttp](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttp.java), [ProblemasInternos](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/interno/ProblemasInternos.java), [SegurancaUsuarioHttpIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttpIT.java), [AuthorizationServerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AuthorizationServerIT.java). Commit `23d1e7d`; CI integrado pendente.

### 194. Resource Server HTTP no cadastro e reaproveitamento da integração — 15/12/2026

- **Revisar:** Cadeia Bearer usa exclusivamente a fachada12B e ClienteIdentidade existente, com OAuth2, timeouts e resiliência; negócios permanecem deny-all. Config/web promovidos de test para runtime pelo BOM.
- **Por quê:** Conectar autenticação a cada requisição sem provider alternativo, cliente HTTP duplicado ou exposição prematura de controllers.
- **Onde:** [SegurancaUsuarioHttp](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/SegurancaUsuarioHttp.java), [pom](../colaborador-service/pom.xml), [SegurancaUsuarioHttpIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/SegurancaUsuarioHttpIT.java). Commit a confirmar no próximo incremento; CI integrado pendente.

### 195. SecurityContext stateless e isolamento de credenciais — 15/12/2026

- **Revisar:** STATELESS/NullSecurityContextRepository/NullRequestCache; Bearer somente Authorization e rejeição de headers duplicados; guarda sintática nativa antes do CsrfFilter.
- **Por quê:** Evitar autenticação por cookie/sessão/param/header alternativo, mistura entre requisições e401 indevidamente convertido em403 de CSRF.
- **Onde:** [Cadeia da identidade](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttp.java), [cadeia cadastral](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/SegurancaUsuarioHttp.java), [teste concorrente local](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttpIT.java), [teste remoto](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/SegurancaUsuarioHttpIT.java). Commit a confirmar no próximo incremento; CI integrado pendente.

### 196. Erros de segurança HTTP e representação Problem Details — 15/12/2026

- **Revisar:** EntryPoint/failure handler oficial preserva AuthenticationServiceException como503, inválidos401 com WWW-Authenticate e negação403. Factory de ProblemDetail do cadastro compartilhada entre MVC e filtros.
- **Por quê:** Não expor causas sensíveis, duplicar DTO de erro ou converter indisponibilidade em credencial inválida; OAuth2 mantém seus erros próprios.
- **Onde:** [ProblemasHttp](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/ProblemasHttp.java), [GlobalExceptionHandler](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java), [SegurancaUsuarioHttp](../identidade-service/src/main/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttp.java), [GlobalExceptionHandlerTest](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandlerTest.java). Commit a confirmar no próximo incremento; CI integrado pendente.

### 197. CSRF nativo e testes das fronteiras HTTP — 15/12/2026

- **Revisar:** CsrfFilter preservado; POST Bearer legítimo funciona por exceção nativa, sem csrf.disable/ignoringRequestMatchers manual. OAuth2/serviço mantêm marcador, origem e transporte próprios.
- **Por quê:** Preservar a correçãoS4502 e separar APIs futuras de navegador dos controles servidor-servidor, sem habilitar logout/metadados por padrão.
- **Onde:** [SegurancaUsuarioHttpIT identidade](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/jwt/SegurancaUsuarioHttpIT.java), [SegurancaUsuarioHttpIT cadastro](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/SegurancaUsuarioHttpIT.java), [AuthorizationServerIT](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/oauth2/AuthorizationServerIT.java), [CircuitoHttpTeste](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/identidade/CircuitoHttpTeste.java). Commit a confirmar no próximo incremento; CI integrado pendente.

### 198. Consolidação e validação focada do Bloco12C — 15/12/2026

- **Revisar:** Compilação, unitários/slices e integrações HTTP selecionados, harness compilado e verificações estáticas; limites de exposição registrados no ADR-027.
- **Por quê:** Concluir somente o escopo autorizado com evidência local, sem confundir execução focada com aprovação integrada ou autorização de negócio.
- **Onde:** [progresso](08-PROGRESSO.md), [testes](06-TESTES.md), [contratos](05-CONTRATOS.md), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). Commit a confirmar no próximo incremento; CI integrado pendente.

---

**Manutenção:** registrar cada implementação individualmente, mesmo em blocos/sessões com várias atividades, seguindo numeração, data e ordem cronológica reais. Preservar Revisar/Por quê/Onde: o que e como foi implementado, conceitos/tecnologias, justificativa e arquivos/classes/métodos reais; confirmar o commit quando disponível e distinguir validação pendente de CI aprovado. Manter registros enxutos para estudo posterior à publicação, sem apostila, código, logs ou resultados detalhados de testes. Não registrar planejamento como entrega nem reescrever registros históricos; novas decisões que substituam anteriores recebem novo item com referência ao histórico.


### 199. Fixtures de observabilidade com autenticação real — 16/12/2026

- **Revisar:** regressão do CI em20b67d1, JWT RS256 descartável, JWKS/OAuth2/sessão via WireMock, TestBean restrito às fixtures e preservação de trace/privacidade em HTTP real.
- **Por quê:** A nova cadeia rejeita credenciais fictícias antes do MVC; testar o tratamento de exceções sem enfraquecer a segurança produtiva.
- **Onde:** [CorrelatedLoggingIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/CorrelatedLoggingIT.java). Correção implementada na branch do PR#1; CI pendente.


### 200. Biblioteca técnica compartilhada de segurança — 16/12/2026

- **Revisar:** extração de perfil JWT, provider composto, cadeias HTTP e Problem Details compartilhados; adaptadores locais e injeção de escritor de erros; revisão ADR-027.
- **Por quê:** eliminar duplicação real sem compartilhar domínio ou enfraquecer autenticação, consulta autoritativa e fail-closed.
- **Onde:** [portal-security-common](../portal-security-common/pom.xml), [PerfilJwtUsuario](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/PerfilJwtUsuario.java), [AutenticacaoJwtUsuario](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/AutenticacaoJwtUsuario.java), [SegurancaUsuarioHttp](../portal-security-common/src/main/java/br/com/portalcolaborador/security/common/SegurancaUsuarioHttp.java), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). CI pendente.

### 201. Builds independentes e cobertura do JAR compartilhado — 16/12/2026

- **Revisar:** Maven install, dependência explícita, contexto Docker raiz com allowlist, merge de execução JaCoCo e inclusão do módulo no Sonar.
- **Por quê:** manter imagens e serviços independentes, rastrear cobertura do código comum e não excluir duplicações da análise.
- **Onde:** [pom comum](../portal-security-common/pom.xml), [CI](../.github/workflows/colaborador-ci.yml), [agregador](../pom-sonar.xml), [Dockerfile cadastro](../colaborador-service/Dockerfile), [Dockerfile identidade](../identidade-service/Dockerfile). CI pendente.


### 202. RBAC na fronteira de aplicação — 16/12/2026

- **Revisar:** @EnableMethodSecurity, proxy AOP, @PreAuthorize, papel GERENTE, vínculo do ator com SecurityContext, delegação aos serviços transacionais e erro403 sanitizado.
- **Por quê:** proteger também chamadas diretas da camada de aplicação, sem impor contexto HTTP ao bootstrap ou aos serviços de domínio.
- **Onde:** [AdministracaoCadastral](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/application/AdministracaoCadastral.java), [ConfiguracaoMethodSecurity](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/ConfiguracaoMethodSecurity.java), [controllers](../colaborador-service/src/main/java/br/com/portalcolaborador/http/SetorController.java), [advice](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java). CI pendente.

### 203. Matriz HTTP administrativa e teste real de autorização — 16/12/2026

- **Revisar:** RequestMatcherDelegatingAuthorizationManager, allowlist método/path, role nativo, negação padrão, JWT/sessão antes da autorização, TestBean de ativação isolada, teste de persistência e chamadas diretas ao proxy.
- **Por quê:** validar RBAC sem publicar rotas antes dos marcos M05.01/M05.02; impedir acesso de colaborador, ator forjado e mutações ainda incompletas.
- **Onde:** [PoliticaAdministrativa](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/PoliticaAdministrativa.java), [AdministracaoCadastralIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/AdministracaoCadastralIT.java), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). CI pendente.


### 204. API de negação padrão do Spring Security — 16/12/2026

- **Revisar:** RequestMatcherDelegatingAuthorizationManager.Builder.AuthorizedUrl, método público denyAll e delegação interna à decisão negativa; falha de compilação em1f244be.
- **Por quê:** usar a API pública da versão efetiva7.1.3, mantendo a allowlist e a negação padrão.
- **Onde:** [PoliticaAdministrativa](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/PoliticaAdministrativa.java), [fonte Spring Security7.1.3](https://github.com/spring-projects/spring-security/blob/7.1.3/web/src/main/java/org/springframework/security/web/access/intercept/RequestMatcherDelegatingAuthorizationManager.java), [CI](https://github.com/chmoreira12/portal-colaborador/actions/runs/49869624119). Correção publicada com validação pendente.


### 205. Titularidade e consulta própria — 16/12/2026

- **Revisar:** @PreAuthorize, JwtAuthenticationToken, sub validado, role e consulta por identidade/papel, negação de cadastro inativo, DTO de titular sem dados internos.
- **Por quê:** impedir IDOR sem receber ID do cliente nem permitir que headers escolham outro titular.
- **Onde:** [ConsultaPropria](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/application/ConsultaPropria.java), [MeusDadosResponse](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/dto/MeusDadosResponse.java), [MeusDadosController](../colaborador-service/src/main/java/br/com/portalcolaborador/http/MeusDadosController.java). CI pendente.

### 206. Contrato e matriz de acesso do titular — 16/12/2026

- **Revisar:** allowlist GET /pessoas/me, no-store/ETag, rejeição de query, contrato OpenAPI gerado e normativo, teste de usuários distintos e revogação.
- **Por quê:** validar titularidade e segregar consultas administrativas sem expor APIs antes da M05.02.
- **Onde:** [PoliticaAdministrativa](../colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/jwt/PoliticaAdministrativa.java), [AdministracaoCadastralIT](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/jwt/AdministracaoCadastralIT.java), [OpenAPI](contracts/colaborador-v1.openapi.json), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md). CI pendente.


### 207. JWT real, titularidade e segurança entre aplicações independentes — 16/12/2026

- **Revisar:** handoff de JWT efêmero protegido, Resource Server/JWKS reais, consulta síncrona à identidade, proxy Method Security de ConsultaPropria, HTTP401/403/503 e revogação commitada, preservação do cenário de indisponibilidade e recuperação.
- **Por quê:** comprovar integração do emissor com os dois validadores sem WireMock ou exposição prematura dos handlers, e impedir autorização positiva com sessão inválida.
- **Onde:** [AtivacaoFixture](../identidade-service/src/test/java/br/com/portalcolaborador/identidade/integration/AtivacaoFixture.java), [ComunicacaoInternaFixture](../colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/integration/ComunicacaoInternaFixture.java), [ProvisionamentoDistribuidoIT](../integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java). Validação integral pendente.


### 208. Aprovação integrada da segurança de usuário — 16/12/2026

- **Revisar:** evidências do CI integrado, cobertura compartilhada e ausência de duplicação, critérios 12A–12F e limites de exposição.
- **Por quê:** confirmar comportamento distribuído antes de abrir o Gateway e preservar rastreabilidade.
- **Onde:** [CI](https://github.com/chmoreira12/portal-colaborador/actions/runs/49880884056), [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md), [progresso](08-PROGRESSO.md). e88d07677b9661527a2cf476b9b9b7aadcdaeda4, run49880884056/job153715848594 SUCCESS: 664 testes (266+162 cadastro,84+150 identidade,2 harness), zero falhas/erros/ignorados; biblioteca comum, JaCoCo, Docker Build, Trivy e Sonar PASSED; Sonar PR#1:89,6% cobertura e 0% duplicação em código novo.


### 209. Fundação do Gateway reativo — 16/12/2026

- **Revisar:** Spring Cloud BOM, starter Gateway Server WebFlux, Reactor Netty, contexto reativo, configuração externa e ausência de discovery/rotas, health sem detalhes.
- **Por quê:** criar entrada independente sem exposição prematura e sem misturar MVC com WebFlux.
- **Onde:** [POM](../api-gateway/pom.xml), [aplicação](../api-gateway/src/main/java/br/com/portalcolaborador/gateway/GatewayApplication.java), [configuração](../api-gateway/src/main/resources/application.yml), [testes](../api-gateway/src/test/java/br/com/portalcolaborador/gateway/GatewayApplicationTest.java), [CI](../.github/workflows/colaborador-ci.yml), [Dockerfile](../api-gateway/Dockerfile). CI pendente.


### 210. Teste de inicialização pelo método main real — 16/12/2026

- **Revisar:** SpringBootTest.UseMainMethod.ALWAYS, diferença entre bootstrap de teste padrão e execução do entrypoint, cobertura JaCoCo/Sonar.
- **Por quê:** exercitar o caminho real de inicialização sem excluir a classe de cobertura nem enfraquecer o gate.
- **Onde:** [GatewayApplicationTest](../api-gateway/src/test/java/br/com/portalcolaborador/gateway/GatewayApplicationTest.java), [CI reprovado](https://github.com/chmoreira12/portal-colaborador/actions/runs/49942638797). Nova validação pendente.


### 211. Catálogo de rotas explícitas e isolamento por marco — 17/12/2026

- **Revisar:** RouteLocatorBuilder, Method predicate, predicado sobre raw path, regex UUID, rotas candidatas separadas e encaminhamento sem reescrita; testes HTTP com Reactor Netty e WebTestClient.
- **Por quê:** impedir roteamento de caminhos/métodos não contratados, sem publicar funções incompletas nem depender de discovery.
- **Onde:** [RotasCandidatas](../api-gateway/src/main/java/br/com/portalcolaborador/gateway/RotasCandidatas.java), [RotasCandidatasTest](../api-gateway/src/test/java/br/com/portalcolaborador/gateway/RotasCandidatasTest.java), [contratos](05-CONTRATOS.md). CI pendente.


### 212. Remediação de CVE em imagens de contêiner — 17/12/2026

- **Revisar:** CVE-2026-150246, USN-9867-1, atualização seletiva de login/passwd, comparação de versões Debian por dpkg e gate Trivy em imagens independentes.
- **Por quê:** tratar risco real do sistema operacional sem ignorar CVE nem alterar código de negócio.
- **Onde:** [Dockerfile cadastro](../colaborador-service/Dockerfile), [Dockerfile identidade](../identidade-service/Dockerfile), [Dockerfile gateway](../api-gateway/Dockerfile), [USN](https://ubuntu.com/security/notices/USN-9867-1), [CI](https://github.com/chmoreira12/portal-colaborador/actions/runs/50049146570). Nova validação pendente.
