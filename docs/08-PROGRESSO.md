# Portal do Colaborador — Progresso e continuidade

**Versão-alvo:** 1.0  
**Última atualização:** 2026-11-29  
**Repositório:** https://github.com/chmoreira12/portal-colaborador  
**Branch de referência:** `main`  
**Último commit remoto verificado nesta revisão:** `e04f5742c5db25d458118cd8b7a00b2a492d298f` — `docs: finalize architecture planning and project readiness`.

## 1. Estado atual e próxima ação

| Item | Estado |
|---|---|
| Marco atual | M01 — Fundação técnica e CI inicial |
| Última tarefa concluída e versionada | M00.05 — fechamento da prontidão (`e04f574`) |
| Tarefa atual | M01.01 — ambiente e versões verificados; registro aguardando versionamento |
| Próxima tarefa após confirmação | M01.02 — inicializar `colaborador-service` |
| Desenvolvimento de código | Não iniciado; base documental versionada |
| Testes, CI/CD e deploy | Não executados nem validados |
| Impedimento atual | Nenhum bloqueio identificado para iniciar M01.02; download de dependências e execução de builds ainda não testados |

### Próxima tarefa concreta — M01.02

- Confirmar versionamento deste registro, ler AGENTS, arquitetura, testes, roadmap e ADR-002 e verificar estado Git local.
- Inicializar `colaborador-service/` como aplicação Maven independente, Java 21, Spring Boot 4.1.3, Maven Wrapper 3.9.12. Definir groupId, artifactId, pacote-base e estrutura por funcionalidade antes da geração; versionar wrapper e configuração de build. Usar `spring-boot-starter-parent` e dependências gerenciadas pelo Boot.
- Introduzir dependências previstas para M01.02: Spring MVC (`spring-boot-starter-webmvc`, não o starter web depreciado), Data JPA, PostgreSQL JDBC, Flyway (`spring-boot-starter-flyway` e módulo PostgreSQL), Validation, Actuator e ferramentas de testes compatíveis (starters de teste aplicáveis, Testcontainers). Confirmar coordenadas e versões efetivas no build, sem introduzir H2. Spring Cloud BOM será importado quando necessário, não obrigatoriamente no primeiro serviço.
- Criar classe de entrada, convenções de configuração externa, README inicial, `.editorconfig` e ajustes de `.gitignore` somente quando necessários; não criar entidades, regras de negócio, endpoints administrativos ou credenciais reais. Não desabilitar JPA/Flyway ou segurança para obter inicialização artificial.
- Preparar e executar validações de compilação e testes adequadas ao incremento. Se startup integrado depende do PostgreSQL, usar Testcontainers para testes de contexto ou deixar a validação de execução normal explícita para M01.03/M01.04. Não marcar startup ou CI como validado sem evidência.
- Critério de conclusão: estrutura independente, build reproduzível por wrapper com Java 21, dependências e configurações coerentes, verificações aplicáveis executadas, README e progresso atualizados. Próxima tarefa: M01.03 conforme roadmap.

O usuário mantém controle da execução, commits e pushes. Nenhuma autorização automática para executar Codex, alterar diretamente o GitHub ou provisionar recursos decorre deste registro.

## 2. Inventário documental

| Documento | Estado nesta revisão |
|---|---|
| `AGENTS.md` | Versionado; instruções de autonomia, mentoria e execução |
| `01-VISAO-GERAL.md` | Versionado; escopo e finalidade |
| `02-REQUISITOS.md` | Versionado; RF-001 a RF-021 |
| `03-ARQUITETURA.md` | Versionado; arquitetura alinhada a frontend, Redis e AWS |
| `04-SEGURANCA.md` | Versionado; mecanismos de segurança e consistência |
| `05-CONTRATOS.md` | Versionado; contratos REST, internos e Kafka |
| `06-TESTES.md` | Versionado; estratégia e critérios de qualidade |
| `07-ROADMAP.md` | Versionado; marcos M00 a M12 |
| `08-PROGRESSO.md` | Versionado em `e04f574`; atualização M01.01 preparada, aguardando commit/push |
| `09-OPERACAO.md` | Versionado em `7c53158` |
| `docs/adr/` | 13 ADRs e índice versionados em `4febb55` |
| `docs/contracts/` | OpenAPI e JSON Schema executáveis a versionar nos incrementos aplicáveis |

A existência dos documentos não comprova a execução das respectivas funcionalidades. Em M00.05, foram verificadas a árvore remota completa, as decisões normativas e os ADRs em `4febb55`, bem como a correspondência com a saída dos comandos Git locais fornecida pelo usuário. Os ajustes editoriais desta entrega não alteram decisões arquiteturais.

## 3. Estado verificável de implementação

Em M00.02 (2026-11-28), os caminhos esperados de build retornaram HTTP 404. Em M00.05 (2026-11-29), a árvore remota recursiva de `4febb55` foi consultada integralmente (sem truncamento) e comparada com `git ls-files` fornecido pelo usuário. Ambos apresentam os mesmos 25 arquivos versionados: `.gitignore`, AGENTS, nove documentos numerados, treze ADRs e seu índice. Não existe código de aplicação versionado nesse snapshot.

| Componente / arquivo esperado | Estado |
|---|---|
| `colaborador-service/pom.xml` | Ausente; projeto backend a iniciar |
| `identidade-service/pom.xml` | Ausente; projeto backend a iniciar |
| `api-gateway/pom.xml` | Ausente; Gateway a iniciar |
| `frontend/package.json` | Ausente; SPA a iniciar |
| `compose.yml` | Ausente; ambiente integrado a configurar |
| `README.md` | Ausente; instruções reproduzíveis a criar |
| `docs/08-PROGRESSO.md` | Versionado (`e04f574`); atualização M01.01 preparada |
| `docs/09-OPERACAO.md` | Versionado (`7c53158`) |

Não há evidência de implementação ou execução dos RF-001 a RF-021 nesta revisão. Todos permanecem pendentes de implementação e aceite. Versões-base selecionadas em M01.01 (seção 5.1), ainda não fixadas em POMs. Não há builds, migrações, contratos executáveis, infraestrutura do projeto, credenciais configuradas, resultados de cobertura ou deploy confirmados. O usuário confirmou HEAD local `e04f574` e árvore de trabalho limpa no início de M01.01. Arquivos ignorados não foram inspecionados.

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
| M01.01 | EM ANDAMENTO | Ambiente e versões-base verificados; registro preparado; confirmar versionamento |
| M01.02 | PENDENTE | Inicializar `colaborador-service` conforme seção 1 |
| M01.03 | PENDENTE | Docker Compose e dependências locais |
| M01.04 | PENDENTE | Profiles, Hikari, Flyway, validação de schema |
| M01.05 | PENDENTE | Dockerfile, CI e verificações iniciais |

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

- Fixar versões-base no primeiro build e validar dependências adicionais no incremento correspondente; não alterar stack silenciosamente. Validar Maven Wrapper, resolução Maven Central, Testcontainers e build real em M01.02; imagem PostgreSQL e infraestrutura local em M01.03/M01.04.
- Configurar IntelliJ com Project SDK e Maven runner JDK 21. Reaplicar JAVA_HOME/PATH em novos terminais ou configurar seleção por projeto. Java 25 permanece instalado; não houve alteração global.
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

| Verificação | Resultado nesta revisão |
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

Não registrar testes como aprovados ou coberturas estimadas. M00.05 concluída; M01.01 teve verificações de ferramentas e compatibilidade concluídas, aguardando versionamento. Validação de build, wrapper, dependências efetivas, inicialização e testes pertence aos próximos incrementos.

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
| Data UTC a confirmar no commit | A confirmar | M01.01 — ferramentas verificadas, JDK 21 selecionado na sessão, Spring Boot 4.1.3 / Cloud 2025.1.5 / Maven Wrapper 3.9.12 definidos; registro preparado |

O commit da própria atualização deve ser registrado após sua confirmação, na próxima atualização apropriada, sem inventar hash ou gerar commits apenas para referenciar a si mesmo.

## 8. Protocolo de retomada e atualização

Em cada nova sessão:

1. Ler `AGENTS.md` e este arquivo. Verificar branch, HEAD, estado do Git e histórico recente. Se acesso remoto, pedir ao usuário somente as informações locais necessárias; não presumir árvore de trabalho limpa.
2. Ler a tarefa atual no roadmap e os requisitos, arquitetura, segurança, contratos, testes, operação e ADRs pertinentes. Verificar o código existente e os resultados reais.
3. Confirmar divergências e pendências; selecionar uma tarefa, definir escopo e critério de conclusão. O mentor decide arquitetura ordinária dentro do escopo; mudanças relevantes de negócio/custo e execução externa exigem autorização aplicável.
4. Explicar conceitos no contexto da tarefa, orientar comandos e preparar a instrução para Codex. O usuário autoriza a execução. O mentor não altera diretamente o repositório sem pedido explícito.
5. Revisar o código produzido, explicar decisões e testes, executar/solicitar validações e registrar evidências, falhas e limitações.
6. Atualizar este documento no mesmo incremento, junto aos demais documentos afetados. Revisar diff, orientar Conventional Commit em inglês e push pelo usuário. Confirmar o commit quando solicitado.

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
